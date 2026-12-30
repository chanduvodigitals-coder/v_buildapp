'use strict';

const { AppError } = require('../utils/errors');

function formatZodIssues(issues) {
  return issues.map((issue) => ({
    path: issue.path.join('.'),
    message: issue.message,
  }));
}

function validateBody(schema) {
  return (req, _res, next) => {
    const result = schema.safeParse(req.body);
    if (!result.success) {
      return next(
        new AppError(400, 'VALIDATION_ERROR', 'Request body validation failed', formatZodIssues(result.error.issues))
      );
    }
    req.body = result.data;
    return next();
  };
}

function validateQuery(schema) {
  return (req, _res, next) => {
    const result = schema.safeParse(req.query);
    if (!result.success) {
      return next(
        new AppError(400, 'VALIDATION_ERROR', 'Query parameter validation failed', formatZodIssues(result.error.issues))
      );
    }
    req.query = result.data;
    return next();
  };
}

module.exports = { validateBody, validateQuery };
