'use strict';

const crypto = require('crypto');
const express = require('express');
const { z } = require('zod');
const { pool, withTransaction } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { computeExerciseCalories } = require('../utils/metrics');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { getUserEntitlement, FREE_CUSTOM_WORKOUT_LIMIT } = require('../middleware/entitlements');

const router = express.Router();
router.use(requireAuth);

const customExerciseSchema = z.object({
  exerciseId: z.number().int().positive(),
  mode: z.enum(['TIME', 'REPS']),
  targetValue: z.number().int().min(1).max(600),
  restAfterSec: z.number().int().min(0).max(300).default(25),
});

const customWorkoutSchema = z.object({
  id: z.string().uuid().optional(),
  title: z.string().trim().min(1).max(120),
  description: z.string().trim().max(255).nullable().optional(),
  focusAreaId: z.number().int().positive().nullable().optional(),
  exercises: z.array(customExerciseSchema).min(1).max(40),
});

async function computeCustomEstimates(conn, userId, exercises) {
  const [[profile]] = await conn.query('SELECT current_weight_kg FROM user_profiles WHERE user_id = ?', [
    userId,
  ]);
  const weightKg = profile ? Number(profile.current_weight_kg) : 70;
  const exIds = Array.from(new Set(exercises.map((e) => e.exerciseId)));
  const [rows] = await conn.query(
    `SELECT id, met_value, sec_per_rep FROM exercises WHERE id IN (${exIds.map(() => '?').join(',')})`,
    exIds
  );
  const metaMap = new Map(rows.map((r) => [r.id, r]));

  let durationSec = 0;
  let calories = 0;
  for (const item of exercises) {
    const meta = metaMap.get(item.exerciseId);
    if (!meta) throw new AppError(400, 'INVALID_EXERCISE', `Unknown exerciseId: ${item.exerciseId}`);
    const activeSec = item.mode === 'TIME' ? item.targetValue : item.targetValue * Number(meta.sec_per_rep);
    durationSec += activeSec + item.restAfterSec;
    calories += computeExerciseCalories(meta.met_value, weightKg, activeSec);
  }
  return { durationSec: Math.round(durationSec), calories: Math.max(1, Math.round(calories)) };
}

async function fetchCustomWorkoutDetail(conn, id, userId) {
  const [[cw]] = await conn.query(
    `SELECT * FROM custom_workouts WHERE id = ? AND user_id = ? AND deleted_at IS NULL LIMIT 1`,
    [id, userId]
  );
  if (!cw) return null;
  const [items] = await conn.query(
    `SELECT cwe.*, e.name, e.slug, e.primary_muscle, e.thumbnail_url, e.animation_url, e.difficulty
     FROM custom_workout_exercises cwe
     JOIN exercises e ON e.id = cwe.exercise_id
     WHERE cwe.custom_workout_id = ?
     ORDER BY cwe.order_index ASC`,
    [id]
  );
  return {
    id: cw.id,
    title: cw.title,
    description: cw.description,
    focusAreaId: cw.focus_area_id,
    estimatedDurationSec: Number(cw.estimated_duration_sec),
    estimatedCalories: Number(cw.estimated_calories),
    createdAt: cw.created_at,
    updatedAt: cw.updated_at,
    exercises: items.map((i) => ({
      id: i.id,
      exerciseId: i.exercise_id,
      orderIndex: Number(i.order_index),
      mode: i.mode,
      targetValue: Number(i.target_value),
      restAfterSec: Number(i.rest_after_sec),
      name: i.name,
      slug: i.slug,
      primaryMuscle: i.primary_muscle,
      thumbnailUrl: i.thumbnail_url,
      animationUrl: i.animation_url,
      difficulty: Number(i.difficulty),
    })),
  };
}

router.get(
  '/',
  asyncHandler(async (req, res) => {
    const [rows] = await pool.query(
      `SELECT cw.*,
              (SELECT COUNT(*) FROM custom_workout_exercises cwe WHERE cwe.custom_workout_id = cw.id) AS exercise_count
       FROM custom_workouts cw
       WHERE cw.user_id = ? AND cw.deleted_at IS NULL
       ORDER BY cw.updated_at DESC`,
      [req.user.id]
    );
    res.json({
      items: rows.map((cw) => ({
        id: cw.id,
        title: cw.title,
        description: cw.description,
        focusAreaId: cw.focus_area_id,
        estimatedDurationSec: Number(cw.estimated_duration_sec),
        estimatedCalories: Number(cw.estimated_calories),
        exerciseCount: Number(cw.exercise_count),
        createdAt: cw.created_at,
        updatedAt: cw.updated_at,
      })),
    });
  })
);

router.get(
  '/:id',
  asyncHandler(async (req, res) => {
    const detail = await fetchCustomWorkoutDetail(pool, req.params.id, req.user.id);
    if (!detail) throw new AppError(404, 'CUSTOM_WORKOUT_NOT_FOUND', 'Custom workout not found');
    res.json({ customWorkout: detail });
  })
);

router.post(
  '/',
  validateBody(customWorkoutSchema),
  asyncHandler(async (req, res) => {
    const ent = await getUserEntitlement(pool, req.user.id);
    if (ent.accessState === 'EXPIRED') {
      throw new AppError(403, 'TRIAL_EXPIRED', 'Your 1-day free trial expired. Upgrade to PRO for unlimited custom workouts.', {
        upgradeRequired: true,
      });
    }
    if (!ent.isPro) {
      const [[cnt]] = await pool.query(
        'SELECT COUNT(*) AS c FROM custom_workouts WHERE user_id = ? AND deleted_at IS NULL',
        [req.user.id]
      );
      if (Number(cnt.c) >= FREE_CUSTOM_WORKOUT_LIMIT) {
        throw new AppError(403, 'PRO_REQUIRED', `Free trial allows up to ${FREE_CUSTOM_WORKOUT_LIMIT} custom workouts. Upgrade to PRO for unlimited routines.`, {
          upgradeRequired: true,
        });
      }
    }
    const detail = await withTransaction(async (conn) => {
      const est = await computeCustomEstimates(conn, req.user.id, req.body.exercises);
      const id = req.body.id || crypto.randomUUID();
      await conn.query(
        `INSERT INTO custom_workouts (id, user_id, title, description, focus_area_id, estimated_duration_sec, estimated_calories)
         VALUES (?, ?, ?, ?, ?, ?, ?)`,
        [
          id,
          req.user.id,
          req.body.title,
          req.body.description || null,
          req.body.focusAreaId || null,
          est.durationSec,
          est.calories,
        ]
      );
      for (let i = 0; i < req.body.exercises.length; i += 1) {
        const ex = req.body.exercises[i];
        await conn.query(
          `INSERT INTO custom_workout_exercises (id, custom_workout_id, exercise_id, order_index, mode, target_value, rest_after_sec)
           VALUES (?, ?, ?, ?, ?, ?, ?)`,
          [crypto.randomUUID(), id, ex.exerciseId, i, ex.mode, ex.targetValue, ex.restAfterSec]
        );
      }
      return fetchCustomWorkoutDetail(conn, id, req.user.id);
    });
    res.status(201).json({ customWorkout: detail });
  })
);

router.put(
  '/:id',
  validateBody(customWorkoutSchema),
  asyncHandler(async (req, res) => {
    const detail = await withTransaction(async (conn) => {
      const [[existing]] = await conn.query(
        'SELECT id FROM custom_workouts WHERE id = ? AND user_id = ? AND deleted_at IS NULL',
        [req.params.id, req.user.id]
      );
      if (!existing) throw new AppError(404, 'CUSTOM_WORKOUT_NOT_FOUND', 'Custom workout not found');

      const est = await computeCustomEstimates(conn, req.user.id, req.body.exercises);
      await conn.query(
        `UPDATE custom_workouts
         SET title = ?, description = ?, focus_area_id = ?, estimated_duration_sec = ?, estimated_calories = ?
         WHERE id = ? AND user_id = ?`,
        [
          req.body.title,
          req.body.description || null,
          req.body.focusAreaId || null,
          est.durationSec,
          est.calories,
          req.params.id,
          req.user.id,
        ]
      );
      await conn.query('DELETE FROM custom_workout_exercises WHERE custom_workout_id = ?', [req.params.id]);
      for (let i = 0; i < req.body.exercises.length; i += 1) {
        const ex = req.body.exercises[i];
        await conn.query(
          `INSERT INTO custom_workout_exercises (id, custom_workout_id, exercise_id, order_index, mode, target_value, rest_after_sec)
           VALUES (?, ?, ?, ?, ?, ?, ?)`,
          [crypto.randomUUID(), req.params.id, ex.exerciseId, i, ex.mode, ex.targetValue, ex.restAfterSec]
        );
      }
      return fetchCustomWorkoutDetail(conn, req.params.id, req.user.id);
    });
    res.json({ customWorkout: detail });
  })
);

router.delete(
  '/:id',
  asyncHandler(async (req, res) => {
    const [result] = await pool.query(
      'UPDATE custom_workouts SET deleted_at = CURRENT_TIMESTAMP(3) WHERE id = ? AND user_id = ? AND deleted_at IS NULL',
      [req.params.id, req.user.id]
    );
    if (result.affectedRows === 0) {
      throw new AppError(404, 'CUSTOM_WORKOUT_NOT_FOUND', 'Custom workout not found');
    }
    res.json({ ok: true });
  })
);

module.exports = router;
