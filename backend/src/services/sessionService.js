'use strict';

const crypto = require('crypto');
const { AppError } = require('../utils/errors');
const { computeBmi, bmiCategory, computeExerciseCalories } = require('../utils/metrics');
const {
  recomputeDailySummary,
  evaluateAndUnlockAchievements,
  advancePlanEnrollment,
} = require('./activityService');

async function recordSession(conn, userId, payload) {
  const clientMutationId = payload.clientMutationId || crypto.randomUUID();

  // Strict idempotency check
  const [[existing]] = await conn.query(
    'SELECT * FROM workout_sessions WHERE client_mutation_id = ? LIMIT 1',
    [clientMutationId]
  );
  if (existing) {
    if (existing.user_id !== userId) {
      throw new AppError(409, 'MUTATION_CONFLICT', 'clientMutationId belongs to another user');
    }
    return { session: existing, deduplicated: true, newlyUnlocked: [], planProgress: null };
  }

  const [[profile]] = await conn.query(
    'SELECT current_weight_kg FROM user_profiles WHERE user_id = ?',
    [userId]
  );
  const weightKg = profile ? Number(profile.current_weight_kg) : 70;

  // Validate referenced catalog/custom items if provided
  let workoutTitle = payload.workoutTitleSnapshot || 'Workout';
  if (payload.workoutId) {
    const [[w]] = await conn.query('SELECT id, title FROM workouts WHERE id = ?', [payload.workoutId]);
    if (!w) throw new AppError(404, 'WORKOUT_NOT_FOUND', 'Referenced workout not found');
    workoutTitle = payload.workoutTitleSnapshot || w.title;
  }
  if (payload.customWorkoutId) {
    const [[cw]] = await conn.query(
      'SELECT id, title FROM custom_workouts WHERE id = ? AND user_id = ? AND deleted_at IS NULL',
      [payload.customWorkoutId, userId]
    );
    if (!cw) throw new AppError(404, 'CUSTOM_WORKOUT_NOT_FOUND', 'Referenced custom workout not found');
    workoutTitle = payload.workoutTitleSnapshot || cw.title;
  }

  const exerciseIds = Array.from(new Set((payload.exercises || []).map((e) => e.exerciseId)));
  const exMetaMap = new Map();
  if (exerciseIds.length > 0) {
    const [rows] = await conn.query(
      `SELECT id, met_value, sec_per_rep FROM exercises WHERE id IN (${exerciseIds.map(() => '?').join(',')})`,
      exerciseIds
    );
    for (const r of rows) exMetaMap.set(r.id, r);
  }

  let computedCalories = 0;
  let exercisesCompleted = 0;
  const normalizedExercises = [];
  for (let i = 0; i < (payload.exercises || []).length; i += 1) {
    const item = payload.exercises[i];
    const meta = exMetaMap.get(item.exerciseId);
    if (!meta) {
      throw new AppError(400, 'INVALID_EXERCISE', `Unknown exerciseId: ${item.exerciseId}`);
    }
    const activeSec =
      item.actualDurationSec !== undefined
        ? item.actualDurationSec
        : item.mode === 'TIME'
          ? item.actualValue
          : Math.round(item.actualValue * Number(meta.sec_per_rep));
    const kcal = item.skipped ? 0 : computeExerciseCalories(meta.met_value, weightKg, activeSec);
    if (!item.skipped) {
      computedCalories += kcal;
      exercisesCompleted += 1;
    }
    normalizedExercises.push({
      exerciseId: item.exerciseId,
      orderIndex: item.orderIndex ?? i,
      mode: item.mode,
      targetValue: item.targetValue,
      actualValue: item.actualValue,
      actualDurationSec: activeSec,
      caloriesKcal: kcal,
      skipped: item.skipped ? 1 : 0,
    });
  }

  const finalCalories =
    normalizedExercises.length > 0
      ? Number(computedCalories.toFixed(2))
      : Number((payload.caloriesKcal ?? 0).toFixed(2));
  const finalCompleted =
    normalizedExercises.length > 0 ? exercisesCompleted : payload.exercisesCompleted ?? 0;
  const finalTotal =
    normalizedExercises.length > 0 ? normalizedExercises.length : payload.exercisesTotal ?? finalCompleted;

  const sessionId = payload.id || crypto.randomUUID();
  const startedAt = new Date(payload.startedAt);
  const completedAt = new Date(payload.completedAt);

  await conn.query(
    `INSERT INTO workout_sessions (
       id, user_id, source_type, workout_id, plan_id, plan_day_number, custom_workout_id,
       workout_title_snapshot, started_at, completed_at, local_date, duration_sec, calories_kcal,
       exercises_completed, exercises_total, difficulty_rating, status, quit_reason, client_mutation_id
     ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
    [
      sessionId,
      userId,
      payload.sourceType,
      payload.workoutId || null,
      payload.planId || null,
      payload.planDayNumber || null,
      payload.customWorkoutId || null,
      workoutTitle,
      startedAt,
      completedAt,
      payload.localDate,
      payload.durationSec,
      finalCalories,
      finalCompleted,
      finalTotal,
      payload.difficultyRating || null,
      payload.status || 'COMPLETED',
      payload.quitReason || null,
      clientMutationId,
    ]
  );

  for (const ex of normalizedExercises) {
    await conn.query(
      `INSERT INTO workout_session_exercises (
         session_id, exercise_id, order_index, mode, target_value,
         actual_value, actual_duration_sec, calories_kcal, skipped
       ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [
        sessionId,
        ex.exerciseId,
        ex.orderIndex,
        ex.mode,
        ex.targetValue,
        ex.actualValue,
        ex.actualDurationSec,
        ex.caloriesKcal,
        ex.skipped,
      ]
    );
  }

  await conn.query(
    `INSERT IGNORE INTO sync_mutations (client_mutation_id, user_id, entity_type, entity_id)
     VALUES (?, ?, 'SESSION', ?)`,
    [clientMutationId, userId, sessionId]
  );

  let planProgress = null;
  let newlyUnlocked = [];
  let summaryStats = null;

  if ((payload.status || 'COMPLETED') === 'COMPLETED') {
    await recomputeDailySummary(conn, userId, payload.localDate);
    if (payload.sourceType === 'PLAN_DAY' && payload.planId && payload.planDayNumber) {
      planProgress = await advancePlanEnrollment(conn, userId, payload.planId, payload.planDayNumber);
    }
    const evaluated = await evaluateAndUnlockAchievements(conn, userId, payload.localDate);
    newlyUnlocked = evaluated.newlyUnlocked;
    summaryStats = evaluated.stats;
  }

  const [[session]] = await conn.query('SELECT * FROM workout_sessions WHERE id = ?', [sessionId]);
  return { session, deduplicated: false, newlyUnlocked, planProgress, summaryStats };
}

async function recordWeightLog(conn, userId, payload) {
  const clientMutationId = payload.clientMutationId || crypto.randomUUID();
  const [[existing]] = await conn.query(
    'SELECT * FROM weight_logs WHERE client_mutation_id = ? LIMIT 1',
    [clientMutationId]
  );
  if (existing) {
    if (existing.user_id !== userId) {
      throw new AppError(409, 'MUTATION_CONFLICT', 'clientMutationId belongs to another user');
    }
    return { log: existing, deduplicated: true };
  }

  const [[profile]] = await conn.query(
    'SELECT height_cm FROM user_profiles WHERE user_id = ?',
    [userId]
  );
  const heightCm = Number(payload.heightCm ?? profile?.height_cm ?? 170);
  const bmi = computeBmi(payload.weightKg, heightCm);
  const id = payload.id || crypto.randomUUID();

  await conn.query(
    `INSERT INTO weight_logs (id, user_id, weight_kg, height_cm_snapshot, bmi_value, logged_date, note, client_mutation_id)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
    [id, userId, payload.weightKg, heightCm, bmi, payload.loggedDate, payload.note || null, clientMutationId]
  );

  await conn.query(
    `UPDATE user_profiles SET current_weight_kg = ?, height_cm = ? WHERE user_id = ?`,
    [payload.weightKg, heightCm, userId]
  );

  await conn.query(
    `INSERT IGNORE INTO sync_mutations (client_mutation_id, user_id, entity_type, entity_id)
     VALUES (?, ?, 'WEIGHT_LOG', ?)`,
    [clientMutationId, userId, id]
  );

  const [[log]] = await conn.query('SELECT * FROM weight_logs WHERE id = ?', [id]);
  return {
    log: { ...log, bmi_category: bmiCategory(Number(log.bmi_value)) },
    deduplicated: false,
  };
}

module.exports = { recordSession, recordWeightLog };
