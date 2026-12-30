'use strict';

const express = require('express');
const { z } = require('zod');
const { pool } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { parseJsonField } = require('../utils/metrics');
const { validateQuery } = require('../middleware/validate');

const router = express.Router();

function formatExercise(row, steps = undefined) {
  const out = {
    id: row.id,
    slug: row.slug,
    name: row.name,
    focusAreaId: row.focus_area_id,
    focusSlug: row.focus_slug,
    primaryMuscle: row.primary_muscle,
    secondaryMuscles: parseJsonField(row.secondary_muscles, []),
    defaultMode: row.default_mode,
    defaultValue: Number(row.default_value),
    secPerRep: Number(row.sec_per_rep),
    metValue: Number(row.met_value),
    difficulty: Number(row.difficulty),
    equipmentRequired: Boolean(row.equipment_required),
    equipment: row.equipment || (row.equipment_required ? 'Dumbbell' : 'Body Weight'),
    animType: row.anim_type || 'ARM_CIRCLE',
    isUnilateral: Boolean(row.is_unilateral),
    isJumping: Boolean(row.is_jumping),
    recommended: Boolean(row.is_recommended),
    animationUrl: row.animation_url,
    thumbnailUrl: row.thumbnail_url,
    videoUrl: row.video_url || row.gif_url || null,
    gifUrl: row.gif_url || null,
    tips: row.tips,
    commonMistakes: row.common_mistakes,
    breathingGuide: row.breathing_guide,
  };
  if (steps !== undefined) {
    out.instructions = steps;
  }
  return out;
}

router.get(
  '/catalog/sync',
  asyncHandler(async (req, res) => {
    const sinceVersion = Number(req.query.sinceVersion || 0);
    const [[ver]] = await pool.query('SELECT catalog_version, updated_at FROM content_versions WHERE id = 1');
    const currentVersion = ver ? Number(ver.catalog_version) : 1;

    if (sinceVersion >= currentVersion && sinceVersion > 0) {
      return res.json({ upToDate: true, catalogVersion: currentVersion });
    }

    const [focusAreas] = await pool.query('SELECT * FROM body_focus_areas ORDER BY sort_order ASC');
    const [categories] = await pool.query('SELECT * FROM workout_categories ORDER BY section ASC, sort_order ASC');
    const [exercises] = await pool.query(
      `SELECT e.*, b.slug AS focus_slug
       FROM exercises e
       JOIN body_focus_areas b ON b.id = e.focus_area_id
       ORDER BY e.focus_area_id ASC, e.difficulty ASC, e.name ASC`
    );
    const [instructions] = await pool.query(
      'SELECT exercise_id, step_no, instruction_text FROM exercise_instructions ORDER BY exercise_id ASC, step_no ASC'
    );
    const stepMap = new Map();
    for (const s of instructions) {
      if (!stepMap.has(s.exercise_id)) stepMap.set(s.exercise_id, []);
      stepMap.get(s.exercise_id).push(s.instruction_text);
    }

    const [workouts] = await pool.query(
      `SELECT w.*, b.slug AS focus_slug, c.slug AS category_slug
       FROM workouts w
       LEFT JOIN body_focus_areas b ON b.id = w.focus_area_id
       LEFT JOIN workout_categories c ON c.id = w.category_id
       ORDER BY w.sort_order ASC`
    );
    const [workoutExercises] = await pool.query(
      'SELECT workout_id, exercise_id, order_index, mode, target_value, rest_after_sec FROM workout_exercises ORDER BY workout_id ASC, order_index ASC'
    );
    const weMap = new Map();
    for (const we of workoutExercises) {
      if (!weMap.has(we.workout_id)) weMap.set(we.workout_id, []);
      weMap.get(we.workout_id).push({
        exerciseId: we.exercise_id,
        orderIndex: Number(we.order_index),
        mode: we.mode,
        targetValue: Number(we.target_value),
        restAfterSec: Number(we.rest_after_sec),
      });
    }

    const [plans] = await pool.query('SELECT * FROM workout_plans ORDER BY id ASC');
    const [planDays] = await pool.query('SELECT * FROM plan_days ORDER BY plan_id ASC, day_number ASC');
    const pdMap = new Map();
    for (const d of planDays) {
      if (!pdMap.has(d.plan_id)) pdMap.set(d.plan_id, []);
      pdMap.get(d.plan_id).push({
        dayNumber: Number(d.day_number),
        weekNumber: Number(d.week_number),
        workoutId: d.workout_id,
        isRestDay: Boolean(d.is_rest_day),
        title: d.title,
      });
    }

    const [achievements] = await pool.query('SELECT * FROM achievements ORDER BY sort_order ASC');

    return res.json({
      upToDate: false,
      catalogVersion: currentVersion,
      updatedAt: ver?.updated_at || null,
      focusAreas: focusAreas.map((f) => ({
        id: f.id,
        slug: f.slug,
        name: f.name,
        description: f.description,
        iconUrl: f.icon_url,
        sortOrder: Number(f.sort_order),
      })),
      categories: categories.map((c) => ({
        id: c.id,
        slug: c.slug,
        name: c.name,
        section: c.section,
        sortOrder: Number(c.sort_order),
      })),
      exercises: exercises.map((ex) => formatExercise(ex, stepMap.get(ex.id) || [])),
      workouts: workouts.map((w) => ({
        id: w.id,
        slug: w.slug,
        title: w.title,
        subtitle: w.subtitle,
        focusAreaId: w.focus_area_id,
        focusSlug: w.focus_slug,
        categoryId: w.category_id,
        categorySlug: w.category_slug,
        difficulty: Number(w.difficulty),
        estimatedDurationSec: Number(w.estimated_duration_sec),
        estimatedCalories: Number(w.estimated_calories),
        coverImageUrl: w.cover_image_url,
        isFeatured: Boolean(w.is_featured),
        sortOrder: Number(w.sort_order),
        exercises: weMap.get(w.id) || [],
      })),
      plans: plans.map((p) => ({
        id: p.id,
        slug: p.slug,
        title: p.title,
        description: p.description,
        totalDays: Number(p.total_days),
        difficulty: Number(p.difficulty),
        coverImageUrl: p.cover_image_url,
        days: pdMap.get(p.id) || [],
      })),
      achievements: achievements.map((a) => ({
        id: a.id,
        slug: a.slug,
        title: a.title,
        description: a.description,
        metricType: a.metric_type,
        threshold: Number(a.threshold),
        badgeIconUrl: a.badge_icon_url,
      })),
    });
  })
);

const exercisesQuerySchema = z.object({
  focus: z.string().trim().max(64).optional(),
  q: z.string().trim().max(80).optional(),
  difficulty: z.coerce.number().int().min(1).max(3).optional(),
  jumping: z.enum(['true', 'false']).optional(),
  page: z.coerce.number().int().min(1).default(1),
  limit: z.coerce.number().int().min(1).max(600).default(50),
});

router.get(
  '/exercises',
  validateQuery(exercisesQuerySchema),
  asyncHandler(async (req, res) => {
    const { focus, q, difficulty, jumping, page, limit } = req.query;
    const where = [];
    const params = [];
    if (focus) {
      where.push('b.slug = ?');
      params.push(focus);
    }
    if (q) {
      where.push('(e.name LIKE ? OR e.primary_muscle LIKE ?)');
      params.push(`%${q}%`, `%${q}%`);
    }
    if (difficulty) {
      where.push('e.difficulty = ?');
      params.push(difficulty);
    }
    if (jumping !== undefined) {
      where.push('e.is_jumping = ?');
      params.push(jumping === 'true' ? 1 : 0);
    }
    const whereSql = where.length ? `WHERE ${where.join(' AND ')}` : '';
    const offset = (page - 1) * limit;

    const [[countRow]] = await pool.query(
      `SELECT COUNT(*) AS total FROM exercises e JOIN body_focus_areas b ON b.id = e.focus_area_id ${whereSql}`,
      params
    );
    const [rows] = await pool.query(
      `SELECT e.*, b.slug AS focus_slug
       FROM exercises e
       JOIN body_focus_areas b ON b.id = e.focus_area_id
       ${whereSql}
       ORDER BY e.focus_area_id ASC, e.difficulty ASC, e.name ASC
       LIMIT ? OFFSET ?`,
      [...params, limit, offset]
    );
    res.json({
      items: rows.map((r) => formatExercise(r)),
      pagination: { page, limit, total: Number(countRow.total) },
    });
  })
);

router.get(
  '/exercises/:id',
  asyncHandler(async (req, res) => {
    const id = Number(req.params.id);
    if (!Number.isInteger(id) || id <= 0) {
      throw new AppError(400, 'INVALID_ID', 'Exercise id must be a positive integer');
    }
    const [[row]] = await pool.query(
      `SELECT e.*, b.slug AS focus_slug
       FROM exercises e
       JOIN body_focus_areas b ON b.id = e.focus_area_id
       WHERE e.id = ? LIMIT 1`,
      [id]
    );
    if (!row) throw new AppError(404, 'EXERCISE_NOT_FOUND', 'Exercise not found');

    const [steps] = await pool.query(
      'SELECT instruction_text FROM exercise_instructions WHERE exercise_id = ? ORDER BY step_no ASC',
      [id]
    );
    const [replacements] = await pool.query(
      `SELECT e.*, b.slug AS focus_slug
       FROM exercises e
       JOIN body_focus_areas b ON b.id = e.focus_area_id
       WHERE e.focus_area_id = ? AND e.id <> ?
       ORDER BY ABS(e.difficulty - ?) ASC, e.is_jumping ASC
       LIMIT 5`,
      [row.focus_area_id, id, row.difficulty]
    );

    res.json({
      exercise: formatExercise(
        row,
        steps.map((s) => s.instruction_text)
      ),
      replacements: replacements.map((r) => formatExercise(r)),
    });
  })
);

const workoutsQuerySchema = z.object({
  focus: z.string().trim().max(64).optional(),
  category: z.string().trim().max(64).optional(),
  difficulty: z.coerce.number().int().min(1).max(3).optional(),
  q: z.string().trim().max(80).optional(),
  featured: z.enum(['true', 'false']).optional(),
});

router.get(
  '/workouts',
  validateQuery(workoutsQuerySchema),
  asyncHandler(async (req, res) => {
    const { focus, category, difficulty, q, featured } = req.query;
    const where = [];
    const params = [];
    if (focus) {
      where.push('b.slug = ?');
      params.push(focus);
    }
    if (category) {
      where.push('c.slug = ?');
      params.push(category);
    }
    if (difficulty) {
      where.push('w.difficulty = ?');
      params.push(difficulty);
    }
    if (q) {
      where.push('(w.title LIKE ? OR w.subtitle LIKE ?)');
      params.push(`%${q}%`, `%${q}%`);
    }
    if (featured !== undefined) {
      where.push('w.is_featured = ?');
      params.push(featured === 'true' ? 1 : 0);
    }
    const whereSql = where.length ? `WHERE ${where.join(' AND ')}` : '';
    const [rows] = await pool.query(
      `SELECT w.*, b.slug AS focus_slug, c.slug AS category_slug,
              (SELECT COUNT(*) FROM workout_exercises we WHERE we.workout_id = w.id) AS exercise_count
       FROM workouts w
       LEFT JOIN body_focus_areas b ON b.id = w.focus_area_id
       LEFT JOIN workout_categories c ON c.id = w.category_id
       ${whereSql}
       ORDER BY w.sort_order ASC`,
      params
    );

    res.json({
      items: rows.map((w) => ({
        id: w.id,
        slug: w.slug,
        title: w.title,
        subtitle: w.subtitle,
        focusAreaId: w.focus_area_id,
        focusSlug: w.focus_slug,
        categorySlug: w.category_slug,
        difficulty: Number(w.difficulty),
        estimatedDurationSec: Number(w.estimated_duration_sec),
        estimatedCalories: Number(w.estimated_calories),
        exerciseCount: Number(w.exercise_count),
        coverImageUrl: w.cover_image_url,
        isFeatured: Boolean(w.is_featured),
      })),
    });
  })
);

router.get(
  '/workouts/:id',
  asyncHandler(async (req, res) => {
    const id = Number(req.params.id);
    if (!Number.isInteger(id) || id <= 0) {
      throw new AppError(400, 'INVALID_ID', 'Workout id must be a positive integer');
    }
    const [[w]] = await pool.query(
      `SELECT w.*, b.slug AS focus_slug, c.slug AS category_slug
       FROM workouts w
       LEFT JOIN body_focus_areas b ON b.id = w.focus_area_id
       LEFT JOIN workout_categories c ON c.id = w.category_id
       WHERE w.id = ? LIMIT 1`,
      [id]
    );
    if (!w) throw new AppError(404, 'WORKOUT_NOT_FOUND', 'Workout not found');

    const [items] = await pool.query(
      `SELECT we.order_index, we.mode, we.target_value, we.rest_after_sec,
              e.*, b.slug AS focus_slug
       FROM workout_exercises we
       JOIN exercises e ON e.id = we.exercise_id
       JOIN body_focus_areas b ON b.id = e.focus_area_id
       WHERE we.workout_id = ?
       ORDER BY we.order_index ASC`,
      [id]
    );

    res.json({
      workout: {
        id: w.id,
        slug: w.slug,
        title: w.title,
        subtitle: w.subtitle,
        focusAreaId: w.focus_area_id,
        focusSlug: w.focus_slug,
        categorySlug: w.category_slug,
        difficulty: Number(w.difficulty),
        estimatedDurationSec: Number(w.estimated_duration_sec),
        estimatedCalories: Number(w.estimated_calories),
        coverImageUrl: w.cover_image_url,
        isFeatured: Boolean(w.is_featured),
        exercises: items.map((r) => ({
          orderIndex: Number(r.order_index),
          mode: r.mode,
          targetValue: Number(r.target_value),
          restAfterSec: Number(r.rest_after_sec),
          exercise: formatExercise(r),
        })),
      },
    });
  })
);

module.exports = router;
