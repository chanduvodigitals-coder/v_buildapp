'use strict';

const express = require('express');
const { z } = require('zod');
const { pool, withTransaction } = require('../config/db');
const { asyncHandler } = require('../utils/errors');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { recordSession, recordWeightLog } = require('../services/sessionService');

const router = express.Router();
router.use(requireAuth);

const mutationSchema = z.object({
  clientMutationId: z.string().uuid(),
  entityType: z.enum(['SESSION', 'WEIGHT_LOG', 'REMINDER_UPSERT', 'SETTINGS_PATCH']),
  payload: z.record(z.any()),
});

const pushSchema = z.object({
  mutations: z.array(mutationSchema).min(1).max(100),
});

router.post(
  '/push',
  validateBody(pushSchema),
  asyncHandler(async (req, res) => {
    const results = [];
    for (const mut of req.body.mutations) {
      try {
        const outcome = await withTransaction(async (conn) => {
          if (mut.entityType === 'SESSION') {
            const r = await recordSession(conn, req.user.id, {
              ...mut.payload,
              clientMutationId: mut.clientMutationId,
            });
            return {
              clientMutationId: mut.clientMutationId,
              status: r.deduplicated ? 'DUPLICATE' : 'APPLIED',
              entityId: r.session.id,
            };
          }
          if (mut.entityType === 'WEIGHT_LOG') {
            const r = await recordWeightLog(conn, req.user.id, {
              ...mut.payload,
              clientMutationId: mut.clientMutationId,
            });
            return {
              clientMutationId: mut.clientMutationId,
              status: r.deduplicated ? 'DUPLICATE' : 'APPLIED',
              entityId: r.log.id,
            };
          }
          if (mut.entityType === 'REMINDER_UPSERT') {
            const [[dup]] = await conn.query(
              'SELECT client_mutation_id FROM sync_mutations WHERE client_mutation_id = ?',
              [mut.clientMutationId]
            );
            if (dup) {
              return { clientMutationId: mut.clientMutationId, status: 'DUPLICATE' };
            }
            const p = mut.payload;
            await conn.query(
              `INSERT INTO reminders (id, user_id, label, time_hhmm, days_mask, enabled, deleted_at)
               VALUES (?, ?, ?, ?, ?, ?, ?)
               ON DUPLICATE KEY UPDATE
                 label = VALUES(label),
                 time_hhmm = VALUES(time_hhmm),
                 days_mask = VALUES(days_mask),
                 enabled = VALUES(enabled),
                 deleted_at = VALUES(deleted_at)`,
              [
                p.id,
                req.user.id,
                p.label || 'Workout Reminder',
                p.timeHhmm,
                Number(p.daysMask ?? 127),
                p.enabled === false ? 0 : 1,
                p.deletedAt ? new Date(p.deletedAt) : null,
              ]
            );
            await conn.query(
              `INSERT INTO sync_mutations (client_mutation_id, user_id, entity_type, entity_id)
               VALUES (?, ?, 'REMINDER_UPSERT', ?)`,
              [mut.clientMutationId, req.user.id, p.id]
            );
            return { clientMutationId: mut.clientMutationId, status: 'APPLIED', entityId: p.id };
          }
          if (mut.entityType === 'SETTINGS_PATCH') {
            const p = mut.payload;
            const fields = [];
            const params = [];
            const map = {
              unitSystem: 'unit_system',
              themeMode: 'theme_mode',
              weeklyGoalDays: 'weekly_goal_days',
              defaultRestSec: 'default_rest_sec',
              defaultCountdownSec: 'default_countdown_sec',
              coachVoiceEnabled: 'coach_voice_enabled',
              soundEffectsEnabled: 'sound_effects_enabled',
              halfwayCueEnabled: 'halfway_cue_enabled',
            };
            for (const [k, col] of Object.entries(map)) {
              if (p[k] !== undefined) {
                fields.push(`${col} = ?`);
                params.push(typeof p[k] === 'boolean' ? (p[k] ? 1 : 0) : p[k]);
              }
            }
            if (fields.length > 0) {
              await conn.query(`UPDATE user_settings SET ${fields.join(', ')} WHERE user_id = ?`, [
                ...params,
                req.user.id,
              ]);
            }
            await conn.query(
              `INSERT IGNORE INTO sync_mutations (client_mutation_id, user_id, entity_type, entity_id)
               VALUES (?, ?, 'SETTINGS_PATCH', ?)`,
              [mut.clientMutationId, req.user.id, req.user.id]
            );
            return { clientMutationId: mut.clientMutationId, status: 'APPLIED', entityId: req.user.id };
          }
          return { clientMutationId: mut.clientMutationId, status: 'REJECTED', error: 'Unsupported entityType' };
        });
        results.push(outcome);
      } catch (err) {
        results.push({
          clientMutationId: mut.clientMutationId,
          status: 'REJECTED',
          error: err.message,
        });
      }
    }

    res.json({
      serverCursor: new Date().toISOString(),
      results,
    });
  })
);

router.get(
  '/pull',
  asyncHandler(async (req, res) => {
    const cursorRaw = req.query.cursor ? String(req.query.cursor) : null;
    const cursorDate = cursorRaw && !Number.isNaN(Date.parse(cursorRaw)) ? new Date(cursorRaw) : new Date(0);

    const [sessions] = await pool.query(
      'SELECT * FROM workout_sessions WHERE user_id = ? AND updated_at > ? ORDER BY updated_at ASC LIMIT 200',
      [req.user.id, cursorDate]
    );
    const [weights] = await pool.query(
      'SELECT * FROM weight_logs WHERE user_id = ? AND updated_at > ? ORDER BY updated_at ASC LIMIT 200',
      [req.user.id, cursorDate]
    );
    const [customWorkouts] = await pool.query(
      'SELECT * FROM custom_workouts WHERE user_id = ? AND updated_at > ? ORDER BY updated_at ASC LIMIT 100',
      [req.user.id, cursorDate]
    );
    const [reminders] = await pool.query(
      'SELECT * FROM reminders WHERE user_id = ? AND updated_at > ? ORDER BY updated_at ASC LIMIT 100',
      [req.user.id, cursorDate]
    );
    const [enrollments] = await pool.query(
      'SELECT * FROM user_plan_enrollments WHERE user_id = ? AND updated_at > ? ORDER BY updated_at ASC LIMIT 50',
      [req.user.id, cursorDate]
    );

    res.json({
      serverCursor: new Date().toISOString(),
      changes: {
        sessions,
        weights,
        customWorkouts,
        reminders,
        enrollments,
      },
    });
  })
);

module.exports = router;
