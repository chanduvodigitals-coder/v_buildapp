'use strict';

const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const express = require('express');
const { z } = require('zod');
const { pool } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { getUserEntitlement, requireActiveAccess } = require('../middleware/entitlements');

const router = express.Router();
router.use(requireAuth);

const MUSIC_DIR = path.join(__dirname, '..', '..', 'uploads', 'music');

const walkSessionSchema = z.object({
  localDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/),
  startLat: z.number().min(-90).max(90).nullable().optional(),
  startLng: z.number().min(-180).max(180).nullable().optional(),
  endLat: z.number().min(-90).max(90).nullable().optional(),
  endLng: z.number().min(-180).max(180).nullable().optional(),
  routePoints: z.array(z.object({ lat: z.number(), lng: z.number(), ts: z.number().optional() })).max(1000).optional(),
  distanceM: z.number().min(0).max(200_000),
  durationSec: z.number().int().min(1).max(86_400),
  caloriesKcal: z.number().min(0).max(10_000),
  steps: z.number().int().min(0).max(200_000).default(0),
  avgSpeedKmh: z.number().min(0).max(60).default(0),
  slowdownAlertsCount: z.number().int().min(0).max(200).default(0),
  startedAt: z.string(),
  completedAt: z.string(),
});

router.get(
  '/sessions',
  asyncHandler(async (req, res) => {
    const [rows] = await pool.query(
      `SELECT id, local_date, start_lat, start_lng, end_lat, end_lng, distance_m, duration_sec,
              calories_kcal, steps, avg_speed_kmh, slowdown_alerts_count, started_at, completed_at
       FROM walking_sessions
       WHERE user_id = ?
       ORDER BY completed_at DESC
       LIMIT 30`,
      [req.user.id]
    );
    res.json({
      items: rows.map((r) => ({
        id: r.id,
        localDate: String(r.local_date).slice(0, 10),
        startLat: r.start_lat !== null ? Number(r.start_lat) : null,
        startLng: r.start_lng !== null ? Number(r.start_lng) : null,
        endLat: r.end_lat !== null ? Number(r.end_lat) : null,
        endLng: r.end_lng !== null ? Number(r.end_lng) : null,
        distanceM: Number(r.distance_m),
        durationSec: Number(r.duration_sec),
        caloriesKcal: Number(r.calories_kcal),
        steps: Number(r.steps),
        avgSpeedKmh: Number(r.avg_speed_kmh),
        slowdownAlertsCount: Number(r.slowdown_alerts_count),
        startedAt: r.started_at,
        completedAt: r.completed_at,
      })),
    });
  })
);

router.post(
  '/sessions',
  requireActiveAccess,
  validateBody(walkSessionSchema),
  asyncHandler(async (req, res) => {
    const b = req.body;
    const id = crypto.randomUUID();
    await pool.query(
      `INSERT INTO walking_sessions (
         id, user_id, local_date, start_lat, start_lng, end_lat, end_lng, route_json,
         distance_m, duration_sec, calories_kcal, steps, avg_speed_kmh, slowdown_alerts_count,
         started_at, completed_at
       ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [
        id,
        req.user.id,
        b.localDate,
        b.startLat ?? null,
        b.startLng ?? null,
        b.endLat ?? null,
        b.endLng ?? null,
        JSON.stringify(b.routePoints || []),
        b.distanceM,
        b.durationSec,
        b.caloriesKcal,
        b.steps,
        b.avgSpeedKmh,
        b.slowdownAlertsCount,
        new Date(b.startedAt),
        new Date(b.completedAt),
      ]
    );
    // Also mirror walk into workout_sessions so Report morning/afternoon/evening calorie breakdown counts walking!
    const wSid = crypto.randomUUID();
    await pool.query(
      `INSERT INTO workout_sessions (
         id, user_id, source_type, workout_title_snapshot, started_at, completed_at,
         local_date, duration_sec, calories_kcal, status, client_mutation_id
       ) VALUES (?, ?, 'PRESET', ?, ?, ?, ?, ?, ?, 'COMPLETED', ?)`,
      [
        wSid,
        req.user.id,
        `Walk ${(b.distanceM / 1000).toFixed(2)} km`,
        new Date(b.startedAt),
        new Date(b.completedAt),
        b.localDate,
        b.durationSec,
        b.caloriesKcal,
        crypto.randomUUID(),
      ]
    );
    await pool.query(
      `INSERT INTO daily_activity_summary (user_id, local_date, workouts_count, total_duration_sec, total_calories_kcal)
       VALUES (?, ?, 1, ?, ?)
       ON DUPLICATE KEY UPDATE
         workouts_count = workouts_count + 1,
         total_duration_sec = total_duration_sec + VALUES(total_duration_sec),
         total_calories_kcal = total_calories_kcal + VALUES(total_calories_kcal)`,
      [req.user.id, b.localDate, b.durationSec, b.caloriesKcal]
    );
    res.status(201).json({ id, ok: true });
  })
);

// PRO custom motivation songs upload (MP3 / M4A / WAV / OGG base64)
const trackSchema = z.object({
  title: z.string().trim().min(1).max(120),
  dataUrl: z.string().min(40).max(14_000_000),
});

router.get(
  '/music',
  asyncHandler(async (req, res) => {
    const [rows] = await pool.query(
      'SELECT id, title, file_url, file_size_bytes, created_at FROM user_motivation_tracks WHERE user_id = ? ORDER BY created_at DESC',
      [req.user.id]
    );
    res.json({
      items: rows.map((r) => ({
        id: r.id,
        title: r.title,
        fileUrl: r.file_url,
        fileSizeBytes: Number(r.file_size_bytes),
        createdAt: r.created_at,
      })),
    });
  })
);

router.post(
  '/music',
  requireActiveAccess,
  validateBody(trackSchema),
  asyncHandler(async (req, res) => {
    const ent = await getUserEntitlement(pool, req.user.id);
    if (!ent.isPro) {
      throw new AppError(403, 'PRO_REQUIRED', 'Custom motivation song uploads are a PRO feature.', {
        upgradeRequired: true,
      });
    }
    const match = /^data:audio\/(mpeg|mp3|mp4|m4a|x-m4a|wav|ogg);base64,([A-Za-z0-9+/=\r\n]+)$/.exec(
      req.body.dataUrl
    );
    if (!match) {
      throw new AppError(400, 'INVALID_AUDIO', 'Upload an MP3, M4A, WAV, or OGG audio file');
    }
    const rawExt = match[1];
    const ext = rawExt === 'mpeg' ? 'mp3' : rawExt === 'x-m4a' || rawExt === 'mp4' ? 'm4a' : rawExt;
    const buf = Buffer.from(match[2], 'base64');
    if (buf.length < 128 || buf.length > 10_000_000) {
      throw new AppError(400, 'INVALID_AUDIO_SIZE', 'Audio file must be under 10 MB');
    }
    fs.mkdirSync(MUSIC_DIR, { recursive: true });
    const id = crypto.randomUUID();
    const fileName = `${req.user.id}-${id.slice(0, 8)}.${ext}`;
    fs.writeFileSync(path.join(MUSIC_DIR, fileName), buf);
    const fileUrl = `/uploads/music/${fileName}`;
    await pool.query(
      'INSERT INTO user_motivation_tracks (id, user_id, title, file_url, file_size_bytes) VALUES (?, ?, ?, ?, ?)',
      [id, req.user.id, req.body.title, fileUrl, buf.length]
    );
    res.status(201).json({
      track: { id, title: req.body.title, fileUrl, fileSizeBytes: buf.length },
    });
  })
);

router.delete(
  '/music/:id',
  asyncHandler(async (req, res) => {
    const [[row]] = await pool.query(
      'SELECT file_url FROM user_motivation_tracks WHERE id = ? AND user_id = ?',
      [req.params.id, req.user.id]
    );
    if (!row) throw new AppError(404, 'TRACK_NOT_FOUND', 'Track not found');
    await pool.query('DELETE FROM user_motivation_tracks WHERE id = ? AND user_id = ?', [req.params.id, req.user.id]);
    const fp = path.join(__dirname, '..', '..', row.file_url.replace(/^\//, ''));
    if (fs.existsSync(fp)) fs.unlinkSync(fp);
    res.json({ ok: true });
  })
);

module.exports = router;
