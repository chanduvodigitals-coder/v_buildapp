'use strict';

const fs = require('fs');
const path = require('path');
const { pool } = require('../src/config/db');

const FULL_JSON = path.join(__dirname, 'full_app_catalog.json');

function levelToDiff(level) {
  const s = String(level || '').toLowerCase();
  if (s.includes('adv')) return 3;
  if (s.includes('inter')) return 2;
  return 1;
}

async function seedFullCatalog() {
  const data = JSON.parse(fs.readFileSync(FULL_JSON, 'utf8'));
  const conn = await pool.getConnection();
  try {
    await conn.beginTransaction();

    // 1. Ensure extra focus areas exist (e.g. forearm)
    for (const f of data.focusAreas || []) {
      await conn.query(
        `INSERT INTO body_focus_areas (slug, name, description, icon_url, sort_order)
         VALUES (?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           name = VALUES(name),
           description = VALUES(description),
           sort_order = VALUES(sort_order)`,
        [f.slug, f.name, f.description, `/media/focus/${f.slug}.svg`, f.sortOrder]
      );
    }

    const [focusRows] = await conn.query('SELECT id, slug FROM body_focus_areas');
    const focusMap = new Map(focusRows.map((r) => [r.slug, r.id]));

    const [catRows] = await conn.query('SELECT id, slug FROM workout_categories');
    const catMap = new Map(catRows.map((r) => [r.slug, r.id]));

    // 2. Upsert all 500 exercises + instructions
    const exerciseIdBySlug = new Map();
    let exCount = 0;
    for (const ex of data.exercises) {
      const focusAreaId = focusMap.get(ex.focusSlug) || focusMap.get('full-body');
      if (!focusAreaId) throw new Error(`Missing focus area for ${ex.slug}: ${ex.focusSlug}`);

      await conn.query(
        `INSERT INTO exercises (
           slug, name, focus_area_id, primary_muscle, secondary_muscles,
           default_mode, default_value, sec_per_rep, met_value, difficulty,
           equipment_required, equipment, anim_type, is_unilateral, is_jumping, is_recommended,
           animation_url, thumbnail_url, gif_url, tips, common_mistakes, breathing_guide
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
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
           equipment_required = VALUES(equipment_required),
           equipment = VALUES(equipment),
           anim_type = VALUES(anim_type),
           is_unilateral = VALUES(is_unilateral),
           is_jumping = VALUES(is_jumping),
           is_recommended = VALUES(is_recommended),
           animation_url = VALUES(animation_url),
           thumbnail_url = VALUES(thumbnail_url),
           gif_url = VALUES(gif_url),
           tips = VALUES(tips),
           common_mistakes = VALUES(common_mistakes),
           breathing_guide = VALUES(breathing_guide)`,
        [
          ex.slug,
          ex.name.slice(0, 120),
          focusAreaId,
          String(ex.primaryMuscle || 'Full Body').slice(0, 64),
          JSON.stringify(ex.secondaryMuscles || []),
          ex.defaultMode === 'TIME' ? 'TIME' : 'REPS',
          ex.defaultValue || 10,
          ex.secPerRep || 2.5,
          ex.metValue || 4.0,
          ex.difficulty || 1,
          ex.equipmentRequired ? 1 : 0,
          String(ex.equipment || 'Body Weight').slice(0, 48),
          String(ex.animType || 'ARM_CIRCLE').slice(0, 40),
          ex.isUnilateral ? 1 : 0,
          ex.isJumping ? 1 : 0,
          ex.isRecommended ? 1 : 0,
          ex.animationUrl ? String(ex.animationUrl).slice(0, 255) : null,
          ex.thumbnailUrl ? String(ex.thumbnailUrl).slice(0, 255) : null,
          ex.gifUrl ? String(ex.gifUrl).slice(0, 512) : null,
          ex.tips || null,
          ex.commonMistakes || null,
          ex.breathingGuide ? String(ex.breathingGuide).slice(0, 255) : null,
        ]
      );

      const [[row]] = await conn.query('SELECT id FROM exercises WHERE slug = ?', [ex.slug]);
      exerciseIdBySlug.set(ex.slug, row.id);

      await conn.query('DELETE FROM exercise_instructions WHERE exercise_id = ?', [row.id]);
      const steps = Array.isArray(ex.steps) && ex.steps.length ? ex.steps : [ex.tips || ex.name];
      for (let i = 0; i < steps.length; i += 1) {
        await conn.query(
          'INSERT INTO exercise_instructions (exercise_id, step_no, instruction_text) VALUES (?, ?, ?)',
          [row.id, i + 1, steps[i]]
        );
      }
      exCount += 1;
    }

    // 3. Upsert all app workouts + ordered workout_exercises
    const workoutIdByAppId = new Map();
    const workoutIdBySlug = new Map();
    let workoutCount = 0;
    let weCount = 0;

    for (const w of data.workouts || []) {
      const focusAreaId = focusMap.get(w.focusSlug) || null;
      const cats = w.categories || [];
      let catSlug = 'home-focus';
      if (cats.includes('stretch')) catSlug = 'warmup-stretch';
      else if (cats.includes('hiit') || cats.includes('burn_fat')) catSlug = 'fat-burn';
      else if (cats.includes('fast')) catSlug = 'quick-7min';
      else if (cats.includes('picks')) catSlug = 'picks-for-you';
      const categoryId = catMap.get(catSlug) || null;
      const featured = cats.includes('picks') || cats.includes('challenge') ? 1 : 0;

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
           cover_image_url = VALUES(cover_image_url),
           is_featured = VALUES(is_featured),
           sort_order = VALUES(sort_order)`,
        [
          w.slug.slice(0, 96),
          w.title.slice(0, 120),
          (w.subtitle || '').slice(0, 255),
          focusAreaId,
          categoryId,
          w.difficulty || 1,
          w.durationSec || 600,
          Math.max(40, Math.round((w.durationSec || 600) * 0.14)),
          w.imageKey ? `/media/workouts/${w.imageKey}.jpg` : `/media/workouts/${w.slug}.svg`,
          featured,
          w.sortOrder || 100,
        ]
      );

      const [[wRow]] = await conn.query('SELECT id FROM workouts WHERE slug = ?', [w.slug.slice(0, 96)]);
      workoutIdByAppId.set(w.appId, wRow.id);
      workoutIdBySlug.set(w.slug, wRow.id);

      const validItems = (w.items || []).filter((it) => exerciseIdBySlug.has(it.slug));
      if (validItems.length > 0) {
        await conn.query('DELETE FROM workout_exercises WHERE workout_id = ?', [wRow.id]);
        for (let i = 0; i < validItems.length; i += 1) {
          const it = validItems[i];
          await conn.query(
            `INSERT INTO workout_exercises (workout_id, exercise_id, order_index, mode, target_value, rest_after_sec)
             VALUES (?, ?, ?, ?, ?, ?)`,
            [wRow.id, exerciseIdBySlug.get(it.slug), i, it.mode === 'TIME' ? 'TIME' : 'REPS', it.value, it.restSec || 25]
          );
          weCount += 1;
        }
      }
      workoutCount += 1;
    }

    // 4. Upsert all app challenge plans + plan days
    let planCount = 0;
    for (const c of data.challenges || []) {
      const totalDays = c.totalDays || 28;
      const diff = levelToDiff(c.level);
      await conn.query(
        `INSERT INTO workout_plans (slug, title, description, total_days, difficulty, cover_image_url)
         VALUES (?, ?, ?, ?, ?, ?)
         ON DUPLICATE KEY UPDATE
           title = VALUES(title),
           description = VALUES(description),
           total_days = VALUES(total_days),
           difficulty = VALUES(difficulty),
           cover_image_url = VALUES(cover_image_url)`,
        [
          c.slug.slice(0, 96),
          c.title.slice(0, 120),
          c.description || '',
          totalDays,
          diff,
          c.imageKey ? `/media/plans/${c.imageKey}.jpg` : null,
        ]
      );
      const [[pRow]] = await conn.query('SELECT id FROM workout_plans WHERE slug = ?', [c.slug.slice(0, 96)]);
      const linkedWorkoutId = workoutIdByAppId.get(c.linkedWorkoutAppId) || null;
      for (let d = 1; d <= totalDays; d += 1) {
        const isRest = d % 7 === 0 ? 1 : 0;
        await conn.query(
          `INSERT INTO plan_days (plan_id, day_number, week_number, workout_id, is_rest_day, title)
           VALUES (?, ?, ?, ?, ?, ?)
           ON DUPLICATE KEY UPDATE
             week_number = VALUES(week_number),
             workout_id = VALUES(workout_id),
             is_rest_day = VALUES(is_rest_day),
             title = VALUES(title)`,
          [
            pRow.id,
            d,
            Math.ceil(d / 7),
            isRest ? null : linkedWorkoutId,
            isRest,
            isRest ? `Day ${d} — Active Recovery` : `Day ${d}`,
          ]
        );
      }
      planCount += 1;
    }

    // 5. Bump catalog_version so clients re-sync cleanly
    await conn.query(
      `INSERT INTO content_versions (id, catalog_version) VALUES (1, 2)
       ON DUPLICATE KEY UPDATE catalog_version = GREATEST(catalog_version, 2), updated_at = CURRENT_TIMESTAMP(3)`
    );

    await conn.commit();
    console.log(`[seed_full_500] Success: ${exCount} exercises upserted, ${workoutCount} workouts (${weCount} mappings), ${planCount} challenge plans.`);
  } catch (err) {
    await conn.rollback();
    throw err;
  } finally {
    conn.release();
    await pool.end();
  }
}

if (require.main === module) {
  seedFullCatalog().catch((err) => {
    console.error('[seed_full_500] Failed:', err.message);
    process.exit(1);
  });
}

module.exports = { seedFullCatalog };
