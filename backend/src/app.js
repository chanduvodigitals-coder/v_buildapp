'use strict';

const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const express = require('express');
const helmet = require('helmet');
const cors = require('cors');
const pinoHttp = require('pino-http');
const swaggerUi = require('swagger-ui-express');
const YAML = require('yaml');

const { env } = require('./config/env');
const { pool } = require('./config/db');
const { logger } = require('./config/logger');
const { apiLimiter } = require('./middleware/rateLimit');
const { notFoundHandler, errorHandler } = require('./middleware/errorHandler');

const healthRoutes = require('./routes/health');
const authRoutes = require('./routes/auth');
const profileRoutes = require('./routes/profile');
const catalogRoutes = require('./routes/catalog');
const plansRoutes = require('./routes/plans');
const customWorkoutRoutes = require('./routes/customWorkouts');
const sessionRoutes = require('./routes/sessions');
const reportRoutes = require('./routes/reports');
const reminderRoutes = require('./routes/reminders');
const achievementRoutes = require('./routes/achievements');
const syncRoutes = require('./routes/sync');
const feedbackRoutes = require('./routes/feedback');
const aiRoutes = require('./routes/ai');
const billingRoutes = require('./routes/billing');
const walkingRoutes = require('./routes/walking');
const cameraRoutes = require('./routes/camera');

function createApp() {
  const app = express();

  app.set('trust proxy', 1);
  app.use(
    helmet({
      crossOriginResourcePolicy: { policy: 'cross-origin' },
    })
  );

  app.use(
    cors({
      origin: (origin, cb) => {
        if (!origin) return cb(null, true);
        if (env.corsOrigins.includes('*') || env.corsOrigins.includes(origin)) {
          return cb(null, true);
        }
        return cb(null, env.nodeEnv === 'development');
      },
      credentials: true,
    })
  );

  app.use(
    pinoHttp({
      logger,
      genReqId: (req) => req.headers['x-request-id'] || crypto.randomUUID(),
    })
  );

  app.use(express.json({ limit: '15mb' }));
  app.use('/api/v1', apiLimiter);

  // Serve original SVG / Lottie / MP4 media assets and user-uploaded avatars & motivation music
  const uploadsDir = path.join(__dirname, '..', 'uploads');
  if (!fs.existsSync(path.join(uploadsDir, 'avatars'))) {
    fs.mkdirSync(path.join(uploadsDir, 'avatars'), { recursive: true });
  }
  if (!fs.existsSync(path.join(uploadsDir, 'music'))) {
    fs.mkdirSync(path.join(uploadsDir, 'music'), { recursive: true });
  }
  app.use('/media', express.static(path.join(__dirname, '..', 'media'), { maxAge: '7d' }));
  app.use('/uploads', express.static(uploadsDir, { maxAge: '1d' }));

  // OpenAPI docs
  const openApiPath = path.join(__dirname, 'docs', 'openapi.yaml');
  if (fs.existsSync(openApiPath)) {
    const spec = YAML.parse(fs.readFileSync(openApiPath, 'utf8'));
    app.use('/api/docs', swaggerUi.serve, swaggerUi.setup(spec));
    app.get('/api/docs.json', (_req, res) => res.json(spec));
  }

  // API v1 routes
  // Public persistent avatar endpoint backed by MySQL user_avatars (safe for Coil without Bearer header)
  app.get('/api/v1/avatars/:userId', async (req, res, next) => {
    try {
      const userId = String(req.params.userId || '').trim();
      if (!/^[a-zA-Z0-9-]{8,64}$/.test(userId)) {
        return res.status(400).end();
      }
      const [[row]] = await pool.query(
        'SELECT mime_type, data FROM user_avatars WHERE user_id = ? LIMIT 1',
        [userId]
      );
      if (!row || !row.data) {
        return res.status(404).end();
      }
      res.set('Content-Type', row.mime_type || 'image/jpeg');
      res.set('Cache-Control', 'public, max-age=86400');
      return res.send(row.data);
    } catch (err) {
      return next(err);
    }
  });

  app.use('/api/v1/health', healthRoutes);
  app.use('/api/v1/auth', authRoutes);
  app.use('/api/v1/me', profileRoutes);
  app.use('/api/v1', catalogRoutes);
  app.use('/api/v1/plans', plansRoutes);
  app.use('/api/v1/custom-workouts', customWorkoutRoutes);
  app.use('/api/v1/sessions', sessionRoutes);
  app.use('/api/v1/reports', reportRoutes);
  app.use('/api/v1/reminders', reminderRoutes);
  app.use('/api/v1/achievements', achievementRoutes);
  app.use('/api/v1/sync', syncRoutes);
  app.use('/api/v1/feedback', feedbackRoutes);
  app.use('/api/v1/ai', aiRoutes);
  app.use('/api/v1/billing', billingRoutes);
  app.use('/api/v1/walking', walkingRoutes);
  app.use('/api/v1/camera', cameraRoutes);

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
}

module.exports = { createApp };
