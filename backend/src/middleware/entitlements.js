'use strict';

const { pool } = require('../config/db');
const { AppError } = require('../utils/errors');

const TRIAL_MS = 24 * 60 * 60 * 1000;
const FREE_CUSTOM_WORKOUT_LIMIT = 2;
const FREE_AI_CHECKIN_LIMIT = 1;
const FREE_ALERT_LIMIT = 1;

function computeFromRow(row, aiUsedToday = 0) {
  const nowMs = Date.now();
  const trialStartMs = row.trial_started_at ? new Date(row.trial_started_at).getTime() : nowMs;
  const trialEndMs = trialStartMs + TRIAL_MS;
  const proExpMs = row.pro_expires_at ? new Date(row.pro_expires_at).getTime() : null;

  const isPro = row.plan_tier === 'PRO' && (proExpMs === null || proExpMs > nowMs);
  const trialActive = !isPro && nowMs < trialEndMs;

  let accessState = 'EXPIRED';
  if (isPro) accessState = 'PRO';
  else if (trialActive) accessState = 'TRIAL';

  const activeEndMs = isPro ? proExpMs : trialEndMs;
  const msRemaining = activeEndMs !== null ? Math.max(0, activeEndMs - nowMs) : null;
  const minutesRemaining = msRemaining !== null ? Math.ceil(msRemaining / 60_000) : null;
  const warnAtMs = activeEndMs !== null ? Math.max(0, activeEndMs - 20 * 60_000) : null;

  const aiRemaining = isPro
    ? null // unlimited
    : trialActive
      ? Math.max(0, FREE_AI_CHECKIN_LIMIT - Number(aiUsedToday || 0))
      : 0;

  return {
    planTier: isPro ? 'PRO' : 'FREE',
    isPro,
    accessState, // 'PRO' | 'TRIAL' | 'EXPIRED'
    trialStartedAt: new Date(trialStartMs).toISOString(),
    trialEndsAt: new Date(trialEndMs).toISOString(),
    proExpiresAt: proExpMs !== null ? new Date(proExpMs).toISOString() : null,
    warnAt: warnAtMs !== null ? new Date(warnAtMs).toISOString() : null,
    minutesRemaining,
    isLast20Min: minutesRemaining !== null && minutesRemaining > 0 && minutesRemaining <= 20,
    aiCheckinsRemaining: aiRemaining,
    alertsLimitPerDay: isPro ? null : trialActive ? FREE_ALERT_LIMIT : 0,
    customWorkoutsLimit: isPro ? null : trialActive ? FREE_CUSTOM_WORKOUT_LIMIT : 0,
  };
}

async function getUserEntitlement(conn, userId, localDate = null) {
  const dateStr = localDate || new Date(Date.now() + 330 * 60_000).toISOString().slice(0, 10);
  const [[row]] = await conn.query(
    'SELECT id, plan_tier, trial_started_at, pro_expires_at FROM users WHERE id = ? LIMIT 1',
    [userId]
  );
  if (!row) {
    return computeFromRow({ plan_tier: 'FREE', trial_started_at: new Date(), pro_expires_at: null }, 0);
  }
  const [[usage]] = await conn.query(
    'SELECT checkins_count FROM ai_usage_daily WHERE user_id = ? AND local_date = ? LIMIT 1',
    [userId, dateStr]
  );
  return computeFromRow(row, usage ? usage.checkins_count : 0);
}

async function requireActiveAccess(req, _res, next) {
  try {
    const ent = await getUserEntitlement(pool, req.user.id);
    req.entitlement = ent;
    if (ent.accessState === 'EXPIRED') {
      const code = req.user && req.body?.wasPro ? 'PRO_EXPIRED' : 'TRIAL_EXPIRED';
      throw new AppError(
        403,
        code,
        'Your access has expired. Upgrade to PRO to unlock all features.',
        { upgradeRequired: true, entitlement: ent }
      );
    }
    next();
  } catch (err) {
    next(err);
  }
}

async function recordAiCheckinUsage(conn, userId, localDate) {
  await conn.query(
    `INSERT INTO ai_usage_daily (user_id, local_date, checkins_count)
     VALUES (?, ?, 1)
     ON DUPLICATE KEY UPDATE checkins_count = checkins_count + 1`,
    [userId, localDate]
  );
}

module.exports = {
  FREE_CUSTOM_WORKOUT_LIMIT,
  FREE_AI_CHECKIN_LIMIT,
  FREE_ALERT_LIMIT,
  computeFromRow,
  getUserEntitlement,
  requireActiveAccess,
  recordAiCheckinUsage,
};
