'use strict';

const jwt = require('jsonwebtoken');
const { env } = require('../config/env');
const { AppError } = require('../utils/errors');

function extractBearer(req) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) return null;
  const token = header.slice(7).trim();
  return token || null;
}

function requireAuth(req, _res, next) {
  const token = extractBearer(req);
  if (!token) {
    return next(new AppError(401, 'UNAUTHORIZED', 'Missing Bearer access token'));
  }
  try {
    const payload = jwt.verify(token, env.jwt.accessSecret);
    req.user = {
      id: payload.sub,
      role: payload.role || 'USER',
      provider: payload.provider || 'GUEST',
    };
    return next();
  } catch (err) {
    const isExpired = err.name === 'TokenExpiredError';
    return next(
      new AppError(
        401,
        isExpired ? 'TOKEN_EXPIRED' : 'INVALID_TOKEN',
        isExpired ? 'Access token expired' : 'Invalid access token'
      )
    );
  }
}

function optionalAuth(req, _res, next) {
  const token = extractBearer(req);
  if (!token) {
    req.user = null;
    return next();
  }
  try {
    const payload = jwt.verify(token, env.jwt.accessSecret);
    req.user = {
      id: payload.sub,
      role: payload.role || 'USER',
      provider: payload.provider || 'GUEST',
    };
  } catch {
    req.user = null;
  }
  return next();
}

module.exports = { requireAuth, optionalAuth };
