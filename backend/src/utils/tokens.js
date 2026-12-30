'use strict';

const crypto = require('crypto');
const jwt = require('jsonwebtoken');
const { env } = require('../config/env');

function signAccessToken(user) {
  return jwt.sign(
    {
      sub: user.id,
      role: user.role,
      provider: user.auth_provider,
    },
    env.jwt.accessSecret,
    { expiresIn: env.jwt.accessTtl }
  );
}

function generateRefreshToken() {
  return crypto.randomBytes(48).toString('base64url');
}

function hashToken(token) {
  return crypto.createHash('sha256').update(String(token)).digest('hex');
}

function refreshExpiryDate() {
  return new Date(Date.now() + env.jwt.refreshTtlDays * 86_400_000);
}

async function issueTokenPair(conn, user, deviceId = null) {
  const accessToken = signAccessToken(user);
  const refreshToken = generateRefreshToken();
  const tokenHash = hashToken(refreshToken);
  const expiresAt = refreshExpiryDate();

  await conn.query(
    `INSERT INTO refresh_tokens (user_id, token_hash, device_id, expires_at)
     VALUES (?, ?, ?, ?)`,
    [user.id, tokenHash, deviceId, expiresAt]
  );

  return {
    accessToken,
    refreshToken,
    expiresIn: env.jwt.accessTtl,
    refreshExpiresAt: expiresAt.toISOString(),
  };
}

module.exports = {
  signAccessToken,
  generateRefreshToken,
  hashToken,
  refreshExpiryDate,
  issueTokenPair,
};
