#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR/backend"

echo "[db-reset] Running migrations and seeds against XAMPP MySQL (port 3306)..."
npm run db:migrate
npm run db:seed
echo "[db-reset] Complete."
