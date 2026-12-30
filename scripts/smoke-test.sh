#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${1:-http://localhost:4000/api/v1}"
echo "[smoke] Probing $BASE_URL/health ..."
curl -fsS "$BASE_URL/health"
echo ""
echo "[smoke] Probing catalog sync ..."
curl -fsS "$BASE_URL/catalog/sync?sinceVersion=0" | node -e "
  const data = JSON.parse(require('fs').readFileSync(0,'utf8'));
  console.log({
    catalogVersion: data.catalogVersion,
    focusAreas: data.focusAreas.length,
    exercises: data.exercises.length,
    workouts: data.workouts.length,
    plans: data.plans.length,
    achievements: data.achievements.length
  });
"
echo "[smoke] OK"
