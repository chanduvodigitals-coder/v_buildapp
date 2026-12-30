'use strict';

const express = require('express');
const { z } = require('zod');
const { pool, withTransaction } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { requireAuth } = require('../middleware/auth');
const { validateBody, validateQuery } = require('../middleware/validate');
const { recordSession } = require('../services/sessionService');
const { recomputeDailySummary } = require('../services/activityService');

const router = express.Router();
router.use(requireAuth);

const sessionExerciseSchema = z.object({
  exerciseId: z.number().int().positive(),
  orderIndex: z.number().int().min(0).optional(),
  mode: z.enum(['TIME', 'REPS']),
  targetValue: z.number().int().min(0).max(1000),
  actualValue: z.number().int().min(0).max(1000),
  actualDurationSec: z.number().int().min(0).max(7200).optional(),
  skipped: z.boolean().default(false),
});

const createSessionSchema = z.object({
  id: z.string().uuid().optional(),
  clientMutationId: z.string().uuid().optional(),
  sourceType: z.enum(['PRESET', 'PLAN_DAY', 'CUSTOM']),
  workoutId: z.number().int().positive().nullable().optional(),
  planId: z.number().int().positive().nullable().optional(),
  planDayNumber: z.number().int().min(1).max(365).nullable().optional(),
  customWorkoutId: z.string().uuid().nullable().optional(),
  workoutTitleSnapshot: z.string().trim().min(1).max(120).optional(),
  startedAt: z.string().datetime(),
  completedAt: z.string().datetime(),
  localDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
  durationSec: z.number().int().min(1).max(14400),
  caloriesKcal: z.number().min(0).max(5000).optional(),
  exercisesCompleted: z.number().int().min(0).max(100).optional(),
  exercisesTotal: z.number().int().min(0).max(100).optional(),
  difficultyRating: z.enum(['TOO_EASY', 'JUST_RIGHT', 'TOO_HARD']).nullable().optional(),
  status: z.enum(['COMPLETED', 'ABORTED']).default('COMPLETED'),
  quitReason: z.string().trim().max(64).nullable().optional(),
  exercises: z.array(sessionExerciseSchema).max(60).optional(),
});

const listQuerySchema = z.object({
  from: z.string().regex(/^\d{4}-\d{2}-\d{2}$/).optional(),
  to: z.string().regex(/^\d{4}-\d{2}-\d{2}$/).optional(),
  page: z.coerce.number().int().min(1).default(1),
  limit: z.coerce.number().int().min(1).max(100).default(20),
});

function formatSession(s) {
  return {
    id: s.id,
    sourceType: s.source_type,
    workoutId: s.workout_id,
    planId: s.plan_id,
    planDayNumber: s.plan_day_number,
    customWorkoutId: s.custom_workout_id,
    workoutTitleSnapshot: s.workout_title_snapshot,
    startedAt: s.started_at,
    completedAt: s.completed_at,
    localDate: String(s.local_date).slice(0, 10),
    durationSec: Number(s.duration_sec),
    caloriesKcal: Number(s.calories_kcal),
    exercisesCompleted: Number(s.exercises_completed),
    exercisesTotal: Number(s.exercises_total),
    difficultyRating: s.difficulty_rating,
    status: s.status,
    quitReason: s.quit_reason,
    clientMutationId: s.client_mutation_id,
  };
}

router.post(
  '/',
  validateBody(createSessionSchema),
  asyncHandler(async (req, res) => {
    const result = await withTransaction((conn) => recordSession(conn, req.user.id, req.body));
    res.status(result.deduplicated ? 200 : 201).json({
      session: formatSession(result.session),
      deduplicated: result.deduplicated,
      planProgress: result.planProgress,
      newlyUnlockedAchievements: result.newlyUnlocked,
      summary: result.summaryStats,
    });
  })
);

router.get(
  '/',
  validateQuery(listQuerySchema),
  asyncHandler(async (req, res) => {
    const { from, to, page, limit } = req.query;
    const where = ['user_id = ?', 'deleted_at IS NULL'];
    const params = [req.user.id];
    if (from) {
      where.push('local_date >= ?');
      params.push(from);
    }
    if (to) {
      where.push('local_date <= ?');
      params.push(to);
    }
    const whereSql = where.join(' AND ');
    const offset = (page - 1) * limit;

    const [[countRow]] = await pool.query(`SELECT COUNT(*) AS total FROM workout_sessions WHERE ${whereSql}`, params);
    const [rows] = await pool.query(
      `SELECT * FROM workout_sessions WHERE ${whereSql} ORDER BY completed_at DESC LIMIT ? OFFSET ?`,
      [...params, limit, offset]
    );
    res.json({
      items: rows.map(formatSession),
      pagination: { page, limit, total: Number(countRow.total) },
    });
  })
);

const resumeSchema = z.object({
  exerciseIndex: z.number().int().min(0).max(200),
  totalExercises: z.number().int().min(1).max(200),
  percentComplete: z.number().int().min(0).max(100),
  elapsedSec: z.number().int().min(0).max(14400).default(0),
  quitReason: z.string().trim().max(64).nullable().optional(),
});

const ratingSchema = z.object({
  difficultyRating: z.enum(['TOO_EASY', 'JUST_RIGHT', 'TOO_HARD']),
});

router.get(
  '/resume',
  asyncHandler(async (req, res) => {
    const [rows] = await pool.query(
      'SELECT * FROM workout_resume_states WHERE user_id = ? ORDER BY updated_at DESC',
      [req.user.id]
    );
    res.json({
      items: rows.map((r) => ({
        workoutId: Number(r.workout_id),
        exerciseIndex: Number(r.exercise_index),
        totalExercises: Number(r.total_exercises),
        percentComplete: Number(r.percent_complete),
        elapsedSec: Number(r.elapsed_sec),
        quitReason: r.quit_reason,
        updatedAt: r.updated_at,
      })),
    });
  })
);

router.put(
  '/resume/:workoutId',
  validateBody(resumeSchema),
  asyncHandler(async (req, res) => {
    const workoutId = Number(req.params.workoutId);
    if (!Number.isInteger(workoutId) || workoutId <= 0) {
      throw new AppError(400, 'INVALID_ID', 'workoutId must be a positive integer');
    }
    const { exerciseIndex, totalExercises, percentComplete, elapsedSec, quitReason } = req.body;
    await pool.query(
      `INSERT INTO workout_resume_states (user_id, workout_id, exercise_index, total_exercises, percent_complete, elapsed_sec, quit_reason)
       VALUES (?, ?, ?, ?, ?, ?, ?)
       ON DUPLICATE KEY UPDATE
         exercise_index = VALUES(exercise_index),
         total_exercises = VALUES(total_exercises),
         percent_complete = VALUES(percent_complete),
         elapsed_sec = VALUES(elapsed_sec),
         quit_reason = VALUES(quit_reason)`,
      [req.user.id, workoutId, exerciseIndex, totalExercises, percentComplete, elapsedSec, quitReason || null]
    );
    res.json({ ok: true, workoutId, exerciseIndex, totalExercises, percentComplete });
  })
);

router.delete(
  '/resume/:workoutId',
  asyncHandler(async (req, res) => {
    const workoutId = Number(req.params.workoutId);
    await pool.query('DELETE FROM workout_resume_states WHERE user_id = ? AND workout_id = ?', [
      req.user.id,
      workoutId,
    ]);
    res.json({ ok: true });
  })
);

router.patch(
  '/:id/rating',
  validateBody(ratingSchema),
  asyncHandler(async (req, res) => {
    const [result] = await pool.query(
      'UPDATE workout_sessions SET difficulty_rating = ? WHERE id = ? AND user_id = ? AND deleted_at IS NULL',
      [req.body.difficultyRating, req.params.id, req.user.id]
    );
    if (result.affectedRows === 0) {
      throw new AppError(404, 'SESSION_NOT_FOUND', 'Workout session not found');
    }
    res.json({ ok: true, difficultyRating: req.body.difficultyRating });
  })
);

router.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const [[s]] = await pool.query(
      'SELECT * FROM workout_sessions WHERE id = ? AND user_id = ? AND deleted_at IS NULL LIMIT 1',
      [req.params.id, req.user.id]
    );
    if (!s) throw new AppError(404, 'SESSION_NOT_FOUND', 'Workout session not found');

    const [items] = await pool.query(
      `SELECT wse.*, e.name, e.slug, e.thumbnail_url
       FROM workout_session_exercises wse
       JOIN exercises e ON e.id = wse.exercise_id
       WHERE wse.session_id = ?
       ORDER BY wse.order_index ASC`,
      [s.id]
    );
    res.json({
      session: {
        ...formatSession(s),
        exercises: items.map((i) => ({
          exerciseId: i.exercise_id,
          name: i.name,
          slug: i.slug,
          thumbnailUrl: i.thumbnail_url,
          orderIndex: Number(i.order_index),
          mode: i.mode,
          targetValue: Number(i.target_value),
          actualValue: Number(i.actual_value),
          actualDurationSec: Number(i.actual_duration_sec),
          caloriesKcal: Number(i.calories_kcal),
          skipped: Boolean(i.skipped),
        })),
      },
    });
  })
);

router.delete(
  '/:id',
  asyncHandler(async (req, res) => {
    await withTransaction(async (conn) => {
      const [[s]] = await conn.query(
        'SELECT id, local_date FROM workout_sessions WHERE id = ? AND user_id = ? AND deleted_at IS NULL LIMIT 1',
        [req.params.id, req.user.id]
      );
      if (!s) throw new AppError(404, 'SESSION_NOT_FOUND', 'Workout session not found');
      await conn.query('UPDATE workout_sessions SET deleted_at = CURRENT_TIMESTAMP(3) WHERE id = ?', [s.id]);
      await recomputeDailySummary(conn, req.user.id, String(s.local_date).slice(0, 10));
    });
    res.json({ ok: true });
  })
);

module.exports = router;
