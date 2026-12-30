'use strict';

const { env, validateEnv } = require('./config/env');
const { logger } = require('./config/logger');
const { pool, pingDb } = require('./config/db');
const { createApp } = require('./app');

async function start() {
  validateEnv();

  const dbOk = await pingDb().catch((err) => {
    logger.warn({ err: err.message }, 'MySQL ping failed on startup — ensure XAMPP MySQL is running on port 3306');
    return false;
  });

  const app = createApp();
  const server = app.listen(env.port, '0.0.0.0', () => {
    logger.info(
      {
        port: env.port,
        mysql: `${env.db.host}:${env.db.port}/${env.db.database}`,
        dbConnected: dbOk,
        docs: `http://localhost:${env.port}/api/docs`,
      },
      'Home Workout API server started'
    );
  });

  const shutdown = async (signal) => {
    logger.info({ signal }, 'Shutting down server');
    server.close(async () => {
      await pool.end().catch(() => {});
      process.exit(0);
    });
  };

  process.on('SIGINT', () => shutdown('SIGINT'));
  process.on('SIGTERM', () => shutdown('SIGTERM'));
}

start().catch((err) => {
  console.error('[server] Fatal startup error:', err.message);
  process.exit(1);
});
