'use strict';

const crypto = require('crypto');
const express = require('express');
const { z } = require('zod');
const { pool } = require('../config/db');
const { env } = require('../config/env');
const { logger } = require('../config/logger');
const { asyncHandler } = require('../utils/errors');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { requireActiveAccess } = require('../middleware/entitlements');

const router = express.Router();
router.use(requireAuth);

const pauseCheckinSchema = z.object({
  exerciseName: z.string().trim().min(1).max(120),
  repsCompleted: z.number().int().min(0).max(500),
  durationSec: z.number().int().min(0).max(7200),
  pauseCount: z.number().int().min(1).max(50),
  userReply: z.string().trim().max(400).optional().default(''),
});

const saveSessionSchema = z.object({
  localDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
  exerciseName: z.string().trim().min(1).max(120),
  repsCompleted: z.number().int().min(0).max(500),
  formScorePct: z.number().int().min(0).max(100).default(85),
  pauseCount: z.number().int().min(0).max(100).default(0),
  lastFeelingText: z.string().trim().max(255).nullable().optional(),
  aiDecision: z.enum(['RESUME', 'SWITCH_TO_RELIEF', 'STOP_FOR_TODAY', 'COMPLETED']).default('COMPLETED'),
  durationSec: z.number().int().min(1).max(7200),
  caloriesKcal: z.number().min(0).max(2000).default(0),
  startedAt: z.string(),
  completedAt: z.string(),
});

router.post(
  '/checkin',
  requireActiveAccess,
  validateBody(pauseCheckinSchema),
  asyncHandler(async (req, res) => {
    const b = req.body;
    const [[user]] = await pool.query('SELECT display_name FROM users WHERE id = ?', [req.user.id]);
    const [[prof]] = await pool.query('SELECT health_notes FROM user_profiles WHERE user_id = ?', [req.user.id]);
    const userName = user?.display_name || 'Athlete';

    const hasReply = Boolean(b.userReply && b.userReply.trim().length > 0);
    const replyLower = b.userReply.toLowerCase();
    const isPain = /pain|hurt|dizzy|sharp|heavy|cramp|ache|sore|injur/.test(replyLower);
    const isTired = /tired|breath|exhaust|hard|fatigue/.test(replyLower);

    let fallback = {
      question: `Hey ${userName}, I noticed you paused during ${b.exerciseName} (${b.repsCompleted} reps). Everything okay?`,
      quickReplies: ['Leg / muscle pain', 'Out of breath', 'Quick water break', 'Feeling dizzy'],
      decision: isPain ? 'SWITCH_TO_RELIEF' : isTired ? 'STOP_FOR_TODAY' : 'RESUME',
      message: isPain
        ? `Let's stay safe, ${userName} — switch to gentle stretching relief instead of pushing through pain.`
        : isTired
          ? `Nice effort (${b.repsCompleted} reps)! Take a cool-down break and continue tomorrow.`
          : hasReply
            ? `Great! Take 20 seconds to breathe, reset your posture, and press Resume whenever ready.`
            : `Take your time — tell me what happened so I can decide whether to continue, switch to relief, or stop.`,
      modelUsed: 'rule-engine',
    };

    if (env.groq.apiKey) {
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 14000);
      try {
        const resp = await fetch('https://api.groq.com/openai/v1/chat/completions', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${env.groq.apiKey}`,
          },
          body: JSON.stringify({
            model: env.groq.model,
            temperature: 0.4,
            max_tokens: 450,
            response_format: { type: 'json_object' },
            messages: [
              {
                role: 'system',
                content:
                  'You are V/BUILD real-time AI camera workout coach. The user paused mid-exercise. ' +
                  'Return STRICT JSON only: {"question":"1 short caring question","quickReplies":["4 short 2-3 word buttons"],' +
                  '"decision":"RESUME|SWITCH_TO_RELIEF|STOP_FOR_TODAY","message":"1-2 warm actionable sentences"}. ' +
                  'Always pick SWITCH_TO_RELIEF for pain/heaviness/cramps and STOP_FOR_TODAY for dizziness/chest tightness/exhaustion.',
              },
              {
                role: 'user',
                content: JSON.stringify({
                  userName,
                  healthNotes: prof?.health_notes || '',
                  exerciseName: b.exerciseName,
                  repsCompleted: b.repsCompleted,
                  durationSec: b.durationSec,
                  pauseCount: b.pauseCount,
                  userReply: b.userReply || '(no reply yet — user just stopped moving)',
                }),
              },
            ],
          }),
          signal: controller.signal,
        });
        if (resp.ok) {
          const json = await resp.json();
          const parsed = JSON.parse(json?.choices?.[0]?.message?.content || '{}');
          const dec = ['RESUME', 'SWITCH_TO_RELIEF', 'STOP_FOR_TODAY'].includes(parsed.decision)
            ? parsed.decision
            : fallback.decision;
          fallback = {
            question: String(parsed.question || fallback.question).slice(0, 200),
            quickReplies: Array.isArray(parsed.quickReplies) && parsed.quickReplies.length >= 2
              ? parsed.quickReplies.slice(0, 4).map(String)
              : fallback.quickReplies,
            decision: dec,
            message: String(parsed.message || fallback.message).slice(0, 320),
            modelUsed: json.model || env.groq.model,
          };
        }
      } catch (err) {
        logger.warn({ err: err.message }, 'Groq camera check-in failed, using fallback');
      } finally {
        clearTimeout(timer);
      }
    }

    res.json(fallback);
  })
);

router.get(
  '/sessions',
  asyncHandler(async (req, res) => {
    const [rows] = await pool.query(
      `SELECT id, local_date, exercise_name, reps_completed, form_score_pct, pause_count,
              ai_decision, duration_sec, calories_kcal, completed_at
       FROM camera_exercise_sessions
       WHERE user_id = ?
       ORDER BY completed_at DESC
       LIMIT 20`,
      [req.user.id]
    );
    res.json({
      items: rows.map((r) => ({
        id: r.id,
        localDate: String(r.local_date).slice(0, 10),
        exerciseName: r.exercise_name,
        repsCompleted: Number(r.reps_completed),
        formScorePct: Number(r.form_score_pct),
        pauseCount: Number(r.pause_count),
        aiDecision: r.ai_decision,
        durationSec: Number(r.duration_sec),
        caloriesKcal: Number(r.calories_kcal),
        completedAt: r.completed_at,
      })),
    });
  })
);

router.post(
  '/sessions',
  requireActiveAccess,
  validateBody(saveSessionSchema),
  asyncHandler(async (req, res) => {
    const b = req.body;
    const id = crypto.randomUUID();
    await pool.query(
      `INSERT INTO camera_exercise_sessions (
         id, user_id, local_date, exercise_name, reps_completed, form_score_pct,
         pause_count, last_feeling_text, ai_decision, duration_sec, calories_kcal,
         started_at, completed_at
       ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [
        id,
        req.user.id,
        b.localDate,
        b.exerciseName,
        b.repsCompleted,
        b.formScorePct,
        b.pauseCount,
        b.lastFeelingText || null,
        b.aiDecision,
        b.durationSec,
        b.caloriesKcal,
        new Date(b.startedAt),
        new Date(b.completedAt),
      ]
    );
    // Also record in workout_sessions so Report tab updates morning/afternoon/evening kcal!
    await pool.query(
      `INSERT INTO workout_sessions (
         id, user_id, source_type, workout_title_snapshot, started_at, completed_at,
         local_date, duration_sec, calories_kcal, status, client_mutation_id
       ) VALUES (?, ?, 'PRESET', ?, ?, ?, ?, ?, ?, 'COMPLETED', ?)`,
      [
        crypto.randomUUID(),
        req.user.id,
        `AI Cam: ${b.exerciseName} (${b.repsCompleted} reps)`,
        new Date(b.startedAt),
        new Date(b.completedAt),
        b.localDate,
        b.durationSec,
        b.caloriesKcal,
        crypto.randomUUID(),
      ]
    );
    await pool.query(
      `INSERT INTO daily_activity_summary (user_id, local_date, workouts_count, total_duration_sec, total_calories_kcal)
       VALUES (?, ?, 1, ?, ?)
       ON DUPLICATE KEY UPDATE
         workouts_count = workouts_count + 1,
         total_duration_sec = total_duration_sec + VALUES(total_duration_sec),
         total_calories_kcal = total_calories_kcal + VALUES(total_calories_kcal)`,
      [req.user.id, b.localDate, b.durationSec, b.caloriesKcal]
    );
    res.status(201).json({ id, ok: true });
  })
);

module.exports = router;
