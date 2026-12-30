'use strict';

const express = require('express');
const { pool, pingDb } = require('../config/db');
const { env } = require('../config/env');
const { asyncHandler } = require('../utils/errors');

const router = express.Router();

router.get(
  '/',
  asyncHandler(async (_req, res) => {
    const dbOk = await pingDb();
    let catalogVersion = 1;
    if (dbOk) {
      const [[row]] = await pool.query('SELECT catalog_version FROM content_versions WHERE id = 1');
      catalogVersion = row ? Number(row.catalog_version) : 1;
    }
    res.json({
      status: dbOk ? 'ok' : 'degraded',
      service: 'homeworkout-api',
      database: {
        connected: dbOk,
        host: env.db.host,
        port: env.db.port,
        name: env.db.database,
      },
      catalogVersion,
      timestamp: new Date().toISOString(),
    });
  })
);

module.exports = router;
