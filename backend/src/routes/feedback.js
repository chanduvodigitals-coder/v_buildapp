'use strict';

const crypto = require('crypto');
const express = require('express');
const { z } = require('zod');
const { pool } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');

const router = express.Router();
router.use(requireAuth);

const exerciseReactionSchema = z.object({
  exerciseId: z.number().int().positive(),
  reaction: z.enum(['LIKE', 'DISLIKE']).nullable(),
});

const noteSchema = z.object({
  workoutId: z.number().int().positive().nullable().optional(),
  sessionId: z.string().uuid().nullable().optional(),
  rating: z.enum(['TOO_EASY', 'JUST_RIGHT', 'TOO_HARD']).nullable().optional(),
  quitReason: z.string().trim().max(64).nullable().optional(),
  message: z.string().trim().min(1).max(1000),
});

router.get(
  '/exercises',
  asyncHandler(async (req, res) => {
    const [rows] = await pool.query(
      'SELECT exercise_id, reaction, updated_at FROM exercise_feedback WHERE user_id = ?',
      [req.user.id]
    );
    const items = rows.map((r) => ({
      exerciseId: Number(r.exercise_id),
      reaction: r.reaction,
      updatedAt: r.updated_at,
    }));
    res.json({ items });
  })
);

router.post(
  '/exercise',
  validateBody(exerciseReactionSchema),
  asyncHandler(async (req, res) => {
    const { exerciseId, reaction } = req.body;
    const [[ex]] = await pool.query('SELECT id FROM exercises WHERE id = ? LIMIT 1', [exerciseId]);
    if (!ex) throw new AppError(404, 'EXERCISE_NOT_FOUND', 'Exercise not found');

    if (reaction === null) {
      await pool.query('DELETE FROM exercise_feedback WHERE user_id = ? AND exercise_id = ?', [
        req.user.id,
        exerciseId,
      ]);
      return res.json({ exerciseId, reaction: null });
    }

    await pool.query(
      `INSERT INTO exercise_feedback (user_id, exercise_id, reaction)
       VALUES (?, ?, ?)
       ON DUPLICATE KEY UPDATE reaction = VALUES(reaction)`,
      [req.user.id, exerciseId, reaction]
    );
    res.json({ exerciseId, reaction });
  })
);

router.post(
  '/note',
  validateBody(noteSchema),
  asyncHandler(async (req, res) => {
    const { workoutId, sessionId, rating, quitReason, message } = req.body;
    const id = crypto.randomUUID();
    await pool.query(
      `INSERT INTO user_feedback_notes (id, user_id, workout_id, session_id, rating, quit_reason, message)
       VALUES (?, ?, ?, ?, ?, ?, ?)`,
      [id, req.user.id, workoutId || null, sessionId || null, rating || null, quitReason || null, message]
    );
    res.status(201).json({ id, ok: true });
  })
);

module.exports = router;
