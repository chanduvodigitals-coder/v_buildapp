'use strict';

const crypto = require('crypto');
const express = require('express');
const { z } = require('zod');
const { pool, withTransaction } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { getUserEntitlement } = require('../middleware/entitlements');

const router = express.Router();

const PLANS = [
  {
    code: 'PRO_MONTHLY',
    title: 'PRO Monthly',
    priceMinor: 19900,
    priceLabel: '₹199 / month',
    currency: 'INR',
    durationDays: 30,
    badge: null,
  },
  {
    code: 'PRO_YEARLY',
    title: 'PRO Yearly',
    priceMinor: 99900,
    priceLabel: '₹999 / year',
    currency: 'INR',
    durationDays: 365,
    badge: 'SAVE 58%',
  },
];

router.get('/plans', (_req, res) => {
  res.json({ plans: PLANS });
});

router.use(requireAuth);

router.get(
  '/status',
  asyncHandler(async (req, res) => {
    const entitlement = await getUserEntitlement(pool, req.user.id);
    const [orders] = await pool.query(
      `SELECT id, plan_code, amount_minor, currency, provider, status, period_start, period_end, created_at
       FROM subscription_orders
       WHERE user_id = ?
       ORDER BY created_at DESC
       LIMIT 15`,
      [req.user.id]
    );
    res.json({
      entitlement,
      plans: PLANS,
      orders: orders.map((o) => ({
        id: o.id,
        planCode: o.plan_code,
        amountMinor: Number(o.amount_minor),
        currency: o.currency,
        provider: o.provider,
        status: o.status,
        periodStart: o.period_start,
        periodEnd: o.period_end,
        createdAt: o.created_at,
      })),
    });
  })
);

const checkoutSchema = z.object({
  planCode: z.enum(['PRO_MONTHLY', 'PRO_YEARLY']),
  provider: z.enum(['SANDBOX', 'RAZORPAY', 'GOOGLE_PLAY']).default('SANDBOX'),
});

router.post(
  '/checkout',
  validateBody(checkoutSchema),
  asyncHandler(async (req, res) => {
    const plan = PLANS.find((p) => p.code === req.body.planCode);
    if (!plan) throw new AppError(400, 'INVALID_PLAN', 'Unknown plan');

    const result = await withTransaction(async (conn) => {
      const orderId = crypto.randomUUID();
      const now = new Date();
      const end = new Date(now.getTime() + plan.durationDays * 86_400_000);

      if (req.body.provider === 'SANDBOX') {
        await conn.query(
          `INSERT INTO subscription_orders
             (id, user_id, plan_code, amount_minor, currency, provider, provider_ref, status, period_start, period_end)
           VALUES (?, ?, ?, ?, ?, 'SANDBOX', ?, 'PAID', ?, ?)`,
          [orderId, req.user.id, plan.code, plan.priceMinor, plan.currency, `sbx_${orderId.slice(0, 8)}`, now, end]
        );
        await conn.query(
          `UPDATE users SET plan_tier = 'PRO', pro_expires_at = ? WHERE id = ?`,
          [end, req.user.id]
        );
      } else {
        await conn.query(
          `INSERT INTO subscription_orders
             (id, user_id, plan_code, amount_minor, currency, provider, status)
           VALUES (?, ?, ?, ?, ?, ?, 'PENDING')`,
          [orderId, req.user.id, plan.code, plan.priceMinor, plan.currency, req.body.provider]
        );
      }
      const entitlement = await getUserEntitlement(conn, req.user.id);
      return { orderId, status: req.body.provider === 'SANDBOX' ? 'PAID' : 'PENDING', entitlement };
    });

    res.status(201).json(result);
  })
);

router.post(
  '/cancel',
  asyncHandler(async (req, res) => {
    await pool.query(
      `UPDATE users SET plan_tier = 'FREE', pro_expires_at = NULL WHERE id = ?`,
      [req.user.id]
    );
    const entitlement = await getUserEntitlement(pool, req.user.id);
    res.json({ ok: true, entitlement });
  })
);

// Dev/QA simulator so you can instantly verify Day 1 Trial, Last 20 Min warning, Expired lock, PRO 30d, PRO Expired
const simSchema = z.object({
  mode: z.enum(['TRIAL_DAY_1', 'LAST_20_MIN', 'EXPIRED_FREE', 'PRO_MONTHLY_30D', 'PRO_LAST_20_MIN', 'PRO_EXPIRED']),
});

router.post(
  '/sandbox/state',
  validateBody(simSchema),
  asyncHandler(async (req, res) => {
    const now = Date.now();
    const m = req.body.mode;
    if (m === 'TRIAL_DAY_1') {
      await pool.query('UPDATE users SET plan_tier = ?, trial_started_at = ?, pro_expires_at = NULL WHERE id = ?', [
        'FREE',
        new Date(now),
        req.user.id,
      ]);
      await pool.query('DELETE FROM ai_usage_daily WHERE user_id = ?', [req.user.id]);
    } else if (m === 'LAST_20_MIN') {
      // Trial ends in 15 minutes
      await pool.query('UPDATE users SET plan_tier = ?, trial_started_at = ?, pro_expires_at = NULL WHERE id = ?', [
        'FREE',
        new Date(now - (24 * 60 - 15) * 60_000),
        req.user.id,
      ]);
    } else if (m === 'EXPIRED_FREE') {
      await pool.query('UPDATE users SET plan_tier = ?, trial_started_at = ?, pro_expires_at = NULL WHERE id = ?', [
        'FREE',
        new Date(now - 26 * 3600_000),
        req.user.id,
      ]);
    } else if (m === 'PRO_MONTHLY_30D') {
      await pool.query('UPDATE users SET plan_tier = ?, pro_expires_at = ? WHERE id = ?', [
        'PRO',
        new Date(now + 30 * 86_400_000),
        req.user.id,
      ]);
    } else if (m === 'PRO_LAST_20_MIN') {
      await pool.query('UPDATE users SET plan_tier = ?, pro_expires_at = ? WHERE id = ?', [
        'PRO',
        new Date(now + 15 * 60_000),
        req.user.id,
      ]);
    } else if (m === 'PRO_EXPIRED') {
      await pool.query('UPDATE users SET plan_tier = ?, trial_started_at = ?, pro_expires_at = ? WHERE id = ?', [
        'PRO',
        new Date(now - 35 * 86_400_000),
        new Date(now - 60_000),
        req.user.id,
      ]);
    }
    const entitlement = await getUserEntitlement(pool, req.user.id);
    res.json({ ok: true, mode: m, entitlement });
  })
);

module.exports = router;
