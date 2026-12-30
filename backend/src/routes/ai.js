'use strict';

const crypto = require('crypto');
const express = require('express');
const { z } = require('zod');
const { pool, withTransaction } = require('../config/db');
const { env } = require('../config/env');
const { logger } = require('../config/logger');
const { requireAuth } = require('../middleware/auth');
const { validateBody } = require('../middleware/validate');
const { asyncHandler, AppError } = require('../utils/errors');
const { getUserEntitlement, recordAiCheckinUsage } = require('../middleware/entitlements');
const { computeBmi, bmiCategory, parseJsonField } = require('../utils/metrics');

const router = express.Router();
router.use(requireAuth);

const onboardingSchema = z.object({
  displayName: z.string().trim().max(100).optional(),
  gender: z.enum(['Male', 'Female']).default('Male'),
  focusAreas: z.array(z.string().trim().max(40)).min(1).max(8).default(['Full Body']),
  mainGoals: z.array(z.string().trim().max(40)).min(1).max(4).default(['Keep Fit']),
  motivations: z.array(z.string().trim().max(50)).max(6).default([]),
  pushupLevel: z.enum(['Beginner', 'Intermediate', 'Advanced']).default('Beginner'),
  concerns: z.array(z.string().trim().max(40)).max(8).default([]),
  activityLevel: z.enum(['Sedentary', 'Lightly active', 'Moderately active', 'Very active']).default('Lightly active'),
  weeklyGoalDays: z.number().int().min(1).max(7).default(4),
  firstDayOfWeek: z.enum(['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY']).default('SUNDAY'),
  weightKg: z.number().min(25).max(300).default(70),
  heightCm: z.number().min(100).max(240).default(170),
});

const CONCERN_KEYWORDS = {
  knee: ['jump', 'plyo', 'lunge', 'pistol', 'burpee', 'high knee', 'squat jump', 'box', 'skip', 'sprint', 'hop', 'split squat', 'run'],
  'lower back': ['deadlift', 'superman', 'good morning', 'back extension', 'hyperextension', 'sit-up', 'v-up', 'leg raise', 'arch', 'bent over'],
  shoulder: ['handstand', 'pike push', 'dip', 'overhead press', 'shoulder press', 'hindu', 'military', 'pull-up', 'chin-up', 'muscle-up'],
  ankle: ['jump', 'hop', 'skip', 'calf raise', 'sprint', 'run', 'plyo', 'box', 'burpee', 'star jump', 'high knee'],
  wrist: ['push-up', 'push up', 'pushup', 'plank', 'burpee', 'mountain climber', 'bear crawl', 'handstand', 'inchworm', 'dip'],
};

const FOCUS_TO_SLUG = {
  'full body': 'full-body',
  arm: 'arm',
  chest: 'chest',
  abs: 'abs',
  leg: 'leg',
  butt: 'butt',
  back: 'shoulder-back',
  'shoulder & back': 'shoulder-back',
  forearm: 'forearm',
  stretch: 'stretch',
};

function mapGoalEnum(goals) {
  const s = (goals || []).join(' ').toLowerCase();
  if (s.includes('lose')) return 'LOSE_WEIGHT';
  if (s.includes('build') || s.includes('muscle')) return 'BUILD_MUSCLE';
  return 'KEEP_FIT';
}

function mapExpEnum(pushupLevel) {
  if (pushupLevel === 'Advanced') return 'ADVANCED';
  if (pushupLevel === 'Intermediate') return 'INTERMEDIATE';
  return 'BEGINNER';
}

function mapPushupCap(pushupLevel) {
  if (pushupLevel === 'Advanced') return 'BETWEEN_15_30';
  if (pushupLevel === 'Intermediate') return 'BETWEEN_5_15';
  return 'LT_5';
}

function filterSafeExercises(allExercises, input) {
  const concernsLower = (input.concerns || []).map((c) => c.toLowerCase()).filter((c) => c !== 'none');
  const blockedWords = new Set();
  for (const c of concernsLower) {
    for (const [k, words] of Object.entries(CONCERN_KEYWORDS)) {
      if (c.includes(k)) words.forEach((w) => blockedWords.add(w));
    }
  }
  const maxDiff = input.pushupLevel === 'Beginner' ? 2 : 3;
  const focusSlugs = new Set(input.focusAreas.map((f) => FOCUS_TO_SLUG[f.toLowerCase()] || 'full-body'));
  const wantNoEquipment = true;

  const safe = [];
  let excludedCount = 0;

  for (const ex of allExercises) {
    const nl = `${ex.name} ${ex.primary_muscle || ''}`.toLowerCase();
    const hitConcern = Array.from(blockedWords).some((kw) => nl.includes(kw)) || (concernsLower.includes('knee') && ex.is_jumping);
    if (hitConcern) {
      excludedCount += 1;
      continue;
    }
    const diffOk = Number(ex.difficulty) <= maxDiff;
    let score = 0;
    if (focusSlugs.has(ex.focus_slug)) score += 4;
    if (wantNoEquipment && !ex.equipment_required) score += 2;
    if (ex.is_recommended) score += 2;
    if (diffOk) score += 2;
    if (input.mainGoals.some((g) => g.toLowerCase().includes('lose')) && Number(ex.met_value) >= 4.5) score += 1;
    if (input.mainGoals.some((g) => g.toLowerCase().includes('muscle')) && String(ex.default_mode) === 'REPS') score += 1;
    if (input.activityLevel === 'Sedentary' && Number(ex.difficulty) === 1) score += 2;
    safe.push({ ...ex, score });
  }

  safe.sort((a, b) => b.score - a.score || Number(a.difficulty) - Number(b.difficulty) || a.id - b.id);
  return { safe, excludedCount };
}

function rankWorkouts(allWorkouts, input) {
  const focusSlugs = new Set(input.focusAreas.map((f) => FOCUS_TO_SLUG[f.toLowerCase()] || 'full-body'));
  const targetDiff = input.pushupLevel === 'Beginner' ? 1 : input.pushupLevel === 'Intermediate' ? 2 : 3;
  const loseWeight = input.mainGoals.some((g) => g.toLowerCase().includes('lose'));
  const buildMuscle = input.mainGoals.some((g) => g.toLowerCase().includes('muscle'));

  const scored = allWorkouts.map((w) => {
    let score = 0;
    if (focusSlugs.has(w.focus_slug)) score += 5;
    if (focusSlugs.has('full-body') && (w.focus_slug === 'full-body' || w.slug.includes('full-body'))) score += 3;
    const diffGap = Math.abs(Number(w.difficulty) - targetDiff);
    score += Math.max(0, 4 - diffGap * 2);
    const tl = `${w.title} ${w.subtitle || ''}`.toLowerCase();
    if (loseWeight && (tl.includes('burn') || tl.includes('fat') || tl.includes('hiit') || tl.includes('lose'))) score += 3;
    if (buildMuscle && (tl.includes('build') || tl.includes('muscle') || tl.includes('chest') || tl.includes('arm') || tl.includes('abs'))) score += 3;
    if (input.concerns.some((c) => c.toLowerCase().includes('knee')) && tl.includes('no jump')) score += 4;
    if (input.gender === 'Female' && tl.includes('for men')) score -= 10;
    if (input.gender === 'Male' && tl.includes('for women')) score -= 10;
    if (input.gender === 'Female' && tl.includes('for women')) score += 3;
    if (input.gender === 'Male' && tl.includes('for men')) score += 3;
    if (Number(w.exercise_count || 0) > 0) score += 2;
    return { ...w, score };
  });

  scored.sort((a, b) => b.score - a.score || a.sort_order - b.sort_order);
  return scored;
}

function buildFallbackPlan(input, bmi, rankedWorkouts, safeExercises, excludedCount) {
  const loseWeight = input.mainGoals.some((g) => g.toLowerCase().includes('lose'));
  const buildMuscle = input.mainGoals.some((g) => g.toLowerCase().includes('muscle'));
  const focusLabel = input.focusAreas.length > 2 ? 'Full Body' : input.focusAreas.join(' & ');
  const planTitle = loseWeight
    ? `${focusLabel.toUpperCase()} FAT BURN`
    : buildMuscle
      ? `${focusLabel.toUpperCase()} MUSCLE BUILD`
      : `${focusLabel.toUpperCase()} FIT PLAN`;

  const activeName = input.displayName || 'Athlete';
  const activeConcerns = input.concerns.filter((c) => c.toLowerCase() !== 'none');
  const safetyFilters = activeConcerns.length
    ? activeConcerns.map((c) => `Joint-safe: avoided high-stress ${c.toLowerCase()} moves`)
    : ['Full mobility approved — balanced joint load'];

  const dailyTimeLabel =
    input.activityLevel === 'Sedentary'
      ? '8-15 Min'
      : input.pushupLevel === 'Beginner'
        ? '10-20 Min'
        : input.pushupLevel === 'Intermediate'
          ? '15-26 Min'
          : '20-32 Min';

  const days = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];
  const startIdx = days.indexOf(input.firstDayOfWeek);
  const orderedDays = startIdx >= 0 ? [...days.slice(startIdx), ...days.slice(0, startIdx)] : days;
  const topW = rankedWorkouts.slice(0, 6);
  const weeklySchedule = orderedDays.map((day, idx) => {
    const train = idx < input.weeklyGoalDays;
    if (!train || topW.length === 0) {
      return { day, focus: 'Active Recovery & Stretch', workoutId: null, durationLabel: '10 Min' };
    }
    const w = topW[idx % topW.length];
    return {
      day,
      focus: w.title,
      workoutId: w.id,
      durationLabel: `${Math.max(7, Math.round(Number(w.estimated_duration_sec || 600) / 60))} Min`,
    };
  });

  const coachingNote = activeConcerns.length
    ? `Hi ${activeName}! Based on your ${input.pushupLevel} level, BMI ${bmi.toFixed(1)} (${bmiCategory(bmi)}), and ${activeConcerns.join(', ')} care, we filtered out ${excludedCount} higher-strain exercises and built a ${input.weeklyGoalDays}-day/week plan focused on ${focusLabel}.`
    : `Hi ${activeName}! Your ${input.weeklyGoalDays}-day/week ${input.pushupLevel} plan targets ${focusLabel} to help you ${input.mainGoals.join(' & ').toLowerCase()} safely from home (BMI ${bmi.toFixed(1)} — ${bmiCategory(bmi)}).`;

  return {
    planTitle,
    planSubtitle: `Customized for ${activeName} · ${input.activityLevel}`,
    dailyTimeLabel,
    levelLabel: input.pushupLevel,
    targetAreaLabel: focusLabel,
    equipmentLabel: 'No Equipment',
    coachingNote,
    safetyFilters,
    recommendedWorkoutIds: topW.map((w) => w.id),
    recommendedExerciseIds: safeExercises.slice(0, 18).map((e) => e.id),
    excludedExerciseCount: excludedCount,
    weeklySchedule,
    modelUsed: 'mysql-rule-engine',
  };
}

async function callGroqCoach(input, bmi, rankedWorkouts, safeExercises, excludedCount) {
  if (!env.groq.apiKey) return null;

  const workoutOptions = rankedWorkouts.slice(0, 20).map((w) => ({
    id: w.id,
    title: w.title,
    focus: w.focus_slug,
    diff: w.difficulty,
    mins: Math.round(Number(w.estimated_duration_sec || 600) / 60),
  }));
  const exerciseOptions = safeExercises.slice(0, 40).map((e) => ({
    id: e.id,
    name: e.name,
    focus: e.focus_slug,
    diff: e.difficulty,
    muscle: e.primary_muscle,
    equip: e.equipment || 'Body Weight',
  }));

  const systemPrompt =
    'You are V/BUILD AI Fitness Coach. Return STRICT valid JSON only (no markdown fences) matching the schema: ' +
    '{"planTitle":"UPPERCASE 3-5 WORDS","planSubtitle":"short line","dailyTimeLabel":"e.g. 10-22 Min",' +
    '"levelLabel":"Beginner|Intermediate|Advanced","targetAreaLabel":"short label","equipmentLabel":"No Equipment",' +
    '"coachingNote":"2 warm encouraging sentences naming the user and mentioning their body concerns/BMI safely",' +
    '"safetyFilters":["2-4 crisp bullet strings"],"recommendedWorkoutIds":[up to 6 integer IDs ONLY from provided workouts],' +
    '"recommendedExerciseIds":[up to 16 integer IDs ONLY from provided exercises],' +
    '"weeklySchedule":[{"day":"SUNDAY","focus":"title","workoutId":123,"durationLabel":"15 Min"} x 7]}.';

  const userPrompt = JSON.stringify({
    userName: input.displayName || 'Athlete',
    gender: input.gender,
    focusAreas: input.focusAreas,
    mainGoals: input.mainGoals,
    motivations: input.motivations,
    pushupLevel: input.pushupLevel,
    bodyDiscomfortConcerns: input.concerns,
    activityLevel: input.activityLevel,
    weeklyTrainingDays: input.weeklyGoalDays,
    firstDayOfWeek: input.firstDayOfWeek,
    weightKg: Number(input.weightKg.toFixed(1)),
    heightCm: Number(input.heightCm.toFixed(1)),
    bmi: Number(bmi.toFixed(1)),
    bmiCategory: bmiCategory(bmi),
    excludedUnsafeExercisesCount: excludedCount,
    candidateWorkoutsFromDb: workoutOptions,
    candidateSafeExercisesFromDb: exerciseOptions,
  });

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 18000);
  try {
    const resp = await fetch('https://api.groq.com/openai/v1/chat/completions', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${env.groq.apiKey}`,
      },
      body: JSON.stringify({
        model: env.groq.model,
        temperature: 0.4,
        max_tokens: 1800,
        response_format: { type: 'json_object' },
        messages: [
          { role: 'system', content: systemPrompt },
          { role: 'user', content: userPrompt },
        ],
      }),
      signal: controller.signal,
    });

    if (!resp.ok) {
      const errTxt = await resp.text().catch(() => '');
      logger.warn({ status: resp.status, err: errTxt.slice(0, 200) }, 'Groq API returned non-OK');
      return null;
    }

    const json = await resp.json();
    const content = json?.choices?.[0]?.message?.content;
    if (!content) return null;
    const parsed = JSON.parse(content);

    const validWIds = new Set(workoutOptions.map((w) => w.id));
    const validEIds = new Set(exerciseOptions.map((e) => e.id));

    const recW = (Array.isArray(parsed.recommendedWorkoutIds) ? parsed.recommendedWorkoutIds : [])
      .map(Number)
      .filter((id) => validWIds.has(id));
    const recE = (Array.isArray(parsed.recommendedExerciseIds) ? parsed.recommendedExerciseIds : [])
      .map(Number)
      .filter((id) => validEIds.has(id));

    const schedule = Array.isArray(parsed.weeklySchedule)
      ? parsed.weeklySchedule.slice(0, 7).map((s) => ({
          day: String(s.day || '').toUpperCase(),
          focus: String(s.focus || 'Active Recovery'),
          workoutId: validWIds.has(Number(s.workoutId)) ? Number(s.workoutId) : null,
          durationLabel: String(s.durationLabel || '12 Min'),
        }))
      : [];

    return {
      planTitle: String(parsed.planTitle || 'CUSTOM AI PLAN').slice(0, 120),
      planSubtitle: String(parsed.planSubtitle || 'Personalized by Smart Coach').slice(0, 255),
      dailyTimeLabel: String(parsed.dailyTimeLabel || '10-22 Min').slice(0, 40),
      levelLabel: String(parsed.levelLabel || input.pushupLevel).slice(0, 32),
      targetAreaLabel: String(parsed.targetAreaLabel || input.focusAreas.join(' & ')).slice(0, 80),
      equipmentLabel: String(parsed.equipmentLabel || 'No Equipment').slice(0, 64),
      coachingNote: String(parsed.coachingNote || '').trim(),
      safetyFilters: Array.isArray(parsed.safetyFilters) ? parsed.safetyFilters.map(String).slice(0, 6) : [],
      recommendedWorkoutIds: recW.length ? recW : rankedWorkouts.slice(0, 6).map((w) => w.id),
      recommendedExerciseIds: recE.length ? recE : safeExercises.slice(0, 16).map((e) => e.id),
      excludedExerciseCount: excludedCount,
      weeklySchedule: schedule,
      modelUsed: json.model || env.groq.model,
    };
  } catch (err) {
    logger.warn({ err: err.message }, 'Groq AI request failed, using deterministic fallback');
    return null;
  } finally {
    clearTimeout(timer);
  }
}

router.post(
  '/plan',
  validateBody(onboardingSchema),
  asyncHandler(async (req, res) => {
    const input = req.body;
    const [[userRow]] = await pool.query('SELECT display_name FROM users WHERE id = ?', [req.user.id]);
    const effectiveName = input.displayName || userRow?.display_name || 'Athlete';
    const fullInput = { ...input, displayName: effectiveName };

    const bmi = computeBmi(fullInput.weightKg, fullInput.heightCm);

    // Load live 552 exercises & 82 workouts from MySQL
    const [allExercises] = await pool.query(
      `SELECT e.id, e.slug, e.name, b.slug AS focus_slug, e.primary_muscle, e.default_mode,
              e.default_value, e.met_value, e.difficulty, e.equipment_required, e.equipment,
              e.is_jumping, e.is_recommended, e.anim_type, e.gif_url
       FROM exercises e
       JOIN body_focus_areas b ON b.id = e.focus_area_id`
    );
    const [allWorkouts] = await pool.query(
      `SELECT w.id, w.slug, w.title, w.subtitle, b.slug AS focus_slug, w.difficulty,
              w.estimated_duration_sec, w.estimated_calories, w.cover_image_url, w.sort_order,
              (SELECT COUNT(*) FROM workout_exercises we WHERE we.workout_id = w.id) AS exercise_count
       FROM workouts w
       LEFT JOIN body_focus_areas b ON b.id = w.focus_area_id`
    );

    const { safe: safeExercises, excludedCount } = filterSafeExercises(allExercises, fullInput);
    const rankedWorkouts = rankWorkouts(allWorkouts, fullInput);

    // Generate personalized AI plan via Groq, falling back cleanly if unavailable
    const groqPlan = await callGroqCoach(fullInput, bmi, rankedWorkouts, safeExercises, excludedCount);
    const fallback = buildFallbackPlan(fullInput, bmi, rankedWorkouts, safeExercises, excludedCount);
    const plan = groqPlan
      ? {
          ...fallback,
          ...groqPlan,
          coachingNote: groqPlan.coachingNote || fallback.coachingNote,
          safetyFilters: groqPlan.safetyFilters.length ? groqPlan.safetyFilters : fallback.safetyFilters,
          weeklySchedule: groqPlan.weeklySchedule.length === 7 ? groqPlan.weeklySchedule : fallback.weeklySchedule,
        }
      : fallback;

    await withTransaction(async (conn) => {
      await conn.query(
        `INSERT INTO user_onboarding_answers (
           user_id, display_name, gender, focus_areas_json, main_goals_json, motivations_json,
           pushup_level, concerns_json, activity_level, weekly_goal_days, first_day_of_week, weight_kg, height_cm
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           display_name = VALUES(display_name),
           gender = VALUES(gender),
           focus_areas_json = VALUES(focus_areas_json),
           main_goals_json = VALUES(main_goals_json),
           motivations_json = VALUES(motivations_json),
           pushup_level = VALUES(pushup_level),
           concerns_json = VALUES(concerns_json),
           activity_level = VALUES(activity_level),
           weekly_goal_days = VALUES(weekly_goal_days),
           first_day_of_week = VALUES(first_day_of_week),
           weight_kg = VALUES(weight_kg),
           height_cm = VALUES(height_cm)`,
        [
          req.user.id,
          effectiveName,
          fullInput.gender,
          JSON.stringify(fullInput.focusAreas),
          JSON.stringify(fullInput.mainGoals),
          JSON.stringify(fullInput.motivations),
          fullInput.pushupLevel,
          JSON.stringify(fullInput.concerns),
          fullInput.activityLevel,
          fullInput.weeklyGoalDays,
          fullInput.firstDayOfWeek,
          fullInput.weightKg,
          fullInput.heightCm,
        ]
      );

      await conn.query(
        `UPDATE user_profiles
         SET goal = ?, gender = ?, focus_areas_json = ?, experience_level = ?,
             pushup_capacity = ?, height_cm = ?, current_weight_kg = ?, onboarding_completed = 1
         WHERE user_id = ?`,
        [
          mapGoalEnum(fullInput.mainGoals),
          fullInput.gender,
          JSON.stringify(fullInput.focusAreas),
          mapExpEnum(fullInput.pushupLevel),
          mapPushupCap(fullInput.pushupLevel),
          fullInput.heightCm,
          fullInput.weightKg,
          req.user.id,
        ]
      );

      await conn.query(
        `UPDATE user_settings SET weekly_goal_days = ?, first_day_of_week = ? WHERE user_id = ?`,
        [fullInput.weeklyGoalDays, fullInput.firstDayOfWeek, req.user.id]
      );

      await conn.query(
        `INSERT INTO user_ai_plans (
           user_id, plan_title, plan_subtitle, daily_time_label, level_label,
           target_area_label, equipment_label, coaching_note, safety_filters_json,
           recommended_workout_ids_json, recommended_exercise_ids_json,
           excluded_exercise_count, weekly_schedule_json, model_used
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           plan_title = VALUES(plan_title),
           plan_subtitle = VALUES(plan_subtitle),
           daily_time_label = VALUES(daily_time_label),
           level_label = VALUES(level_label),
           target_area_label = VALUES(target_area_label),
           equipment_label = VALUES(equipment_label),
           coaching_note = VALUES(coaching_note),
           safety_filters_json = VALUES(safety_filters_json),
           recommended_workout_ids_json = VALUES(recommended_workout_ids_json),
           recommended_exercise_ids_json = VALUES(recommended_exercise_ids_json),
           excluded_exercise_count = VALUES(excluded_exercise_count),
           weekly_schedule_json = VALUES(weekly_schedule_json),
           model_used = VALUES(model_used)`,
        [
          req.user.id,
          plan.planTitle,
          plan.planSubtitle,
          plan.dailyTimeLabel,
          plan.levelLabel,
          plan.targetAreaLabel,
          plan.equipmentLabel,
          plan.coachingNote,
          JSON.stringify(plan.safetyFilters),
          JSON.stringify(plan.recommendedWorkoutIds),
          JSON.stringify(plan.recommendedExerciseIds),
          plan.excludedExerciseCount,
          JSON.stringify(plan.weeklySchedule),
          plan.modelUsed,
        ]
      );
    });

    const workoutById = new Map(rankedWorkouts.map((w) => [w.id, w]));
    const exById = new Map(safeExercises.map((e) => [e.id, e]));

    res.json({
      userName: effectiveName,
      bmi: Number(bmi.toFixed(1)),
      bmiCategory: bmiCategory(bmi),
      plan,
      filteredWorkouts: plan.recommendedWorkoutIds.map((id) => workoutById.get(id)).filter(Boolean).map((w) => ({
        id: w.id,
        slug: w.slug,
        title: w.title,
        subtitle: w.subtitle,
        difficulty: Number(w.difficulty),
        durationMin: Math.max(5, Math.round(Number(w.estimated_duration_sec || 600) / 60)),
        exerciseCount: Number(w.exercise_count || 0),
      })),
      safeExercises: plan.recommendedExerciseIds.map((id) => exById.get(id)).filter(Boolean).map((e) => ({
        id: e.id,
        slug: e.slug,
        name: e.name,
        primaryMuscle: e.primary_muscle,
        difficulty: Number(e.difficulty),
        equipment: e.equipment || 'Body Weight',
        animType: e.anim_type || 'ARM_CIRCLE',
        gifUrl: e.gif_url || null,
      })),
    });
  })
);

router.get(
  '/plan',
  asyncHandler(async (req, res) => {
    const [[row]] = await pool.query('SELECT * FROM user_ai_plans WHERE user_id = ? LIMIT 1', [req.user.id]);
    const [[answers]] = await pool.query('SELECT * FROM user_onboarding_answers WHERE user_id = ? LIMIT 1', [req.user.id]);
    if (!row) {
      return res.json({ hasPlan: false, plan: null, onboarding: null });
    }
    res.json({
      hasPlan: true,
      onboarding: answers
        ? {
            displayName: answers.display_name,
            gender: answers.gender,
            focusAreas: parseJsonField(answers.focus_areas_json, []),
            mainGoals: parseJsonField(answers.main_goals_json, []),
            motivations: parseJsonField(answers.motivations_json, []),
            pushupLevel: answers.pushup_level,
            concerns: parseJsonField(answers.concerns_json, []),
            activityLevel: answers.activity_level,
            weeklyGoalDays: Number(answers.weekly_goal_days),
            firstDayOfWeek: answers.first_day_of_week,
            weightKg: Number(answers.weight_kg),
            heightCm: Number(answers.height_cm),
          }
        : null,
      plan: {
        planTitle: row.plan_title,
        planSubtitle: row.plan_subtitle,
        dailyTimeLabel: row.daily_time_label,
        levelLabel: row.level_label,
        targetAreaLabel: row.target_area_label,
        equipmentLabel: row.equipment_label,
        coachingNote: row.coaching_note,
        safetyFilters: parseJsonField(row.safety_filters_json, []),
        recommendedWorkoutIds: parseJsonField(row.recommended_workout_ids_json, []),
        recommendedExerciseIds: parseJsonField(row.recommended_exercise_ids_json, []),
        excludedExerciseCount: Number(row.excluded_exercise_count),
        weeklySchedule: parseJsonField(row.weekly_schedule_json, []),
        modelUsed: row.model_used,
        updatedAt: row.updated_at,
      },
    });
  })
);

// ---------------------------------------------------------------------------
// Real-Time Time-of-Day AI Coach Check-In (Morning / Afternoon / Evening)
// Uses Groq AI to ask dynamic calorie-aware questions and give safe relief
// exercises unique to each user's health condition & reported symptoms.
// ---------------------------------------------------------------------------

const checkinSchema = z.object({
  feelingText: z.string().trim().min(2).max(600),
  painAreas: z.array(z.string().trim().max(40)).max(8).optional().default([]),
  energyLevel: z.number().int().min(1).max(5).optional(),
  localDate: z.string().regex(/^\d{4}-\d{2}-\d{2}$/).optional(),
  hour: z.number().int().min(0).max(23).optional(),
  tzOffsetMin: z.number().int().min(-720).max(840).optional(),
});

function getTimeSlotFromHour(hour) {
  if (hour >= 4 && hour < 12) return 'MORNING';
  if (hour >= 12 && hour < 17) return 'AFTERNOON';
  if (hour >= 17 && hour < 21) return 'EVENING';
  return 'NIGHT';
}

function getTimeGreetingWord(slot) {
  if (slot === 'MORNING') return 'Good morning';
  if (slot === 'AFTERNOON') return 'Good afternoon';
  if (slot === 'EVENING') return 'Good evening';
  return 'Hello';
}

async function getUserTodayBreakdown(userId, localDate, tzOffsetMin = 330) {
  const [rows] = await pool.query(
    `SELECT id, workout_title_snapshot, started_at, duration_sec, calories_kcal
     FROM workout_sessions
     WHERE user_id = ? AND local_date = ? AND status = 'COMPLETED' AND deleted_at IS NULL
     ORDER BY started_at ASC`,
    [userId, localDate]
  );
  const b = {
    morningCalories: 0,
    afternoonCalories: 0,
    eveningCalories: 0,
    nightCalories: 0,
    morningWorkouts: 0,
    afternoonWorkouts: 0,
    eveningWorkouts: 0,
    nightWorkouts: 0,
    morningMinutes: 0,
    afternoonMinutes: 0,
    eveningMinutes: 0,
    totalTodayCalories: 0,
    totalTodayMinutes: 0,
    sessionTitles: [],
  };
  for (const r of rows) {
    const ms = new Date(r.started_at).getTime() + tzOffsetMin * 60_000;
    const h = new Date(ms).getUTCHours();
    const kcal = Number(r.calories_kcal || 0);
    const mins = Math.max(1, Math.round(Number(r.duration_sec || 0) / 60));
    b.totalTodayCalories += kcal;
    b.totalTodayMinutes += mins;
    b.sessionTitles.push(r.workout_title_snapshot);
    if (h >= 4 && h < 12) {
      b.morningCalories += kcal; b.morningWorkouts += 1; b.morningMinutes += mins;
    } else if (h >= 12 && h < 17) {
      b.afternoonCalories += kcal; b.afternoonWorkouts += 1; b.afternoonMinutes += mins;
    } else if (h >= 17 && h < 21) {
      b.eveningCalories += kcal; b.eveningWorkouts += 1; b.eveningMinutes += mins;
    } else {
      b.nightCalories += kcal; b.nightWorkouts += 1;
    }
  }
  for (const k of ['morningCalories', 'afternoonCalories', 'eveningCalories', 'nightCalories', 'totalTodayCalories']) {
    b[k] = Number(b[k].toFixed(1));
  }
  return b;
}

async function loadUserCoachContext(userId, localDate, tzOffsetMin) {
  const [[user]] = await pool.query(
    'SELECT id, display_name, email FROM users WHERE id = ? LIMIT 1',
    [userId]
  );
  const [[profile]] = await pool.query(
    'SELECT gender, phone, address, health_notes, height_cm, current_weight_kg, focus_areas_json, experience_level FROM user_profiles WHERE user_id = ? LIMIT 1',
    [userId]
  );
  const [[answers]] = await pool.query(
    'SELECT gender, focus_areas_json, main_goals_json, concerns_json, pushup_level, activity_level, weight_kg, height_cm FROM user_onboarding_answers WHERE user_id = ? LIMIT 1',
    [userId]
  );
  const breakdown = await getUserTodayBreakdown(userId, localDate, tzOffsetMin);
  const [[weekAgg]] = await pool.query(
    `SELECT COALESCE(SUM(workouts_count), 0) AS workouts_7d, COALESCE(SUM(total_calories_kcal), 0) AS kcal_7d
     FROM daily_activity_summary
     WHERE user_id = ? AND local_date >= DATE_SUB(?, INTERVAL 6 DAY)`,
    [userId, localDate]
  );
  const heightCm = Number(profile?.height_cm || answers?.height_cm || 170);
  const weightKg = Number(profile?.current_weight_kg || answers?.weight_kg || 70);
  const bmi = computeBmi(weightKg, heightCm);
  return {
    userName: user?.display_name || 'Athlete',
    gender: answers?.gender || profile?.gender || 'Male',
    heightCm,
    weightKg,
    bmi,
    bmiCategory: bmiCategory(bmi),
    pushupLevel: answers?.pushup_level || profile?.experience_level || 'Beginner',
    activityLevel: answers?.activity_level || 'Lightly active',
    focusAreas: parseJsonField(answers?.focus_areas_json || profile?.focus_areas_json, ['Full Body']),
    concerns: parseJsonField(answers?.concerns_json, []),
    healthNotes: profile?.health_notes || '',
    breakdown,
    workouts7d: Number(weekAgg?.workouts_7d || 0),
    calories7d: Number(Number(weekAgg?.kcal_7d || 0).toFixed(1)),
  };
}

function selectReliefCandidates(allExercises, allWorkouts, ctx, feelingText, painAreas) {
  const combined = `${feelingText || ''} ${(painAreas || []).join(' ')} ${(ctx.concerns || []).join(' ')} ${ctx.healthNotes || ''}`.toLowerCase();
  const hasLegPain = /leg|calf|quad|hamstring|thigh|shin|knee|ankle|heavy/.test(combined);
  const hasBackPain = /back|spine|waist|lumbar|stiff/.test(combined);
  const hasShoulderPain = /shoulder|neck|arm|wrist/.test(combined);
  const isTiredOrHeavy = /heavy|tired|exhaust|fatigue|sore|pain|ache|hurt|weak|low energy|rest|recover|dizzy/.test(combined);

  const blockWords = [];
  if (hasLegPain) blockWords.push('jump', 'burpee', 'squat', 'lunge', 'plyo', 'sprint', 'high knee', 'pistol', 'split squat', 'hop', 'skip', 'calf raise', 'wall sit');
  if (hasBackPain) blockWords.push('deadlift', 'superman', 'v-up', 'sit-up', 'good morning', 'arch', 'hyperextension');
  if (hasShoulderPain) blockWords.push('handstand', 'pike', 'dip', 'overhead', 'pull-up', 'push-up', 'pushup', 'plank');

  const reliefWords = ['stretch', 'mobility', 'relief', 'child', 'cat', 'cow', 'cobra', 'hamstring', 'butterfly', 'hip', 'calf', 'foam', 'twist', 'pose', 'roll', 'bridge', 'march', 'breathing', 'circles', 'rotation'];

  const scoredEx = allExercises
    .filter((ex) => {
      const nl = `${ex.name} ${ex.primary_muscle || ''}`.toLowerCase();
      if (isTiredOrHeavy && ex.is_jumping) return false;
      if (isTiredOrHeavy && blockWords.some((bw) => nl.includes(bw))) return false;
      return true;
    })
    .map((ex) => {
      const nl = `${ex.name} ${ex.primary_muscle || ''} ${ex.focus_slug || ''}`.toLowerCase();
      let score = 0;
      if (isTiredOrHeavy) {
        if (ex.focus_slug === 'stretch') score += 8;
        if (reliefWords.some((rw) => nl.includes(rw))) score += 5;
        if (Number(ex.difficulty) === 1) score += 3;
        if (hasLegPain && /calf|hamstring|quad|hip|leg|glute|stretch/.test(nl) && !/squat|lunge|jump/.test(nl)) score += 6;
        if (hasBackPain && /cat|cow|child|cobra|spine|twist|back|stretch/.test(nl)) score += 6;
        if (hasShoulderPain && /neck|chest opener|shoulder roll|breathing|lower/.test(nl)) score += 5;
      } else {
        if (Number(ex.difficulty) <= (ctx.pushupLevel === 'Beginner' ? 2 : 3)) score += 3;
        if (ctx.focusAreas.some((f) => nl.includes(String(f).toLowerCase()))) score += 4;
        if (ex.is_recommended) score += 2;
      }
      if (!ex.equipment_required) score += 1;
      return { ...ex, score };
    })
    .sort((a, b) => b.score - a.score || Number(a.difficulty) - Number(b.difficulty));

  const scoredW = allWorkouts
    .filter((w) => {
      const tl = `${w.title} ${w.subtitle || ''}`.toLowerCase();
      if (ctx.gender === 'Female' && tl.includes('for men')) return false;
      if (ctx.gender === 'Male' && tl.includes('for women')) return false;
      if (isTiredOrHeavy && /hiit|insane|extreme|advanced|brutal/.test(tl)) return false;
      return true;
    })
    .map((w) => {
      const tl = `${w.title} ${w.subtitle || ''} ${w.focus_slug || ''}`.toLowerCase();
      let score = 0;
      if (isTiredOrHeavy) {
        if (/stretch|relief|recovery|yoga|sleep|morning|cool|mobility|gentle|bed/.test(tl)) score += 10;
        if (hasLegPain && /stretch|upper|abs|arm|chest|relief/.test(tl) && !/leg|squat|jump|hiit/.test(tl)) score += 5;
        if (hasBackPain && /stretch|back|relief|gentle|posture/.test(tl)) score += 6;
        if (Number(w.difficulty) === 1) score += 3;
      } else {
        if (ctx.focusAreas.some((f) => tl.includes(String(f).toLowerCase()))) score += 5;
        if (Number(w.difficulty) === (ctx.pushupLevel === 'Beginner' ? 1 : ctx.pushupLevel === 'Intermediate' ? 2 : 3)) score += 3;
      }
      if (Number(w.exercise_count || 0) > 0) score += 2;
      return { ...w, score };
    })
    .sort((a, b) => b.score - a.score);

  return {
    isTiredOrHeavy,
    hasLegPain,
    hasBackPain,
    hasShoulderPain,
    exercises: scoredEx.slice(0, 28),
    workouts: scoredW.slice(0, 14),
  };
}

async function callGroqCheckin(systemPrompt, userPayload) {
  if (!env.groq.apiKey) return null;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 16000);
  try {
    const resp = await fetch('https://api.groq.com/openai/v1/chat/completions', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${env.groq.apiKey}`,
      },
      body: JSON.stringify({
        model: env.groq.model,
        temperature: 0.45,
        max_tokens: 1100,
        response_format: { type: 'json_object' },
        messages: [
          { role: 'system', content: systemPrompt },
          { role: 'user', content: JSON.stringify(userPayload) },
        ],
      }),
      signal: controller.signal,
    });
    if (!resp.ok) {
      const txt = await resp.text().catch(() => '');
      logger.warn({ status: resp.status, err: txt.slice(0, 180) }, 'Groq check-in non-OK');
      return null;
    }
    const json = await resp.json();
    const content = json?.choices?.[0]?.message?.content;
    if (!content) return null;
    return { parsed: JSON.parse(content), modelUsed: json.model || env.groq.model };
  } catch (err) {
    logger.warn({ err: err.message }, 'Groq check-in failed, using rule-based coach');
    return null;
  } finally {
    clearTimeout(timer);
  }
}

function hydrateCheckinFromRow(row, exMap, wMap) {
  const exIds = parseJsonField(row.recommended_exercise_ids_json, []);
  const wIds = parseJsonField(row.recommended_workout_ids_json, []);
  return {
    id: row.id,
    localDate: String(row.local_date).slice(0, 10),
    timeSlot: row.time_slot,
    feelingText: row.feeling_text,
    painAreas: parseJsonField(row.pain_areas_json, []),
    caloriesBurnedToday: Number(row.calories_burned_today),
    morningCalories: Number(row.morning_calories),
    afternoonCalories: Number(row.afternoon_calories),
    eveningCalories: Number(row.evening_calories),
    greeting: row.ai_greeting,
    summary: row.ai_summary,
    question: row.ai_question,
    safetyNote: row.ai_safety_note || null,
    reliefTips: parseJsonField(row.ai_relief_tips_json, []),
    recommendedExercises: exIds.map((id) => exMap.get(Number(id))).filter(Boolean),
    recommendedWorkouts: wIds.map((id) => wMap.get(Number(id))).filter(Boolean),
    modelUsed: row.model_used,
    createdAt: row.created_at,
  };
}

async function fetchCatalogMaps() {
  const [exRows] = await pool.query(
    `SELECT e.id, e.slug, e.name, e.primary_muscle, e.difficulty, e.is_jumping, e.is_recommended,
            e.equipment_required, e.equipment, e.anim_type, e.gif_url, b.slug AS focus_slug
     FROM exercises e
     JOIN body_focus_areas b ON b.id = e.focus_area_id`
  );
  const [wRows] = await pool.query(
    `SELECT w.id, w.slug, w.title, w.subtitle, w.difficulty, w.estimated_duration_sec,
            w.estimated_calories, b.slug AS focus_slug,
            (SELECT COUNT(*) FROM workout_exercises we WHERE we.workout_id = w.id) AS exercise_count
     FROM workouts w
     LEFT JOIN body_focus_areas b ON b.id = w.focus_area_id`
  );
  const exMap = new Map(exRows.map((e) => [Number(e.id), {
    id: Number(e.id),
    name: e.name,
    primaryMuscle: e.primary_muscle,
    difficulty: Number(e.difficulty),
    equipment: e.equipment || 'Body Weight',
    animType: e.anim_type || 'STRETCH_FLOOR',
    gifUrl: e.gif_url || null,
  }]));
  const wMap = new Map(wRows.map((w) => [Number(w.id), {
    id: Number(w.id),
    title: w.title,
    subtitle: w.subtitle || '',
    difficulty: Number(w.difficulty),
    durationMin: Math.max(5, Math.round(Number(w.estimated_duration_sec || 600) / 60)),
    exerciseCount: Number(w.exercise_count || 0),
  }]));
  return { exRows, wRows, exMap, wMap };
}

router.get(
  '/coach-checkin',
  asyncHandler(async (req, res) => {
    const localDate = typeof req.query.today === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(req.query.today)
      ? req.query.today
      : new Date().toISOString().slice(0, 10);
    const tzOffsetMin = Number.isFinite(Number(req.query.tzOffsetMin)) ? Number(req.query.tzOffsetMin) : 330;
    const hour = Number.isFinite(Number(req.query.hour))
      ? Math.max(0, Math.min(23, Number(req.query.hour)))
      : new Date(Date.now() + tzOffsetMin * 60_000).getUTCHours();
    const timeSlot = getTimeSlotFromHour(hour);

    const ctx = await loadUserCoachContext(req.user.id, localDate, tzOffsetMin);
    const { exRows, wRows, exMap, wMap } = await fetchCatalogMaps();
    const [[latestRow]] = await pool.query(
      `SELECT * FROM user_daily_checkins
       WHERE user_id = ? AND local_date = ?
       ORDER BY created_at DESC LIMIT 1`,
      [req.user.id, localDate]
    );

    const greetWord = getTimeGreetingWord(timeSlot);
    const b = ctx.breakdown;
    const defaultPrompt = {
      greeting: `${greetWord}, ${ctx.userName}!`,
      insight: b.morningCalories > 0 && (timeSlot === 'EVENING' || timeSlot === 'AFTERNOON' || timeSlot === 'NIGHT')
        ? `You burned ${b.morningCalories} kcal this morning (${b.morningWorkouts} workout${b.morningWorkouts === 1 ? '' : 's'}). Let's match your ${timeSlot.toLowerCase()} plan to how your body feels.`
        : b.totalTodayCalories > 0
          ? `Great effort today — ${b.totalTodayCalories} kcal burned across ${b.totalTodayMinutes} min.`
          : `Ready for your personalized ${timeSlot.toLowerCase()} check-in? Tell me how your body feels today.`,
      question: timeSlot === 'MORNING'
        ? 'How rested do your legs and back feel this morning?'
        : timeSlot === 'EVENING'
          ? (b.morningCalories > 0
              ? `After burning ${b.morningCalories} kcal this morning, do you feel fresh, heavy, or sore anywhere?`
              : 'How is your energy this evening? Any pain or stiffness?')
          : 'How is your energy right now — feeling strong, heavy, or sore anywhere?',
      quickChips: timeSlot === 'EVENING'
        ? ['Feeling heavy & leg pain', 'Stiff lower back', 'Tired / low energy', 'Feeling great!']
        : ['Feeling great!', 'Leg soreness', 'Lower back stiff', 'Low energy today'],
      modelUsed: 'rule-engine',
    };

    // Call Groq ONLY for fresh dynamic greeting/question personalized to this user's live calories
    const groqRes = await callGroqCheckin(
      'You are V/BUILD real-time AI fitness coach. Return STRICT JSON only: ' +
      '{"greeting":"short warm greeting naming user and time slot","insight":"1 sentence referencing exact calories burned morning/afternoon/evening today (or encouraging start if 0)","question":"1 short empathetic question asking how their body/energy/legs feel right now","quickChips":["4 short 2-4 word symptom reply buttons"]}.',
      {
        userName: ctx.userName,
        timeSlot,
        hour,
        morningCalories: b.morningCalories,
        afternoonCalories: b.afternoonCalories,
        eveningCalories: b.eveningCalories,
        totalTodayCalories: b.totalTodayCalories,
        todayWorkouts: b.sessionTitles,
        concerns: ctx.concerns,
        healthNotes: ctx.healthNotes,
        focusAreas: ctx.focusAreas,
        bmi: Number(ctx.bmi.toFixed(1)),
      }
    );

    const prompt = groqRes?.parsed
      ? {
          greeting: String(groqRes.parsed.greeting || defaultPrompt.greeting).slice(0, 120),
          insight: String(groqRes.parsed.insight || defaultPrompt.insight).slice(0, 260),
          question: String(groqRes.parsed.question || defaultPrompt.question).slice(0, 200),
          quickChips: Array.isArray(groqRes.parsed.quickChips) && groqRes.parsed.quickChips.length >= 2
            ? groqRes.parsed.quickChips.slice(0, 4).map(String)
            : defaultPrompt.quickChips,
          modelUsed: groqRes.modelUsed,
        }
      : defaultPrompt;

    res.json({
      timeSlot,
      localDate,
      todayBreakdown: b,
      prompt,
      latestCheckin: latestRow ? hydrateCheckinFromRow(latestRow, exMap, wMap) : null,
      healthNotes: ctx.healthNotes || null,
      suggestedWorkouts: selectReliefCandidates(exRows, wRows, ctx, '', ctx.concerns).workouts.slice(0, 3).map((w) => wMap.get(Number(w.id))).filter(Boolean),
    });
  })
);

router.post(
  '/coach-checkin',
  validateBody(checkinSchema),
  asyncHandler(async (req, res) => {
    const bReq = req.body;
    const tzOffsetMin = bReq.tzOffsetMin ?? 330;
    const localDate = bReq.localDate || new Date(Date.now() + tzOffsetMin * 60_000).toISOString().slice(0, 10);
    const hour = bReq.hour ?? new Date(Date.now() + tzOffsetMin * 60_000).getUTCHours();
    const timeSlot = getTimeSlotFromHour(hour);

    // Server-side 1-day Free trial & 1 AI check-in quota enforcement (unlimited for PRO)
    const ent = await getUserEntitlement(pool, req.user.id, localDate);
    if (ent.accessState === 'EXPIRED') {
      throw new AppError(403, 'TRIAL_EXPIRED', 'Your 1-day free trial has ended. Upgrade to PRO for unlimited AI coaching.', {
        upgradeRequired: true,
        entitlement: ent,
      });
    }
    if (!ent.isPro && ent.aiCheckinsRemaining !== null && ent.aiCheckinsRemaining <= 0) {
      throw new AppError(403, 'AI_QUOTA_REACHED', 'You used your 1 free AI check-in for Day 1. Upgrade to PRO for unlimited daily AI check-ins.', {
        upgradeRequired: true,
        entitlement: ent,
      });
    }

    const ctx = await loadUserCoachContext(req.user.id, localDate, tzOffsetMin);
    const { exRows, wRows, exMap, wMap } = await fetchCatalogMaps();
    const sel = selectReliefCandidates(exRows, wRows, ctx, bReq.feelingText, bReq.painAreas);

    const candidateEx = sel.exercises.map((e) => ({
      id: Number(e.id),
      name: e.name,
      muscle: e.primary_muscle,
      focus: e.focus_slug,
      diff: Number(e.difficulty),
    }));
    const candidateW = sel.workouts.map((w) => ({
      id: Number(w.id),
      title: w.title,
      focus: w.focus_slug,
      diff: Number(w.difficulty),
    }));

    const groqRes = await callGroqCheckin(
      'You are V/BUILD real-time AI health & fitness coach. The user just reported how they feel RIGHT NOW. ' +
      'Provide SAFE, empathetic, medically cautious relief guidance personalized ONLY to this user (never generic boilerplate). ' +
      'If they report pain/heaviness/fatigue (like leg pain or feeling heavy), NEVER recommend jumping, squats, lunges, or intense moves — prioritize gentle relief stretches, hydration, rest, and light mobility! ' +
      'Return STRICT JSON only: {"greeting":"short line naming user and time slot","summary":"2 warm sentences referencing their exact morning/evening calories burned today + their reported feeling/health notes","question":"1 gentle follow-up question","safetyNote":"brief caution if sharp/swelling pain else null","reliefTips":["3-4 crisp actionable recovery/exercise tips"],"recommendedExerciseIds":[up to 5 IDs ONLY from candidateExercises],"recommendedWorkoutIds":[up to 3 IDs ONLY from candidateWorkouts]}.',
      {
        userName: ctx.userName,
        gender: ctx.gender,
        bmi: Number(ctx.bmi.toFixed(1)),
        pushupLevel: ctx.pushupLevel,
        timeSlot,
        morningCalories: ctx.breakdown.morningCalories,
        afternoonCalories: ctx.breakdown.afternoonCalories,
        eveningCalories: ctx.breakdown.eveningCalories,
        totalTodayCalories: ctx.breakdown.totalTodayCalories,
        todaySessions: ctx.breakdown.sessionTitles,
        onboardingConcerns: ctx.concerns,
        profileHealthNotes: ctx.healthNotes,
        userFeelingReport: bReq.feelingText,
        painAreas: bReq.painAreas,
        candidateExercises: candidateEx,
        candidateWorkouts: candidateW,
      }
    );

    const validExIds = new Set(candidateEx.map((e) => e.id));
    const validWIds = new Set(candidateW.map((w) => w.id));
    const parsed = groqRes?.parsed || null;

    const recExIds = (Array.isArray(parsed?.recommendedExerciseIds) ? parsed.recommendedExerciseIds : [])
      .map(Number).filter((id) => validExIds.has(id)).slice(0, 5);
    const recWIds = (Array.isArray(parsed?.recommendedWorkoutIds) ? parsed.recommendedWorkoutIds : [])
      .map(Number).filter((id) => validWIds.has(id)).slice(0, 3);

    const finalExIds = recExIds.length ? recExIds : candidateEx.slice(0, 5).map((e) => e.id);
    const finalWIds = recWIds.length ? recWIds : candidateW.slice(0, 3).map((w) => w.id);

    const greeting = String(parsed?.greeting || `${getTimeGreetingWord(timeSlot)}, ${ctx.userName}`).slice(0, 255);
    const summary = String(
      parsed?.summary ||
      (sel.hasLegPain
        ? `You burned ${ctx.breakdown.totalTodayCalories} kcal today (${ctx.breakdown.morningCalories} kcal in the morning). Since your legs feel heavy or painful, skip jumping/squats and switch to gentle leg-relief stretching.`
        : `You burned ${ctx.breakdown.totalTodayCalories} kcal today. Here is a safe ${timeSlot.toLowerCase()} routine tailored to how you feel.`)
    ).trim();
    const question = String(parsed?.question || 'Does the discomfort ease after 5 minutes of gentle stretching and hydration?').slice(0, 255);
    const safetyNote = parsed?.safetyNote
      ? String(parsed.safetyNote).slice(0, 255)
      : sel.isTiredOrHeavy
        ? 'Stop immediately if pain feels sharp, radiates, or causes swelling — rest and consult a doctor if it persists.'
        : null;
    const reliefTips = Array.isArray(parsed?.reliefTips) && parsed.reliefTips.length
      ? parsed.reliefTips.map(String).slice(0, 5)
      : sel.hasLegPain
        ? ['Elevate your legs for 10–15 minutes to reduce heaviness.', 'Drink 400–500 ml water with light electrolytes.', 'Hold gentle calf & hamstring stretches 30 sec each side — no bouncing.', 'Avoid squats, lunges, and jumping today.']
        : ['Stay hydrated and breathe slowly between sets.', 'Keep movement smooth and pain-free.', 'Sleep 7–8 hours tonight to maximize recovery.'];
    const modelUsed = groqRes?.modelUsed || 'rule-engine';

    const checkinId = crypto.randomUUID();
    await pool.query(
      `INSERT INTO user_daily_checkins (
         id, user_id, local_date, time_slot, feeling_text, energy_level, pain_areas_json,
         calories_burned_today, morning_calories, afternoon_calories, evening_calories,
         ai_greeting, ai_summary, ai_question, ai_safety_note, ai_relief_tips_json,
         recommended_workout_ids_json, recommended_exercise_ids_json, model_used
       ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
      [
        checkinId,
        req.user.id,
        localDate,
        timeSlot,
        bReq.feelingText,
        bReq.energyLevel || null,
        JSON.stringify(bReq.painAreas || []),
        ctx.breakdown.totalTodayCalories,
        ctx.breakdown.morningCalories,
        ctx.breakdown.afternoonCalories,
        ctx.breakdown.eveningCalories,
        greeting,
        summary,
        question,
        safetyNote,
        JSON.stringify(reliefTips),
        JSON.stringify(finalWIds),
        JSON.stringify(finalExIds),
        modelUsed,
      ]
    );

    if (!ent.isPro) {
      await recordAiCheckinUsage(pool, req.user.id, localDate);
    }
    const updatedEnt = await getUserEntitlement(pool, req.user.id, localDate);

    res.status(201).json({
      checkin: {
        id: checkinId,
        localDate,
        timeSlot,
        feelingText: bReq.feelingText,
        painAreas: bReq.painAreas || [],
        caloriesBurnedToday: ctx.breakdown.totalTodayCalories,
        morningCalories: ctx.breakdown.morningCalories,
        afternoonCalories: ctx.breakdown.afternoonCalories,
        eveningCalories: ctx.breakdown.eveningCalories,
        greeting,
        summary,
        question,
        safetyNote,
        reliefTips,
        recommendedExercises: finalExIds.map((id) => exMap.get(id)).filter(Boolean),
        recommendedWorkouts: finalWIds.map((id) => wMap.get(id)).filter(Boolean),
        modelUsed,
      },
      todayBreakdown: ctx.breakdown,
      entitlement: updatedEnt,
    });
  })
);

module.exports = router;
