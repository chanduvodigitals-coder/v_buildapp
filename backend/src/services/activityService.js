'use strict';

const { computeStreak, parseJsonField, toIsoDate } = require('../utils/metrics');

async function recomputeDailySummary(conn, userId, localDate) {
  const [[agg]] = await conn.query(
    `SELECT
       COUNT(*) AS workouts_count,
       COALESCE(SUM(duration_sec), 0) AS total_duration_sec,
       COALESCE(SUM(calories_kcal), 0) AS total_calories_kcal
     FROM workout_sessions
     WHERE user_id = ? AND local_date = ? AND status = 'COMPLETED' AND deleted_at IS NULL`,
    [userId, localDate]
  );

  if (Number(agg.workouts_count) === 0) {
    await conn.query('DELETE FROM daily_activity_summary WHERE user_id = ? AND local_date = ?', [
      userId,
      localDate,
    ]);
    return;
  }

  await conn.query(
    `INSERT INTO daily_activity_summary (user_id, local_date, workouts_count, total_duration_sec, total_calories_kcal)
     VALUES (?, ?, ?, ?, ?)
     ON DUPLICATE KEY UPDATE
       workouts_count = VALUES(workouts_count),
       total_duration_sec = VALUES(total_duration_sec),
       total_calories_kcal = VALUES(total_calories_kcal)`,
    [userId, localDate, agg.workouts_count, agg.total_duration_sec, agg.total_calories_kcal]
  );
}

async function getUserSummaryStats(conn, userId, referenceDate = toIsoDate(Date.now())) {
  const [[totals]] = await conn.query(
    `SELECT
       COALESCE(SUM(workouts_count), 0) AS total_workouts,
       COALESCE(SUM(total_duration_sec), 0) AS total_duration_sec,
       COALESCE(SUM(total_calories_kcal), 0) AS total_calories_kcal
     FROM daily_activity_summary
     WHERE user_id = ?`,
    [userId]
  );

  const [activeDays] = await conn.query(
    `SELECT local_date FROM daily_activity_summary WHERE user_id = ? AND workouts_count > 0 ORDER BY local_date ASC`,
    [userId]
  );

  const dateList = activeDays.map((d) => String(d.local_date).slice(0, 10));
  const { currentStreak, bestStreak } = computeStreak(dateList, referenceDate);

  // Weekly goal progress (Mon..Sun based on referenceDate UTC)
  const refDateObj = new Date(`${referenceDate}T00:00:00Z`);
  const dayOfWeek = (refDateObj.getUTCDay() + 6) % 7; // Mon=0..Sun=6
  const weekStart = new Date(refDateObj.getTime() - dayOfWeek * 86_400_000).toISOString().slice(0, 10);
  const weekEnd = new Date(refDateObj.getTime() + (6 - dayOfWeek) * 86_400_000).toISOString().slice(0, 10);

  const activeSet = new Set(dateList);
  const weekDays = [];
  let weeklyCompletedDays = 0;
  for (let i = 0; i < 7; i += 1) {
    const dt = new Date(refDateObj.getTime() + (i - dayOfWeek) * 86_400_000).toISOString().slice(0, 10);
    const done = activeSet.has(dt);
    if (done) weeklyCompletedDays += 1;
    weekDays.push({ date: dt, completed: done });
  }

  const [[settingsRow]] = await conn.query(
    'SELECT weekly_goal_days FROM user_settings WHERE user_id = ?',
    [userId]
  );
  const [[plansRow]] = await conn.query(
    `SELECT COUNT(*) AS completed_plans FROM user_plan_enrollments WHERE user_id = ? AND status = 'COMPLETED'`,
    [userId]
  );

  return {
    totalWorkouts: Number(totals.total_workouts),
    totalDurationSec: Number(totals.total_duration_sec),
    totalMinutes: Math.round(Number(totals.total_duration_sec) / 60),
    totalCaloriesKcal: Number(Number(totals.total_calories_kcal).toFixed(1)),
    currentStreak,
    bestStreak,
    completedPlans: Number(plansRow.completed_plans),
    weeklyGoal: {
      targetDays: settingsRow ? Number(settingsRow.weekly_goal_days) : 4,
      completedDays: weeklyCompletedDays,
      weekStart,
      weekEnd,
      days: weekDays,
    },
  };
}

async function evaluateAndUnlockAchievements(conn, userId, referenceDate = toIsoDate(Date.now())) {
  const stats = await getUserSummaryStats(conn, userId, referenceDate);
  const [achievements] = await conn.query('SELECT * FROM achievements ORDER BY sort_order ASC');
  const [unlockedRows] = await conn.query(
    'SELECT achievement_id FROM user_achievements WHERE user_id = ?',
    [userId]
  );
  const unlockedSet = new Set(unlockedRows.map((r) => r.achievement_id));

  const newlyUnlocked = [];
  for (const ach of achievements) {
    if (unlockedSet.has(ach.id)) continue;
    let value = 0;
    switch (ach.metric_type) {
      case 'WORKOUTS':
        value = stats.totalWorkouts;
        break;
      case 'STREAK':
        value = Math.max(stats.currentStreak, stats.bestStreak);
        break;
      case 'CALORIES':
        value = stats.totalCaloriesKcal;
        break;
      case 'MINUTES':
        value = stats.totalMinutes;
        break;
      case 'PLAN_COMPLETE':
        value = stats.completedPlans;
        break;
      default:
        value = 0;
    }
    if (value >= ach.threshold) {
      await conn.query(
        'INSERT IGNORE INTO user_achievements (user_id, achievement_id) VALUES (?, ?)',
        [userId, ach.id]
      );
      newlyUnlocked.push({
        id: ach.id,
        slug: ach.slug,
        title: ach.title,
        description: ach.description,
        metricType: ach.metric_type,
        threshold: ach.threshold,
        badgeIconUrl: ach.badge_icon_url,
      });
    }
  }
  return { stats, newlyUnlocked };
}

async function advancePlanEnrollment(conn, userId, planId, dayNumber) {
  const [[plan]] = await conn.query('SELECT total_days FROM workout_plans WHERE id = ?', [planId]);
  if (!plan) return null;

  const [[enrollment]] = await conn.query(
    `SELECT * FROM user_plan_enrollments
     WHERE user_id = ? AND plan_id = ? AND status = 'ACTIVE'
     ORDER BY started_at DESC LIMIT 1`,
    [userId, planId]
  );
  if (!enrollment) return null;

  const completedDays = new Set(parseJsonField(enrollment.completed_days_json, []));
  completedDays.add(Number(dayNumber));
  const sortedDays = Array.from(completedDays).sort((a, b) => a - b);

  // Skip ahead over rest days for current_day suggestion
  const [restRows] = await conn.query(
    'SELECT day_number FROM plan_days WHERE plan_id = ? AND is_rest_day = 1',
    [planId]
  );
  const restSet = new Set(restRows.map((r) => r.day_number));

  let nextDay = 1;
  while (nextDay <= plan.total_days && (completedDays.has(nextDay) || restSet.has(nextDay))) {
    nextDay += 1;
  }

  const allWorkoutDaysDone = nextDay > plan.total_days;
  const newStatus = allWorkoutDaysDone ? 'COMPLETED' : 'ACTIVE';
  const clampedCurrent = allWorkoutDaysDone ? plan.total_days : nextDay;

  await conn.query(
    `UPDATE user_plan_enrollments
     SET current_day = ?,
         completed_days_json = ?,
         status = ?,
         completed_at = CASE WHEN ? = 'COMPLETED' THEN CURRENT_TIMESTAMP(3) ELSE NULL END
     WHERE id = ?`,
    [clampedCurrent, JSON.stringify(sortedDays), newStatus, newStatus, enrollment.id]
  );

  return {
    enrollmentId: enrollment.id,
    planId,
    currentDay: clampedCurrent,
    completedDays: sortedDays,
    status: newStatus,
  };
}

module.exports = {
  recomputeDailySummary,
  getUserSummaryStats,
  evaluateAndUnlockAchievements,
  advancePlanEnrollment,
};
