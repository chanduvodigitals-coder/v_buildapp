'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const crypto = require('crypto');
const request = require('supertest');

process.env.NODE_ENV = 'test';
process.env.LOG_LEVEL = 'silent';

const { validateEnv } = require('../src/config/env');
const { pool, pingDb } = require('../src/config/db');
const { createApp } = require('../src/app');

let app;
let dbAvailable = false;
let dbError = null;

test.before(async () => {
  try {
    validateEnv();
    dbAvailable = await pingDb();
  } catch (err) {
    dbAvailable = false;
    dbError = err.message;
  }
  app = createApp();
});

test.after(async () => {
  await pool.end().catch(() => {});
});

test('full end-to-end API flow against XAMPP MySQL (port 3306)', async (t) => {
  if (!dbAvailable) {
    t.skip(`MySQL check failed: ${dbError || 'unreachable'}`);
    return;
  }

  // 1. Health check
  const health = await request(app).get('/api/v1/health').expect(200);
  assert.equal(health.body.status, 'ok');
  assert.equal(health.body.database.connected, true);

  // 2. Catalog sync
  const catalog = await request(app).get('/api/v1/catalog/sync?sinceVersion=0').expect(200);
  assert.equal(catalog.body.upToDate, false);
  assert.ok(catalog.body.exercises.length >= 70);
  assert.ok(catalog.body.workouts.length >= 20);
  assert.ok(catalog.body.plans.length >= 2);
  const firstWorkout = catalog.body.workouts[0];
  const firstExercise = catalog.body.exercises[0];

  // Delta up-to-date check
  const upToDate = await request(app)
    .get(`/api/v1/catalog/sync?sinceVersion=${catalog.body.catalogVersion}`)
    .expect(200);
  assert.equal(upToDate.body.upToDate, true);

  // 3. Guest session bootstrap
  const guest = await request(app)
    .post('/api/v1/auth/guest')
    .send({ displayName: 'Integration Tester', deviceId: 'test-device' })
    .expect(201);
  let token = guest.body.tokens.accessToken;
  let refreshToken = guest.body.tokens.refreshToken;
  const userId = guest.body.user.id;

  // 4. Unauthorized guard
  await request(app).get('/api/v1/me').expect(401);

  // 5. Update profile & settings
  const prof = await request(app)
    .put('/api/v1/me/profile')
    .set('Authorization', `Bearer ${token}`)
    .send({
      goal: 'BUILD_MUSCLE',
      experienceLevel: 'BEGINNER',
      heightCm: 175,
      currentWeightKg: 70,
      onboardingCompleted: true,
    })
    .expect(200);
  assert.equal(prof.body.profile.bmi, 22.86);

  // 6. Upgrade guest account to email account in place
  const uniqueEmail = `test-${Date.now()}@example.com`;
  const upgraded = await request(app)
    .post('/api/v1/auth/register')
    .set('Authorization', `Bearer ${token}`)
    .send({ email: uniqueEmail, password: 'StrongPassword123!' })
    .expect(201);
  assert.equal(upgraded.body.user.id, userId);
  assert.equal(upgraded.body.upgradedFromGuest, true);
  token = upgraded.body.tokens.accessToken;
  refreshToken = upgraded.body.tokens.refreshToken;

  // 7. Token rotation
  const refreshed = await request(app)
    .post('/api/v1/auth/refresh')
    .send({ refreshToken })
    .expect(200);
  token = refreshed.body.tokens.accessToken;

  // 8. Enroll in first plan
  const planId = catalog.body.plans[0].id;
  await request(app)
    .post(`/api/v1/plans/${planId}/enroll`)
    .set('Authorization', `Bearer ${token}`)
    .expect(201);

  // 9. Create custom workout
  const cwRes = await request(app)
    .post('/api/v1/custom-workouts')
    .set('Authorization', `Bearer ${token}`)
    .send({
      title: 'My Custom Burn',
      exercises: [
        { exerciseId: firstExercise.id, mode: 'REPS', targetValue: 15, restAfterSec: 20 },
      ],
    })
    .expect(201);
  const customId = cwRes.body.customWorkout.id;

  // 10. Record session + verify idempotency + achievement unlock + plan progress
  const mutId = crypto.randomUUID();
  const today = new Date().toISOString().slice(0, 10);
  const sessionPayload = {
    clientMutationId: mutId,
    sourceType: 'PLAN_DAY',
    workoutId: firstWorkout.id,
    planId,
    planDayNumber: 1,
    workoutTitleSnapshot: firstWorkout.title,
    startedAt: new Date(Date.now() - 480000).toISOString(),
    completedAt: new Date().toISOString(),
    localDate: today,
    durationSec: 480,
    difficultyRating: 'JUST_RIGHT',
    status: 'COMPLETED',
    exercises: [
      {
        exerciseId: firstExercise.id,
        mode: 'REPS',
        targetValue: 14,
        actualValue: 14,
        actualDurationSec: 40,
        skipped: false,
      },
    ],
  };

  const s1 = await request(app)
    .post('/api/v1/sessions')
    .set('Authorization', `Bearer ${token}`)
    .send(sessionPayload)
    .expect(201);
  assert.equal(s1.body.deduplicated, false);
  assert.ok(s1.body.newlyUnlockedAchievements.some((a) => a.slug === 'first-workout'));
  assert.equal(s1.body.planProgress.completedDays.includes(1), true);

  // Replay same mutation id -> 200 deduplicated
  const s2 = await request(app)
    .post('/api/v1/sessions')
    .set('Authorization', `Bearer ${token}`)
    .send(sessionPayload)
    .expect(200);
  assert.equal(s2.body.deduplicated, true);

  // 11. Summary, Weight log, Reminder, Achievements, Sync pull
  const summary = await request(app)
    .get(`/api/v1/reports/summary?today=${today}`)
    .set('Authorization', `Bearer ${token}`)
    .expect(200);
  assert.equal(summary.body.totalWorkouts, 1);

  await request(app)
    .post('/api/v1/reports/weight')
    .set('Authorization', `Bearer ${token}`)
    .send({ weightKg: 69.5, loggedDate: today })
    .expect(201);

  const rem = await request(app)
    .post('/api/v1/reminders')
    .set('Authorization', `Bearer ${token}`)
    .send({ label: 'Morning Training', timeHhmm: '07:30', daysMask: 62, enabled: true })
    .expect(201);
  assert.equal(rem.body.reminder.timeHhmm, '07:30');

  const ach = await request(app)
    .get('/api/v1/achievements')
    .set('Authorization', `Bearer ${token}`)
    .expect(200);
  assert.equal(ach.body.items.length, 12);

  await request(app)
    .get('/api/v1/sync/pull?cursor=2020-01-01T00:00:00.000Z')
    .set('Authorization', `Bearer ${token}`)
    .expect(200);

  // Cleanup test user (cascades cleanly)
  await request(app).delete(`/api/v1/custom-workouts/${customId}`).set('Authorization', `Bearer ${token}`).expect(200);
  await pool.query('DELETE FROM users WHERE id = ?', [userId]);
});
