'use strict';

function computeBmi(weightKg, heightCm) {
  const heightM = Number(heightCm) / 100;
  if (!Number.isFinite(heightM) || heightM <= 0) return 0;
  return Number((Number(weightKg) / (heightM * heightM)).toFixed(2));
}

function bmiCategory(bmi) {
  if (bmi < 18.5) return 'UNDERWEIGHT';
  if (bmi < 25.0) return 'NORMAL';
  if (bmi < 30.0) return 'OVERWEIGHT';
  return 'OBESE';
}

function parseIsoDate(dateStr) {
  const [y, m, d] = dateStr.split('-').map(Number);
  return Date.UTC(y, m - 1, d);
}

function toIsoDate(ms) {
  return new Date(ms).toISOString().slice(0, 10);
}

/**
 * Computes current and best active-day streaks from sorted or unsorted YYYY-MM-DD strings.
 * Current streak stays alive if the latest active day is today or yesterday (referenceDateStr).
 */
function computeStreak(activeDateStrings, referenceDateStr = toIsoDate(Date.now())) {
  const unique = Array.from(new Set(activeDateStrings.filter(Boolean))).sort();
  if (unique.length === 0) {
    return { currentStreak: 0, bestStreak: 0 };
  }

  const DAY_MS = 86_400_000;
  let best = 1;
  let run = 1;
  for (let i = 1; i < unique.length; i += 1) {
    const diff = Math.round((parseIsoDate(unique[i]) - parseIsoDate(unique[i - 1])) / DAY_MS);
    if (diff === 1) {
      run += 1;
      if (run > best) best = run;
    } else if (diff > 1) {
      run = 1;
    }
  }

  const refMs = parseIsoDate(referenceDateStr);
  const latestMs = parseIsoDate(unique[unique.length - 1]);
  const gapToRef = Math.round((refMs - latestMs) / DAY_MS);

  let current = 0;
  if (gapToRef <= 1) {
    current = 1;
    for (let i = unique.length - 1; i > 0; i -= 1) {
      const diff = Math.round((parseIsoDate(unique[i]) - parseIsoDate(unique[i - 1])) / DAY_MS);
      if (diff === 1) {
        current += 1;
      } else {
        break;
      }
    }
  }

  return { currentStreak: current, bestStreak: best };
}

function parseJsonField(val, fallback) {
  if (val === null || val === undefined) return fallback;
  if (typeof val === 'object') return val;
  try {
    return JSON.parse(val);
  } catch {
    return fallback;
  }
}

function computeExerciseCalories(metValue, weightKg, durationSec) {
  const kcal = Number(metValue) * Number(weightKg) * (Number(durationSec) / 3600);
  return Number(Math.max(0, kcal).toFixed(2));
}

module.exports = {
  computeBmi,
  bmiCategory,
  computeStreak,
  toIsoDate,
  parseJsonField,
  computeExerciseCalories,
};
