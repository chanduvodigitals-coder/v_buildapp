'use strict';

const rateLimit = require('express-rate-limit');
const { env } = require('../config/env');

const apiLimiter = rateLimit({
  windowMs: env.rateLimit.windowMs,
  max: env.isTest ? 10000 : env.rateLimit.max,
  standardHeaders: true,
  legacyHeaders: false,
  message: {
    error: {
      code: 'RATE_LIMITED',
      message: 'Too many requests. Please slow down and try again shortly.',
      details: [],
    },
  },
});

const authLimiter = rateLimit({
  windowMs: env.rateLimit.windowMs,
  max: env.isTest ? 10000 : env.rateLimit.authMax,
  standardHeaders: true,
  legacyHeaders: false,
  message: {
    error: {
      code: 'AUTH_RATE_LIMITED',
      message: 'Too many authentication attempts. Please try again later.',
      details: [],
    },
  },
});

module.exports = { apiLimiter, authLimiter };
