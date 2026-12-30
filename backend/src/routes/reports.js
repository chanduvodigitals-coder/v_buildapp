'use strict';

const express = require('express');
const { z } = require('zod');
const { pool, withTransaction } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { computeBmi, bmiCategory, toIsoDate } = require('../utils/metrics');
const { requireAuth } = require('../middleware/auth');
const { validateBody, validateQuery } = require('../middleware/validate');
const { getUserSummaryStats } = require('../services/activityService');
const { recordWeightLog } = require('../services/sessionService');

const router = express.Router();
router.use(requireAuth);

const weightSchema = z.object({
  id: z.string().uuid().optional(),
  clientMutationId: z.string().uuid().optional(),
  weightKg: z.number().min(20).max(350),
  heightCm: z.number().min(80).max(260).optional(),
  loggedDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
  note: z.string().trim().max(255).nullable().optional(),
});

router.get(
  '/summary',
  asyncHandler(async (req, res) => {
    const refDate =
      typeof req.query.today === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(req.query.today)
        ? req.query.today
        : toIsoDate(Date.now());
    const tzOffsetMin = Number.isFinite(Number(req.query.tzOffsetMin))
      ? Number(req.query.tzOffsetMin)
      : 330; // Default IST (+05:30)
    const stats = await getUserSummaryStats(pool, req.user.id, refDate);
    const [[profile]] = await pool.query(
      'SELECT height_cm, current_weight_kg, target_weight_kg FROM user_profiles WHERE user_id = ?',
      [req.user.id]
    );
    const heightCm = profile ? Number(profile.height_cm) : 170;
    const currentWeightKg = profile ? Number(profile.current_weight_kg) : 70;
    const bmi = computeBmi(currentWeightKg, heightCm);

    // Real-time morning / afternoon / evening / night breakdown for today
    const [todaySessions] = await pool.query(
      `SELECT id, workout_id, workout_title_snapshot, started_at, completed_at, duration_sec, calories_kcal, difficulty_rating
       FROM workout_sessions
       WHERE user_id = ? AND local_date = ? AND status = 'COMPLETED' AND deleted_at IS NULL
       ORDER BY started_at ASC`,
      [req.user.id, refDate]
    );
    const breakdown = {
      morningCalories: 0,
      afternoonCalories: 0,
      eveningCalories: 0,
      nightCalories: 0,
      morningMinutes: 0,
      afternoonMinutes: 0,
      eveningMinutes: 0,
      nightMinutes: 0,
      morningWorkouts: 0,
      afternoonWorkouts: 0,
      eveningWorkouts: 0,
      nightWorkouts: 0,
      totalTodayCalories: 0,
      totalTodayMinutes: 0,
    };
    for (const s of todaySessions) {
      const dt = new Date(s.started_at);
      const localMs = dt.getTime() + tzOffsetMin * 60_000;
      const hour = new Date(localMs).getUTCHours();
      const kcal = Number(s.calories_kcal || 0);
      const mins = Math.max(1, Math.round(Number(s.duration_sec || 0) / 60));
      breakdown.totalTodayCalories += kcal;
      breakdown.totalTodayMinutes += mins;
      if (hour >= 4 && hour < 12) {
        breakdown.morningCalories += kcal;
        breakdown.morningMinutes += mins;
        breakdown.morningWorkouts += 1;
      } else if (hour >= 12 && hour < 17) {
        breakdown.afternoonCalories += kcal;
        breakdown.afternoonMinutes += mins;
        breakdown.afternoonWorkouts += 1;
      } else if (hour >= 17 && hour < 21) {
        breakdown.eveningCalories += kcal;
        breakdown.eveningMinutes += mins;
        breakdown.eveningWorkouts += 1;
      } else {
        breakdown.nightCalories += kcal;
        breakdown.nightMinutes += mins;
        breakdown.nightWorkouts += 1;
      }
    }
    for (const k of ['morningCalories', 'afternoonCalories', 'eveningCalories', 'nightCalories', 'totalTodayCalories']) {
      breakdown[k] = Number(breakdown[k].toFixed(1));
    }

    const [weightRows] = await pool.query(
      `SELECT id, weight_kg, logged_date
       FROM weight_logs
       WHERE user_id = ? AND deleted_at IS NULL
       ORDER BY logged_date DESC, created_at DESC
       LIMIT 30`,
      [req.user.id]
    );
    const [recentRows] = await pool.query(
      `SELECT id, workout_id, workout_title_snapshot, local_date, started_at, duration_sec, calories_kcal, difficulty_rating
       FROM workout_sessions
       WHERE user_id = ? AND status = 'COMPLETED' AND deleted_at IS NULL
       ORDER BY completed_at DESC
       LIMIT 25`,
      [req.user.id]
    );

    res.json({
      ...stats,
      todayBreakdown: breakdown,
      weightLogs: weightRows.reverse().map((r) => ({
        id: r.id,
        weightKg: Number(r.weight_kg),
        loggedDate: String(r.logged_date).slice(0, 10),
      })),
      recentSessions: recentRows.map((s) => ({
        id: s.id,
        workoutId: s.workout_id || 0,
        title: s.workout_title_snapshot,
        localDate: String(s.local_date).slice(0, 10),
        startedAt: s.started_at,
        durationSec: Number(s.duration_sec),
        caloriesKcal: Number(s.calories_kcal),
        rating: s.difficulty_rating || null,
      })),
      bodyMetrics: {
        heightCm,
        currentWeightKg,
        targetWeightKg: profile?.target_weight_kg !== null ? Number(profile.target_weight_kg) : null,
        bmi,
        bmiCategory: bmiCategory(bmi),
      },
    });
  })
);

const calendarQuerySchema = z.object({
  month: z.string().regex(/^\d{4}-\d{2}$/),
});

router.get(
  '/calendar',
  validateQuery(calendarQuerySchema),
  asyncHandler(async (req, res) => {
    const { month } = req.query;
    const start = `${month}-01`;
    const [year, mon] = month.split('-').map(Number);
    const lastDay = new Date(Date.UTC(year, mon, 0)).getUTCDate();
    const end = `${month}-${String(lastDay).padStart(2, '0')}`;

    const [rows] = await pool.query(
      `SELECT local_date, workouts_count, total_duration_sec, total_calories_kcal
       FROM daily_activity_summary
       WHERE user_id = ? AND local_date BETWEEN ? AND ?
       ORDER BY local_date ASC`,
      [req.user.id, start, end]
    );

    res.json({
      month,
      days: rows.map((r) => ({
        date: String(r.local_date).slice(0, 10),
        workoutsCount: Number(r.workouts_count),
        totalDurationSec: Number(r.total_duration_sec),
        totalCaloriesKcal: Number(r.total_calories_kcal),
      })),
    });
  })
);

router.get(
  '/weight',
  asyncHandler(async (req, res) => {
    const range = String(req.query.range || '30d');
    const daysMap = { '7d': 7, '30d': 30, '90d': 90, '365d': 365 };
    const where = ['user_id = ?', 'deleted_at IS NULL'];
    const params = [req.user.id];

    if (daysMap[range]) {
      const fromDate = toIsoDate(Date.now() - daysMap[range] * 86_400_000);
      where.push('logged_date >= ?');
      params.push(fromDate);
    }

    const [rows] = await pool.query(
      `SELECT id, weight_kg, height_cm_snapshot, bmi_value, logged_date, note, created_at
       FROM weight_logs
       WHERE ${where.join(' AND ')}
       ORDER BY logged_date ASC, created_at ASC`,
      params
    );

    const [[profile]] = await pool.query(
      'SELECT height_cm, current_weight_kg, target_weight_kg FROM user_profiles WHERE user_id = ?',
      [req.user.id]
    );
    const latestBmi = profile ? computeBmi(profile.current_weight_kg, profile.height_cm) : 0;

    res.json({
      range,
      current: {
        weightKg: profile ? Number(profile.current_weight_kg) : 70,
        heightCm: profile ? Number(profile.height_cm) : 170,
        targetWeightKg: profile?.target_weight_kg !== null ? Number(profile.target_weight_kg) : null,
        bmi: latestBmi,
        bmiCategory: bmiCategory(latestBmi),
      },
      items: rows.map((r) => ({
        id: r.id,
        weightKg: Number(r.weight_kg),
        heightCm: Number(r.height_cm_snapshot),
        bmi: Number(r.bmi_value),
        bmiCategory: bmiCategory(Number(r.bmi_value)),
        loggedDate: String(r.logged_date).slice(0, 10),
        note: r.note,
      })),
    });
  })
);

router.post(
  '/weight',
  validateBody(weightSchema),
  asyncHandler(async (req, res) => {
    const result = await withTransaction((conn) => recordWeightLog(conn, req.user.id, req.body));
    res.status(result.deduplicated ? 200 : 201).json({
      log: {
        id: result.log.id,
        weightKg: Number(result.log.weight_kg),
        heightCm: Number(result.log.height_cm_snapshot),
        bmi: Number(result.log.bmi_value),
        bmiCategory: bmiCategory(Number(result.log.bmi_value)),
        loggedDate: String(result.log.logged_date).slice(0, 10),
        note: result.log.note,
      },
      deduplicated: result.deduplicated,
    });
  })
);

router.delete(
  '/weight/:id',
  asyncHandler(async (req, res) => {
    const [result] = await pool.query(
      'UPDATE weight_logs SET deleted_at = CURRENT_TIMESTAMP(3) WHERE id = ? AND user_id = ? AND deleted_at IS NULL',
      [req.params.id, req.user.id]
    );
    if (result.affectedRows === 0) {
      throw new AppError(404, 'WEIGHT_LOG_NOT_FOUND', 'Weight log not found');
    }
    res.json({ ok: true });
  })
);

module.exports = router;
