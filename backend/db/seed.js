'use strict';

const { pool } = require('../src/config/db');
const {
  FOCUS_AREAS,
  WORKOUT_CATEGORIES,
  EXERCISES,
  WORKOUTS,
  PLANS,
  ACHIEVEMENTS,
} = require('./catalogData');

function computeWorkoutEstimates(workoutExercises, exerciseMap, refWeightKg = 70) {
  let durationSec = 0;
  let calories = 0;
  for (const [slug, mode, value, restSec] of workoutExercises) {
    const ex = exerciseMap.get(slug);
    if (!ex) {
      throw new Error(`Unknown exercise slug in workout seed: ${slug}`);
    }
    const activeSec = mode === 'TIME' ? value : value * ex.secPerRep;
    durationSec += activeSec + restSec;
    calories += ex.metValue * refWeightKg * (activeSec / 3600);
  }
  return {
    durationSec: Math.round(durationSec),
    calories: Math.max(10, Math.round(calories)),
  };
}

async function runSeed() {
  const conn = await pool.getConnection();
  try {
    await conn.beginTransaction();

    // 1. Focus areas
    const focusMap = new Map();
    for (const f of FOCUS_AREAS) {
      await conn.query(
        `INSERT INTO body_focus_areas (slug, name, description, icon_url, sort_order)
         VALUES (?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           name = VALUES(name),
           description = VALUES(description),
           icon_url = VALUES(icon_url),
           sort_order = VALUES(sort_order)`,
        [f.slug, f.name, f.description, `/media/focus/${f.slug}.svg`, f.sortOrder]
      );
      const [[row]] = await conn.query('SELECT id FROM body_focus_areas WHERE slug = ?', [f.slug]);
      focusMap.set(f.slug, row.id);
    }

    // 2. Categories
    const categoryMap = new Map();
    for (const c of WORKOUT_CATEGORIES) {
      await conn.query(
        `INSERT INTO workout_categories (slug, name, section, sort_order)
         VALUES (?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           name = VALUES(name),
           section = VALUES(section),
           sort_order = VALUES(sort_order)`,
        [c.slug, c.name, c.section, c.sortOrder]
      );
      const [[row]] = await conn.query('SELECT id FROM workout_categories WHERE slug = ?', [c.slug]);
      categoryMap.set(c.slug, row.id);
    }

    // 3. Exercises + instructions
    const exerciseMap = new Map();
    for (const ex of EXERCISES) {
      const focusAreaId = focusMap.get(ex.focusSlug);
      if (!focusAreaId) throw new Error(`Unknown focus slug: ${ex.focusSlug}`);

      await conn.query(
        `INSERT INTO exercises (
           slug, name, focus_area_id, primary_muscle, secondary_muscles,
           default_mode, default_value, sec_per_rep, met_value, difficulty,
           equipment_required, is_unilateral, is_jumping,
           animation_url, thumbnail_url, tips, common_mistakes, breathing_guide
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           name = VALUES(name),
           focus_area_id = VALUES(focus_area_id),
           primary_muscle = VALUES(primary_muscle),
           secondary_muscles = VALUES(secondary_muscles),
           default_mode = VALUES(default_mode),
           default_value = VALUES(default_value),
           sec_per_rep = VALUES(sec_per_rep),
           met_value = VALUES(met_value),
           difficulty = VALUES(difficulty),
           is_unilateral = VALUES(is_unilateral),
           is_jumping = VALUES(is_jumping),
           animation_url = VALUES(animation_url),
           thumbnail_url = VALUES(thumbnail_url),
           tips = VALUES(tips),
           common_mistakes = VALUES(common_mistakes),
           breathing_guide = VALUES(breathing_guide)`,
        [
          ex.slug,
          ex.name,
          focusAreaId,
          ex.primaryMuscle,
          JSON.stringify(ex.secondaryMuscles),
          ex.defaultMode,
          ex.defaultValue,
          ex.secPerRep,
          ex.metValue,
          ex.difficulty,
          ex.equipmentRequired,
          ex.isUnilateral,
          ex.isJumping,
          ex.animationUrl,
          ex.thumbnailUrl,
          ex.tips,
          ex.commonMistakes,
          ex.breathingGuide,
        ]
      );
      const [[row]] = await conn.query('SELECT id FROM exercises WHERE slug = ?', [ex.slug]);
      exerciseMap.set(ex.slug, { ...ex, id: row.id });

      await conn.query('DELETE FROM exercise_instructions WHERE exercise_id = ?', [row.id]);
      for (let i = 0; i < ex.steps.length; i += 1) {
        await conn.query(
          'INSERT INTO exercise_instructions (exercise_id, step_no, instruction_text) VALUES (?, ?, ?)',
          [row.id, i + 1, ex.steps[i]]
        );
      }
    }

    // 4. Workouts + ordered exercises
    const workoutMap = new Map();
    for (const w of WORKOUTS) {
      const est = computeWorkoutEstimates(w.exercises, exerciseMap);
      const focusAreaId = focusMap.get(w.focusSlug) || null;
      const categoryId = categoryMap.get(w.categorySlug) || null;

      await conn.query(
        `INSERT INTO workouts (
           slug, title, subtitle, focus_area_id, category_id, difficulty,
           estimated_duration_sec, estimated_calories, cover_image_url, is_featured, sort_order
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           title = VALUES(title),
           subtitle = VALUES(subtitle),
           focus_area_id = VALUES(focus_area_id),
           category_id = VALUES(category_id),
           difficulty = VALUES(difficulty),
           estimated_duration_sec = VALUES(estimated_duration_sec),
           estimated_calories = VALUES(estimated_calories),
           cover_image_url = VALUES(cover_image_url),
           is_featured = VALUES(is_featured),
           sort_order = VALUES(sort_order)`,
        [
          w.slug,
          w.title,
          w.subtitle,
          focusAreaId,
          categoryId,
          w.difficulty,
          est.durationSec,
          est.calories,
          `/media/workouts/${w.slug}.svg`,
          w.featured,
          w.sortOrder,
        ]
      );

      const [[row]] = await conn.query('SELECT id FROM workouts WHERE slug = ?', [w.slug]);
      workoutMap.set(w.slug, row.id);

      await conn.query('DELETE FROM workout_exercises WHERE workout_id = ?', [row.id]);
      for (let i = 0; i < w.exercises.length; i += 1) {
        const [exSlug, mode, targetVal, restAfterSec] = w.exercises[i];
        const ex = exerciseMap.get(exSlug);
        await conn.query(
          `INSERT INTO workout_exercises (workout_id, exercise_id, order_index, mode, target_value, rest_after_sec)
           VALUES (?, ?, ?, ?, ?, ?)`,
          [row.id, ex.id, i, mode, targetVal, restAfterSec]
        );
      }
    }

    // 5. Plans + 28 plan days each
    for (const p of PLANS) {
      await conn.query(
        `INSERT INTO workout_plans (slug, title, description, total_days, difficulty, cover_image_url)
         VALUES (?, ?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           title = VALUES(title),
           description = VALUES(description),
           total_days = VALUES(total_days),
           difficulty = VALUES(difficulty),
           cover_image_url = VALUES(cover_image_url)`,
        [p.slug, p.title, p.description, p.totalDays, p.difficulty, p.coverImageUrl]
      );
      const [[planRow]] = await conn.query('SELECT id FROM workout_plans WHERE slug = ?', [p.slug]);

      let dayNumber = 1;
      for (let wIdx = 0; wIdx < p.weeklyPattern.length; wIdx += 1) {
        const week = p.weeklyPattern[wIdx];
        for (const workoutSlug of week) {
          const isRest = workoutSlug === null ? 1 : 0;
          const workoutId = isRest ? null : workoutMap.get(workoutSlug);
          if (!isRest && !workoutId) {
            throw new Error(`Unknown workout slug in plan ${p.slug}: ${workoutSlug}`);
          }
          const title = isRest ? `Day ${dayNumber} — Active Recovery` : `Day ${dayNumber}`;
          await conn.query(
            `INSERT INTO plan_days (plan_id, day_number, week_number, workout_id, is_rest_day, title)
             VALUES (?, ?, ?, ?, ?, ?)
             ON DUPLICATE KEY UPDATE
               week_number = VALUES(week_number),
               workout_id = VALUES(workout_id),
               is_rest_day = VALUES(is_rest_day),
               title = VALUES(title)`,
            [planRow.id, dayNumber, wIdx + 1, workoutId, isRest, title]
          );
          dayNumber += 1;
        }
      }
    }

    // 6. Achievements
    for (const a of ACHIEVEMENTS) {
      await conn.query(
        `INSERT INTO achievements (slug, title, description, metric_type, threshold, badge_icon_url, sort_order)
         VALUES (?, ?, ?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           title = VALUES(title),
           description = VALUES(description),
           metric_type = VALUES(metric_type),
           threshold = VALUES(threshold),
           badge_icon_url = VALUES(badge_icon_url),
           sort_order = VALUES(sort_order)`,
        [a.slug, a.title, a.description, a.metricType, a.threshold, `/media/badges/${a.slug}.svg`, a.sortOrder]
      );
    }

    // 7. Bump content version row
    await conn.query(
      `INSERT INTO content_versions (id, catalog_version) VALUES (1, 1)
       ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP(3)`
    );

    await conn.commit();
    console.log(
      `[seed] Done: ${FOCUS_AREAS.length} focus areas, ${WORKOUT_CATEGORIES.length} categories, ` +
        `${EXERCISES.length} exercises, ${WORKOUTS.length} workouts, ${PLANS.length} plans, ${ACHIEVEMENTS.length} achievements.`
    );
  } catch (err) {
    await conn.rollback();
    throw err;
  } finally {
    conn.release();
    await pool.end();
  }
}

if (require.main === module) {
  runSeed().catch((err) => {
    console.error('[seed] Failed:', err.message);
    process.exit(1);
  });
}

module.exports = { runSeed };
