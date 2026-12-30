'use strict';

const crypto = require('crypto');
const express = require('express');
const { z } = require('zod');
const { pool } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { getUserEntitlement } = require('../middleware/entitlements');

const router = express.Router();
router.use(requireAuth);

const reminderSchema = z.object({
  id: z.string().uuid().optional(),
  label: z.string().trim().min(1).max(80).default('Workout Reminder'),
  timeHhmm: z.string().regex(/^([01]\d|2[0-3]):[0-5]\d$/),
  daysMask: z.number().int().min(1).max(127).default(127),
  enabled: z.boolean().default(true),
});

function formatReminder(r) {
  return {
    id: r.id,
    label: r.label,
    timeHhmm: r.time_hhmm,
    daysMask: Number(r.days_mask),
    enabled: Boolean(r.enabled),
    updatedAt: r.updated_at,
  };
}

router.get(
  '/',
  asyncHandler(async (req, res) => {
    const [rows] = await pool.query(
      'SELECT * FROM reminders WHERE user_id = ? AND deleted_at IS NULL ORDER BY time_hhmm ASC',
      [req.user.id]
    );
    res.json({ items: rows.map(formatReminder) });
  })
);

router.post(
  '/',
  validateBody(reminderSchema),
  asyncHandler(async (req, res) => {
    const id = req.body.id || crypto.randomUUID();
    await pool.query(
      `INSERT INTO reminders (id, user_id, label, time_hhmm, days_mask, enabled)
       VALUES (?, ?, ?, ?, ?, ?)`,
      [id, req.user.id, req.body.label, req.body.timeHhmm, req.body.daysMask, req.body.enabled ? 1 : 0]
    );
    const [[row]] = await pool.query('SELECT * FROM reminders WHERE id = ?', [id]);
    res.status(201).json({ reminder: formatReminder(row) });
  })
);

// Smart Morning / Afternoon / Evening Workout Alert Schedule (MUST be defined before /:id!)
const smartScheduleSchema = z.object({
  slots: z.array(
    z.object({
      timeSlot: z.enum(['MORNING', 'AFTERNOON', 'EVENING']),
      timeHhmm: z.string().regex(/^([01]\d|2[0-3]):[0-5]\d$/),
      enabled: z.boolean(),
    })
  ).max(3),
});

router.get(
  '/smart-schedule',
  asyncHandler(async (req, res) => {
    const [rows] = await pool.query(
      'SELECT time_slot, time_hhmm, enabled FROM user_workout_reminders WHERE user_id = ?',
      [req.user.id]
    );
    const map = new Map(rows.map((r) => [r.time_slot, r]));
    const defaults = [
      { timeSlot: 'MORNING', timeHhmm: '07:00', enabled: true },
      { timeSlot: 'AFTERNOON', timeHhmm: '13:00', enabled: false },
      { timeSlot: 'EVENING', timeHhmm: '18:30', enabled: true },
    ];
    const entitlement = await getUserEntitlement(pool, req.user.id);
    res.json({
      slots: defaults.map((d) => {
        const hit = map.get(d.timeSlot);
        return hit
          ? { timeSlot: hit.time_slot, timeHhmm: hit.time_hhmm, enabled: Boolean(hit.enabled) }
          : d;
      }),
      alertsLimitPerDay: entitlement.alertsLimitPerDay,
      isPro: entitlement.isPro,
    });
  })
);

router.put(
  '/smart-schedule',
  validateBody(smartScheduleSchema),
  asyncHandler(async (req, res) => {
    const ent = await getUserEntitlement(pool, req.user.id);
    if (ent.accessState === 'EXPIRED') {
      throw new AppError(403, 'TRIAL_EXPIRED', 'Trial expired — upgrade to PRO to manage alerts.', { upgradeRequired: true });
    }
    for (const s of req.body.slots) {
      await pool.query(
        `INSERT INTO user_workout_reminders (id, user_id, time_slot, time_hhmm, enabled)
         VALUES (?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE time_hhmm = VALUES(time_hhmm), enabled = VALUES(enabled)`,
        [crypto.randomUUID(), req.user.id, s.timeSlot, s.timeHhmm, s.enabled ? 1 : 0]
      );
    }
    res.json({ ok: true, alertsLimitPerDay: ent.alertsLimitPerDay, slots: req.body.slots });
  })
);

router.put(
  '/:id',
  validateBody(reminderSchema.partial()),
  asyncHandler(async (req, res) => {
    const b = req.body;
    const updates = [];
    const params = [];
    if (b.label !== undefined) {
      updates.push('label = ?');
      params.push(b.label);
    }
    if (b.timeHhmm !== undefined) {
      updates.push('time_hhmm = ?');
      params.push(b.timeHhmm);
    }
    if (b.daysMask !== undefined) {
      updates.push('days_mask = ?');
      params.push(b.daysMask);
    }
    if (b.enabled !== undefined) {
      updates.push('enabled = ?');
      params.push(b.enabled ? 1 : 0);
    }
    if (updates.length > 0) {
      const [resUpdate] = await pool.query(
        `UPDATE reminders SET ${updates.join(', ')} WHERE id = ? AND user_id = ? AND deleted_at IS NULL`,
        [...params, req.params.id, req.user.id]
      );
      if (resUpdate.affectedRows === 0) {
        throw new AppError(404, 'REMINDER_NOT_FOUND', 'Reminder not found');
      }
    }
    const [[row]] = await pool.query(
      'SELECT * FROM reminders WHERE id = ? AND user_id = ? AND deleted_at IS NULL',
      [req.params.id, req.user.id]
    );
    if (!row) throw new AppError(404, 'REMINDER_NOT_FOUND', 'Reminder not found');
    res.json({ reminder: formatReminder(row) });
  })
);

router.delete(
  '/:id',
  asyncHandler(async (req, res) => {
    const [result] = await pool.query(
      'UPDATE reminders SET deleted_at = CURRENT_TIMESTAMP(3) WHERE id = ? AND user_id = ? AND deleted_at IS NULL',
      [req.params.id, req.user.id]
    );
    if (result.affectedRows === 0) {
      throw new AppError(404, 'REMINDER_NOT_FOUND', 'Reminder not found');
    }
    res.json({ ok: true });
  })
);

module.exports = router;
