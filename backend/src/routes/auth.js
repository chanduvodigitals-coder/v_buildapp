'use strict';

const crypto = require('crypto');
const express = require('express');
const bcrypt = require('bcryptjs');
const { z } = require('zod');
const { pool, withTransaction } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { issueTokenPair, hashToken } = require('../utils/tokens');
const { requireAuth, optionalAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { authLimiter } = require('../middleware/rateLimit');
const { getUserEntitlement } = require('../middleware/entitlements');

const router = express.Router();
router.use(authLimiter);

const guestSchema = z.object({
  displayName: z.string().trim().min(1).max(100).optional(),
  deviceId: z.string().trim().max(128).optional(),
});

const registerSchema = z.object({
  email: z.string().trim().email().max(191).transform((v) => v.toLowerCase()),
  password: z.string().min(8).max(128),
  displayName: z.string().trim().min(1).max(100).optional(),
  deviceId: z.string().trim().max(128).optional(),
});

const loginSchema = z.object({
  email: z.string().trim().email().max(191).transform((v) => v.toLowerCase()),
  password: z.string().min(1).max(128),
  deviceId: z.string().trim().max(128).optional(),
});

const refreshSchema = z.object({
  refreshToken: z.string().min(20).max(256),
  deviceId: z.string().trim().max(128).optional(),
});

async function hasCompletedOnboarding(conn, userId) {
  const [[row]] = await conn.query(
    `SELECT 1 AS ok FROM user_ai_plans WHERE user_id = ?
     UNION ALL
     SELECT 1 AS ok FROM user_onboarding_answers WHERE user_id = ?
     LIMIT 1`,
    [userId, userId]
  );
  return Boolean(row);
}

function sanitizeUser(row, onboardingCompleted = false) {
  return {
    id: row.id,
    email: row.email,
    authProvider: row.auth_provider,
    displayName: row.display_name,
    role: row.role,
    onboardingCompleted: Boolean(onboardingCompleted),
    createdAt: row.created_at,
  };
}

router.post(
  '/guest',
  validateBody(guestSchema),
  asyncHandler(async (req, res) => {
    const result = await withTransaction(async (conn) => {
      const userId = crypto.randomUUID();
      const displayName = req.body.displayName || 'Athlete';
      await conn.query(
        `INSERT INTO users (id, auth_provider, display_name, role) VALUES (?, 'GUEST', ?, 'USER')`,
        [userId, displayName]
      );
      await conn.query('INSERT INTO user_profiles (user_id) VALUES (?)', [userId]);
      await conn.query('INSERT INTO user_settings (user_id) VALUES (?)', [userId]);
      const [[user]] = await conn.query('SELECT * FROM users WHERE id = ?', [userId]);
      const tokens = await issueTokenPair(conn, user, req.body.deviceId || null);
      return { user: sanitizeUser(user), tokens };
    });
    res.status(201).json(result);
  })
);

router.post(
  '/register',
  optionalAuth,
  validateBody(registerSchema),
  asyncHandler(async (req, res) => {
    const { email, password, displayName, deviceId } = req.body;
    const passwordHash = await bcrypt.hash(password, 12);

    const result = await withTransaction(async (conn) => {
      const [[emailTaken]] = await conn.query(
        'SELECT id FROM users WHERE email = ? AND deleted_at IS NULL LIMIT 1',
        [email]
      );
      if (emailTaken) {
        throw new AppError(409, 'EMAIL_EXISTS', 'An account with this email already exists');
      }

      let userId;
      // Upgrade authenticated guest user in place so local progress stays attached
      if (req.user && req.user.provider === 'GUEST') {
        const [[guest]] = await conn.query(
          `SELECT * FROM users WHERE id = ? AND auth_provider = 'GUEST' AND deleted_at IS NULL`,
          [req.user.id]
        );
        if (guest) {
          userId = guest.id;
          await conn.query(
            `UPDATE users
             SET email = ?, password_hash = ?, auth_provider = 'EMAIL',
                 display_name = COALESCE(?, display_name)
             WHERE id = ?`,
            [email, passwordHash, displayName || null, userId]
          );
        }
      }

      if (!userId) {
        userId = crypto.randomUUID();
        await conn.query(
          `INSERT INTO users (id, email, password_hash, auth_provider, display_name, role)
           VALUES (?, ?, ?, 'EMAIL', ?, 'USER')`,
          [userId, email, passwordHash, displayName || 'Athlete']
        );
        await conn.query('INSERT INTO user_profiles (user_id) VALUES (?)', [userId]);
        await conn.query('INSERT INTO user_settings (user_id) VALUES (?)', [userId]);
      }

      const [[user]] = await conn.query('SELECT * FROM users WHERE id = ?', [userId]);
      const tokens = await issueTokenPair(conn, user, deviceId || null);
      const onboardingCompleted = await hasCompletedOnboarding(conn, userId);
      const entitlement = await getUserEntitlement(conn, userId);
      return { user: sanitizeUser(user, onboardingCompleted), tokens, entitlement, upgradedFromGuest: Boolean(req.user?.provider === 'GUEST') };
    });

    res.status(201).json(result);
  })
);

router.post(
  '/login',
  validateBody(loginSchema),
  asyncHandler(async (req, res) => {
    const { email, password, deviceId } = req.body;
    const [[user]] = await pool.query(
      'SELECT * FROM users WHERE email = ? AND deleted_at IS NULL LIMIT 1',
      [email]
    );
    if (!user || !user.password_hash) {
      throw new AppError(401, 'INVALID_CREDENTIALS', 'Invalid email or password');
    }
    const ok = await bcrypt.compare(password, user.password_hash);
    if (!ok) {
      throw new AppError(401, 'INVALID_CREDENTIALS', 'Invalid email or password');
    }

    const tokens = await withTransaction((conn) => issueTokenPair(conn, user, deviceId || null));
    const onboardingCompleted = await hasCompletedOnboarding(pool, user.id);
    const entitlement = await getUserEntitlement(pool, user.id);
    res.json({ user: sanitizeUser(user, onboardingCompleted), tokens, entitlement });
  })
);

router.post(
  '/refresh',
  validateBody(refreshSchema),
  asyncHandler(async (req, res) => {
    const tokenHash = hashToken(req.body.refreshToken);
    const result = await withTransaction(async (conn) => {
      const [[row]] = await conn.query(
        `SELECT rt.*, u.role, u.auth_provider, u.email, u.display_name, u.created_at, u.deleted_at
         FROM refresh_tokens rt
         JOIN users u ON u.id = rt.user_id
         WHERE rt.token_hash = ? LIMIT 1`,
        [tokenHash]
      );
      if (!row || row.revoked_at || new Date(row.expires_at).getTime() < Date.now() || row.deleted_at) {
        throw new AppError(401, 'INVALID_REFRESH_TOKEN', 'Refresh token is invalid or expired');
      }
      await conn.query('UPDATE refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(3) WHERE id = ?', [row.id]);
      const user = {
        id: row.user_id,
        role: row.role,
        auth_provider: row.auth_provider,
        email: row.email,
        display_name: row.display_name,
        created_at: row.created_at,
      };
      const tokens = await issueTokenPair(conn, user, req.body.deviceId || row.device_id || null);
      const onboardingCompleted = await hasCompletedOnboarding(conn, user.id);
      const entitlement = await getUserEntitlement(conn, user.id);
      return { user: sanitizeUser(user, onboardingCompleted), tokens, entitlement };
    });
    res.json(result);
  })
);

router.post(
  '/logout',
  requireAuth,
  asyncHandler(async (req, res) => {
    const refreshToken = req.body?.refreshToken;
    if (refreshToken) {
      await pool.query(
        'UPDATE refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(3) WHERE user_id = ? AND token_hash = ?',
        [req.user.id, hashToken(refreshToken)]
      );
    } else {
      await pool.query(
        'UPDATE refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(3) WHERE user_id = ? AND revoked_at IS NULL',
        [req.user.id]
      );
    }
    res.json({ ok: true });
  })
);

router.delete(
  '/account',
  requireAuth,
  asyncHandler(async (req, res) => {
    await withTransaction(async (conn) => {
      await conn.query(
        'UPDATE refresh_tokens SET revoked_at = CURRENT_TIMESTAMP(3) WHERE user_id = ?',
        [req.user.id]
      );
      await conn.query(
        'UPDATE users SET deleted_at = CURRENT_TIMESTAMP(3), email = NULL, password_hash = NULL WHERE id = ?',
        [req.user.id]
      );
    });
    res.json({ ok: true });
  })
);

module.exports = router;
