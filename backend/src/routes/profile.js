'use strict';

const fs = require('fs');
const path = require('path');
const express = require('express');
const { z } = require('zod');
const { pool, withTransaction } = require('../config/db');
const { AppError, asyncHandler } = require('../utils/errors');
const { computeBmi, bmiCategory, parseJsonField } = require('../utils/metrics');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { getUserEntitlement } = require('../middleware/entitlements');

const router = express.Router();
router.use(requireAuth);

const AVATARS_DIR = path.join(__dirname, '..', '..', 'uploads', 'avatars');

const profileSchema = z.object({
  displayName: z.string().trim().min(1).max(100).optional(),
  email: z.string().trim().email().max(191).transform((v) => v.toLowerCase()).optional(),
  phone: z.string().trim().max(32).nullable().optional(),
  address: z.string().trim().max(255).nullable().optional(),
  bio: z.string().trim().max(255).nullable().optional(),
  healthNotes: z.string().trim().max(1000).nullable().optional(),
  goal: z.enum(['BUILD_MUSCLE', 'KEEP_FIT', 'LOSE_WEIGHT']).optional(),
  gender: z.string().trim().max(24).nullable().optional(),
  focusAreas: z.array(z.string().trim().max(64)).max(10).optional(),
  experienceLevel: z.enum(['BEGINNER', 'INTERMEDIATE', 'ADVANCED']).optional(),
  pushupCapacity: z.enum(['LT_5', 'BETWEEN_5_15', 'BETWEEN_15_30', 'GT_30']).nullable().optional(),
  heightCm: z.number().min(80).max(260).optional(),
  currentWeightKg: z.number().min(20).max(350).optional(),
  targetWeightKg: z.number().min(20).max(350).nullable().optional(),
  birthYear: z.number().int().min(1920).max(2020).nullable().optional(),
  onboardingCompleted: z.boolean().optional(),
});

const avatarSchema = z.object({
  dataUrl: z.string().min(30).max(5_500_000),
});

const settingsSchema = z.object({
  unitSystem: z.enum(['METRIC', 'IMPERIAL']).optional(),
  themeMode: z.enum(['SYSTEM', 'LIGHT', 'DARK']).optional(),
  languageCode: z.string().trim().min(2).max(24).optional(),
  weeklyGoalDays: z.number().int().min(1).max(7).optional(),
  firstDayOfWeek: z.enum(['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY']).optional(),
  defaultRestSec: z.number().int().min(5).max(300).optional(),
  defaultCountdownSec: z.number().int().min(3).max(30).optional(),
  coachVoiceEnabled: z.boolean().optional(),
  soundEffectsEnabled: z.boolean().optional(),
  halfwayCueEnabled: z.boolean().optional(),
  ttsRate: z.number().min(0.5).max(2.0).optional(),
  wifiOnlySync: z.boolean().optional(),
});

function formatProfile(row) {
  if (!row) return null;
  const bmi = computeBmi(row.current_weight_kg, row.height_cm);
  return {
    phone: row.phone || null,
    address: row.address || null,
    bio: row.bio || null,
    healthNotes: row.health_notes || null,
    goal: row.goal,
    gender: row.gender,
    focusAreas: parseJsonField(row.focus_areas_json, []),
    experienceLevel: row.experience_level,
    pushupCapacity: row.pushup_capacity,
    heightCm: Number(row.height_cm),
    currentWeightKg: Number(row.current_weight_kg),
    targetWeightKg: row.target_weight_kg !== null ? Number(row.target_weight_kg) : null,
    birthYear: row.birth_year,
    onboardingCompleted: Boolean(row.onboarding_completed),
    bmi,
    bmiCategory: bmiCategory(bmi),
    updatedAt: row.updated_at,
  };
}

function formatSettings(row) {
  if (!row) return null;
  return {
    unitSystem: row.unit_system,
    themeMode: row.theme_mode,
    languageCode: row.language_code,
    weeklyGoalDays: Number(row.weekly_goal_days),
    firstDayOfWeek: row.first_day_of_week || 'SUNDAY',
    defaultRestSec: Number(row.default_rest_sec),
    defaultCountdownSec: Number(row.default_countdown_sec),
    coachVoiceEnabled: Boolean(row.coach_voice_enabled),
    soundEffectsEnabled: Boolean(row.sound_effects_enabled),
    halfwayCueEnabled: Boolean(row.halfway_cue_enabled),
    ttsRate: Number(row.tts_rate),
    wifiOnlySync: Boolean(row.wifi_only_sync),
    updatedAt: row.updated_at,
  };
}

router.get(
  '/',
  asyncHandler(async (req, res) => {
    const [[user]] = await pool.query(
      'SELECT id, email, auth_provider, display_name, avatar_url, role, created_at FROM users WHERE id = ? AND deleted_at IS NULL',
      [req.user.id]
    );
    if (!user) throw new AppError(404, 'USER_NOT_FOUND', 'User not found');

    const [[profile]] = await pool.query('SELECT * FROM user_profiles WHERE user_id = ?', [req.user.id]);
    const [[settings]] = await pool.query('SELECT * FROM user_settings WHERE user_id = ?', [req.user.id]);
    const entitlement = await getUserEntitlement(pool, req.user.id);

    res.json({
      user: {
        id: user.id,
        email: user.email,
        authProvider: user.auth_provider,
        displayName: user.display_name,
        avatarUrl: user.avatar_url || null,
        role: user.role,
        createdAt: user.created_at,
      },
      profile: formatProfile(profile),
      settings: formatSettings(settings),
      entitlement,
    });
  })
);

router.put(
  '/profile',
  validateBody(profileSchema),
  asyncHandler(async (req, res) => {
    const b = req.body;
    const out = await withTransaction(async (conn) => {
      if (b.email !== undefined) {
        const [[existing]] = await conn.query(
          'SELECT id FROM users WHERE email = ? AND id <> ? AND deleted_at IS NULL LIMIT 1',
          [b.email, req.user.id]
        );
        if (existing) {
          throw new AppError(409, 'EMAIL_EXISTS', 'That email address is already used by another account');
        }
        await conn.query('UPDATE users SET email = ? WHERE id = ?', [b.email, req.user.id]);
      }

      if (b.displayName !== undefined) {
        await conn.query('UPDATE users SET display_name = ? WHERE id = ?', [b.displayName, req.user.id]);
      }

      const updates = [];
      const params = [];
      const assign = (col, val) => {
        if (val !== undefined) {
          updates.push(`${col} = ?`);
          params.push(val);
        }
      };

      assign('phone', b.phone);
      assign('address', b.address);
      assign('bio', b.bio);
      assign('health_notes', b.healthNotes);
      assign('goal', b.goal);
      assign('gender', b.gender);
      assign('focus_areas_json', b.focusAreas !== undefined ? JSON.stringify(b.focusAreas) : undefined);
      assign('experience_level', b.experienceLevel);
      assign('pushup_capacity', b.pushupCapacity);
      assign('height_cm', b.heightCm);
      assign('current_weight_kg', b.currentWeightKg);
      assign('target_weight_kg', b.targetWeightKg);
      assign('birth_year', b.birthYear);
      assign('onboarding_completed', b.onboardingCompleted !== undefined ? (b.onboardingCompleted ? 1 : 0) : undefined);

      if (updates.length > 0) {
        params.push(req.user.id);
        await conn.query(`UPDATE user_profiles SET ${updates.join(', ')} WHERE user_id = ?`, params);
      }

      const [[userRow]] = await conn.query(
        'SELECT id, email, auth_provider, display_name, avatar_url, role, created_at FROM users WHERE id = ?',
        [req.user.id]
      );
      const [[row]] = await conn.query('SELECT * FROM user_profiles WHERE user_id = ?', [req.user.id]);
      return {
        user: {
          id: userRow.id,
          email: userRow.email,
          authProvider: userRow.auth_provider,
          displayName: userRow.display_name,
          avatarUrl: userRow.avatar_url || null,
          role: userRow.role,
          createdAt: userRow.created_at,
        },
        profile: formatProfile(row),
      };
    });
    res.json(out);
  })
);

router.post(
  '/avatar',
  validateBody(avatarSchema),
  asyncHandler(async (req, res) => {
    const match = /^data:image\/(jpeg|jpg|png|webp);base64,([A-Za-z0-9+/=\r\n]+)$/.exec(req.body.dataUrl);
    if (!match) {
      throw new AppError(400, 'INVALID_IMAGE', 'Avatar must be a base64 JPEG, PNG, or WebP image');
    }
    const mimeType = match[1] === 'jpg' ? 'image/jpeg' : `image/${match[1]}`;
    const ext = match[1] === 'jpeg' ? 'jpg' : match[1];
    const buf = Buffer.from(match[2], 'base64');
    if (buf.length < 32 || buf.length > 3_800_000) {
      throw new AppError(400, 'INVALID_IMAGE_SIZE', 'Avatar image must be under 3.5 MB');
    }

    const [[user]] = await pool.query(
      'SELECT id FROM users WHERE id = ? AND deleted_at IS NULL LIMIT 1',
      [req.user.id]
    );
    if (!user) {
      throw new AppError(401, 'USER_NOT_FOUND', 'Session expired — please sign out and sign in again.');
    }

    // Store persistently in MySQL so avatars survive Railway container redeploys
    await pool.query(
      `INSERT INTO user_avatars (user_id, mime_type, data)
       VALUES (?, ?, ?)
       ON DUPLICATE KEY UPDATE mime_type = VALUES(mime_type), data = VALUES(data), updated_at = CURRENT_TIMESTAMP(3)`,
      [req.user.id, mimeType, buf]
    );

    // Best-effort local disk copy for local dev compatibility
    try {
      fs.mkdirSync(AVATARS_DIR, { recursive: true });
      const fileName = `${req.user.id}-${Date.now()}.${ext}`;
      fs.writeFileSync(path.join(AVATARS_DIR, fileName), buf);
    } catch {
      // Ignore ephemeral filesystem errors in cloud containers
    }

    const avatarUrl = `/api/v1/avatars/${req.user.id}?v=${Date.now()}`;
    await pool.query('UPDATE users SET avatar_url = ? WHERE id = ?', [avatarUrl, req.user.id]);
    res.json({ avatarUrl });
  })
);

router.put(
  '/settings',
  validateBody(settingsSchema),
  asyncHandler(async (req, res) => {
    const b = req.body;
    const updates = [];
    const params = [];
    const assign = (col, val) => {
      if (val !== undefined) {
        updates.push(`${col} = ?`);
        params.push(val);
      }
    };

    assign('unit_system', b.unitSystem);
    assign('theme_mode', b.themeMode);
    assign('language_code', b.languageCode);
    assign('weekly_goal_days', b.weeklyGoalDays);
    assign('first_day_of_week', b.firstDayOfWeek);
    assign('default_rest_sec', b.defaultRestSec);
    assign('default_countdown_sec', b.defaultCountdownSec);
    assign('coach_voice_enabled', b.coachVoiceEnabled !== undefined ? (b.coachVoiceEnabled ? 1 : 0) : undefined);
    assign('sound_effects_enabled', b.soundEffectsEnabled !== undefined ? (b.soundEffectsEnabled ? 1 : 0) : undefined);
    assign('halfway_cue_enabled', b.halfwayCueEnabled !== undefined ? (b.halfwayCueEnabled ? 1 : 0) : undefined);
    assign('tts_rate', b.ttsRate);
    assign('wifi_only_sync', b.wifiOnlySync !== undefined ? (b.wifiOnlySync ? 1 : 0) : undefined);

    if (updates.length > 0) {
      params.push(req.user.id);
      await pool.query(`UPDATE user_settings SET ${updates.join(', ')} WHERE user_id = ?`, params);
    }

    const [[row]] = await pool.query('SELECT * FROM user_settings WHERE user_id = ?', [req.user.id]);
    res.json({ settings: formatSettings(row) });
  })
);

router.post(
  '/progress/reset',
  asyncHandler(async (req, res) => {
    await withTransaction(async (conn) => {
      await conn.query('UPDATE workout_sessions SET deleted_at = CURRENT_TIMESTAMP(3) WHERE user_id = ? AND deleted_at IS NULL', [
        req.user.id,
      ]);
      await conn.query('DELETE FROM daily_activity_summary WHERE user_id = ?', [req.user.id]);
      await conn.query("UPDATE user_plan_enrollments SET status = 'ABANDONED' WHERE user_id = ? AND status = 'ACTIVE'", [
        req.user.id,
      ]);
      await conn.query('DELETE FROM user_achievements WHERE user_id = ?', [req.user.id]);
    });
    res.json({ ok: true });
  })
);

module.exports = router;
