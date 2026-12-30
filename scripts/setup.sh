#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR/backend"

if [ ! -f ".env" ]; then
  cp ".env.example" ".env"
  ACCESS_SECRET="$(node -e "console.log(require('crypto').randomBytes(48).toString('hex'))")"
  REFRESH_SECRET="$(node -e "console.log(require('crypto').randomBytes(48).toString('hex'))")"
  node -e "
    const fs = require('fs');
    let txt = fs.readFileSync('.env', 'utf8');
    txt = txt.replace(/JWT_ACCESS_SECRET=.*/, 'JWT_ACCESS_SECRET=${ACCESS_SECRET}');
    txt = txt.replace(/JWT_REFRESH_SECRET=.*/, 'JWT_REFRESH_SECRET=${REFRESH_SECRET}');
    fs.writeFileSync('.env', txt);
  "
  echo "[setup] Created backend/.env with random JWT secrets."
fi

npm install
npm run media:generate
echo "[setup] Backend ready. Start MySQL in XAMPP (port 3306), then run scripts/db-reset.sh"
