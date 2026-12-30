'use strict';

const express = require('express');
const { pool } = require('../config/db');
const { asyncHandler } = require('../utils/errors');
const { requireAuth } = require('../middleware/auth');
const { getUserSummaryStats } = require('../services/activityService');

const router = express.Router();
router.use(requireAuth);

router.get(
  '/',
  asyncHandler(async (req, res) => {
    const stats = await getUserSummaryStats(pool, req.user.id);
    const [rows] = await pool.query(
      `SELECT a.*, ua.unlocked_at
       FROM achievements a
       LEFT JOIN user_achievements ua
         ON ua.achievement_id = a.id AND ua.user_id = ?
       ORDER BY a.sort_order ASC`,
      [req.user.id]
    );

    const items = rows.map((a) => {
      let current = 0;
      if (a.metric_type === 'WORKOUTS') current = stats.totalWorkouts;
      else if (a.metric_type === 'STREAK') current = Math.max(stats.currentStreak, stats.bestStreak);
      else if (a.metric_type === 'CALORIES') current = Math.round(stats.totalCaloriesKcal);
      else if (a.metric_type === 'MINUTES') current = stats.totalMinutes;
      else if (a.metric_type === 'PLAN_COMPLETE') current = stats.completedPlans;

      const progressPct = Math.min(100, Math.round((current / Number(a.threshold)) * 100));
      return {
        id: a.id,
        slug: a.slug,
        title: a.title,
        description: a.description,
        metricType: a.metric_type,
        threshold: Number(a.threshold),
        currentValue: current,
        progressPct,
        unlocked: Boolean(a.unlocked_at),
        unlockedAt: a.unlocked_at || null,
        badgeIconUrl: a.badge_icon_url,
      };
    });

    res.json({ items });
  })
);

module.exports = router;
