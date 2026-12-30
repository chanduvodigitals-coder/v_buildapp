'use strict';

const crypto = require('crypto');
const express = require('express');
const { pool, withTransaction } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { parseJsonField } = require('../utils/metrics');
const { optionalAuth, requireAuth } = require('../middleware/auth');

const router = express.Router();

router.get(
  '/',
  optionalAuth,
  asyncHandler(async (req, res) => {
    const [plans] = await pool.query('SELECT * FROM workout_plans ORDER BY id ASC');
    const enrollmentMap = new Map();
    if (req.user) {
      const [enrollments] = await pool.query(
        `SELECT * FROM user_plan_enrollments WHERE user_id = ? AND status = 'ACTIVE'`,
        [req.user.id]
      );
      for (const e of enrollments) {
        enrollmentMap.set(e.plan_id, {
          id: e.id,
          currentDay: Number(e.current_day),
          completedDays: parseJsonField(e.completed_days_json, []),
          status: e.status,
          startedAt: e.started_at,
        });
      }
    }

    res.json({
      items: plans.map((p) => ({
        id: p.id,
        slug: p.slug,
        title: p.title,
        description: p.description,
        totalDays: Number(p.total_days),
        difficulty: Number(p.difficulty),
        coverImageUrl: p.cover_image_url,
        enrollment: enrollmentMap.get(p.id) || null,
      })),
    });
  })
);

router.get(
  '/:id',
  optionalAuth,
  asyncHandler(async (req, res) => {
    const planId = Number(req.params.id);
    if (!Number.isInteger(planId) || planId <= 0) {
      throw new AppError(400, 'INVALID_ID', 'Plan id must be a positive integer');
    }
    const [[plan]] = await pool.query('SELECT * FROM workout_plans WHERE id = ? LIMIT 1', [planId]);
    if (!plan) throw new AppError(404, 'PLAN_NOT_FOUND', 'Workout plan not found');

    const [days] = await pool.query(
      `SELECT pd.*, w.title AS workout_title, w.estimated_duration_sec, w.estimated_calories, w.difficulty AS workout_difficulty,
              (SELECT COUNT(*) FROM workout_exercises we WHERE we.workout_id = w.id) AS exercise_count
       FROM plan_days pd
       LEFT JOIN workouts w ON w.id = pd.workout_id
       WHERE pd.plan_id = ?
       ORDER BY pd.day_number ASC`,
      [planId]
    );

    let enrollment = null;
    if (req.user) {
      const [[row]] = await pool.query(
        `SELECT * FROM user_plan_enrollments
         WHERE user_id = ? AND plan_id = ?
         ORDER BY started_at DESC LIMIT 1`,
        [req.user.id, planId]
      );
      if (row) {
        enrollment = {
          id: row.id,
          currentDay: Number(row.current_day),
          completedDays: parseJsonField(row.completed_days_json, []),
          status: row.status,
          startedAt: row.started_at,
          completedAt: row.completed_at,
        };
      }
    }

    res.json({
      plan: {
        id: plan.id,
        slug: plan.slug,
        title: plan.title,
        description: plan.description,
        totalDays: Number(plan.total_days),
        difficulty: Number(plan.difficulty),
        coverImageUrl: plan.cover_image_url,
        enrollment,
        days: days.map((d) => ({
          dayNumber: Number(d.day_number),
          weekNumber: Number(d.week_number),
          title: d.title,
          isRestDay: Boolean(d.is_rest_day),
          workoutId: d.workout_id,
          workoutTitle: d.workout_title,
          estimatedDurationSec: d.estimated_duration_sec ? Number(d.estimated_duration_sec) : 0,
          estimatedCalories: d.estimated_calories ? Number(d.estimated_calories) : 0,
          exerciseCount: Number(d.exercise_count || 0),
        })),
      },
    });
  })
);

router.post(
  '/:id/enroll',
  requireAuth,
  asyncHandler(async (req, res) => {
    const planId = Number(req.params.id);
    if (!Number.isInteger(planId) || planId <= 0) {
      throw new AppError(400, 'INVALID_ID', 'Plan id must be a positive integer');
    }

    const enrollment = await withTransaction(async (conn) => {
      const [[plan]] = await conn.query('SELECT id FROM workout_plans WHERE id = ? LIMIT 1', [planId]);
      if (!plan) throw new AppError(404, 'PLAN_NOT_FOUND', 'Workout plan not found');

      await conn.query(
        `UPDATE user_plan_enrollments SET status = 'ABANDONED'
         WHERE user_id = ? AND plan_id = ? AND status = 'ACTIVE'`,
        [req.user.id, planId]
      );

      const id = crypto.randomUUID();
      await conn.query(
        `INSERT INTO user_plan_enrollments (id, user_id, plan_id, current_day, completed_days_json, status)
         VALUES (?, ?, ?, 1, '[]', 'ACTIVE')`,
        [id, req.user.id, planId]
      );
      return { id, planId, currentDay: 1, completedDays: [], status: 'ACTIVE' };
    });

    res.status(201).json({ enrollment });
  })
);

module.exports = router;
