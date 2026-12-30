'use strict';

const pino = require('pino');
const { env } = require('./env');

const logger = pino({
  level: env.logLevel,
  redact: ['req.headers.authorization', 'body.password', 'body.refreshToken'],
  base: { service: 'homeworkout-api' },
});

module.exports = { logger };
