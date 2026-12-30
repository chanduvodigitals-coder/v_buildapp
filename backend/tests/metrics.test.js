'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const { computeBmi, bmiCategory, computeStreak, computeExerciseCalories } = require('../src/utils/metrics');

test('computeBmi and bmiCategory cover all ranges', () => {
  assert.equal(computeBmi(52, 175), 16.98);
  assert.equal(bmiCategory(16.98), 'UNDERWEIGHT');

  assert.equal(computeBmi(70, 175), 22.86);
  assert.equal(bmiCategory(22.86), 'NORMAL');

  assert.equal(computeBmi(82, 175), 26.78);
  assert.equal(bmiCategory(26.78), 'OVERWEIGHT');

  assert.equal(computeBmi(100, 175), 32.65);
  assert.equal(bmiCategory(32.65), 'OBESE');
});

test('computeStreak handles consecutive days, duplicates, gaps, and yesterday continuation', () => {
  assert.deepEqual(computeStreak([], '2026-12-24'), { currentStreak: 0, bestStreak: 0 });
  assert.deepEqual(
    computeStreak(['2026-12-20', '2026-12-21', '2026-12-21', '2026-12-22', '2026-12-24'], '2026-12-24'),
    { currentStreak: 1, bestStreak: 3 }
  );
  assert.deepEqual(
    computeStreak(['2026-12-21', '2026-12-22', '2026-12-23'], '2026-12-24'),
    { currentStreak: 3, bestStreak: 3 }
  );
  assert.deepEqual(
    computeStreak(['2026-12-20', '2026-12-21'], '2026-12-24'),
    { currentStreak: 0, bestStreak: 2 }
  );
});

test('computeExerciseCalories follows MET formula', () => {
  // 8.0 MET * 70 kg * (30 / 3600) = 4.666... -> 4.67 kcal
  assert.equal(computeExerciseCalories(8.0, 70, 30), 4.67);
  assert.equal(computeExerciseCalories(6.0, 70, 600), 70.0);
});
