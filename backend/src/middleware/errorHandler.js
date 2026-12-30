'use strict';

const { AppError } = require('../utils/errors');

function notFoundHandler(req, _res, next) {
  next(new AppError(404, 'NOT_FOUND', `Route ${req.method} ${req.originalUrl} not found`));
}

function errorHandler(err, req, res, _next) {
  const requestId = req.id || req.headers['x-request-id'] || undefined;

  if (err instanceof AppError) {
    return res.status(err.status).json({
      error: {
        code: err.code,
        message: err.message,
        details: err.details || [],
        requestId,
      },
    });
  }

  // MySQL duplicate key safeguard
  if (err && err.code === 'ER_DUP_ENTRY') {
    return res.status(409).json({
      error: {
        code: 'CONFLICT',
        message: 'A record with this unique value already exists',
        details: [],
        requestId,
      },
    });
  }

  // JSON syntax error
  if (err && err.type === 'entity.parse.failed') {
    return res.status(400).json({
      error: {
        code: 'INVALID_JSON',
        message: 'Malformed JSON request body',
        details: [],
        requestId,
      },
    });
  }

  if (req.log) {
    req.log.error({ err }, 'Unhandled API error');
  } else {
    console.error(err);
  }

  return res.status(500).json({
    error: {
      code: 'INTERNAL_ERROR',
      message: 'An unexpected server error occurred',
      details: [],
      requestId,
    },
  });
}

module.exports = { notFoundHandler, errorHandler };
