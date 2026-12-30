# Home Workout (No Equipment) — Full-Stack Clone

Clean-room bodyweight fitness app built with:
- **Android Client (`android/`)**: Native **Kotlin** (Jetpack Compose Material 3, Navigation Compose, Hilt, Room, Retrofit, WorkManager) + **Java** core engines (`WorkoutPlayerEngine`, `CoachAudioManager`, `FitnessMetricsCalculator`, `ReminderScheduler`, `ConflictResolver`).
- **Backend API (`backend/`)**: **Node.js (JavaScript)** Express REST API (`/api/v1`) with JWT auth (guest-first + seamless email upgrade), Zod validation, `mysql2/promise`, rate limiting, Helmet, Pino logs, and Swagger UI (`/api/docs`).
- **Database**: **XAMPP MySQL** on `127.0.0.1:3306` (`homeworkout_db`, 25 InnoDB `utf8mb4_unicode_ci` tables, idempotent migrations & seed catalog).
- **Automation (`scripts/`)**: Shell (`.sh`) + Windows PowerShell (`dev.ps1`, using `npm.cmd` because `npm.ps1` is blocked by execution policy).

> **Note:** The APK originally placed in this folder (`uptodown-homeworkout.homeworkouts.noequipment.apk`) is the **Uptodown App Store** wrapper (`com.uptodown` v7.50), not `homeworkout.homeworkouts.noequipment`. This codebase provides the clean-room architecture and original SVG media assets ready to be visually calibrated once the actual target APK or reference screenshots are supplied.

## Quick Start — Backend + XAMPP MySQL (Port 3306)

1. Start **MySQL** in the XAMPP Control Panel (default port `3306`). If `db-reset` reports `Access denied for user 'root'@'localhost'`, set `DB_PASSWORD` in `backend/.env` to your XAMPP MySQL root password (default XAMPP password is `root`).
2. Bootstrap dependencies, `.env` secrets, and original SVG media:
   - Windows PowerShell: `.\scripts\dev.ps1 -Task setup`
   - Git Bash / Linux: `./scripts/setup.sh`
3. Create database, run migrations, and seed ~78 exercises / 25 workouts / 2×28-day plans / 12 achievements:
   - Windows PowerShell: `.\scripts\dev.ps1 -Task db-reset`
   - Git Bash / Linux: `./scripts/db-reset.sh`
4. Run the API server:
   - `.\scripts\dev.ps1 -Task dev` (listens on `http://localhost:4000`)
   - Interactive OpenAPI docs: `http://localhost:4000/api/docs`
   - Android Emulator API URL: `http://10.0.2.2:4000/api/v1`
5. Run automated tests:
   - `.\scripts\dev.ps1 -Task test`

## Quick Start — Android Client

Install **Android Studio** (includes JDK 17+, Gradle, and Android SDK API 35/36), then open `d:\Downloads\v_build12\android`:
- Emulator connects to `http://10.0.2.2:4000/api/v1` (configured in `android/app/build.gradle.kts`).
- For a physical device, change `API_BASE_URL` to `http://<YOUR-LAN-IP>:4000/api/v1`.

## Deploy Backend + MySQL on Railway

1. In Railway, click **New Project → Deploy from GitHub repo** and pick `chanduvodigitals-coder/v_buildapp`.
2. In the backend service **Settings**, set **Root Directory** to `backend`.
   - `backend/railway.json` automatically runs `npm run start:railway` (all 7 SQL migrations + 500-exercise idempotent seed + Express API) and uses `/api/v1/health` as healthcheck.
3. Click **+ New → Database → Add MySQL** in the same Railway project.
4. In the backend service **Variables**, add:
   - `NODE_ENV=production`
   - `CORS_ORIGIN=*`
   - `JWT_ACCESS_SECRET` (random 32+ char secret)
   - `JWT_REFRESH_SECRET` (different random 32+ char secret)
   - `GROQ_API_KEY` (your API key)
   - `GROQ_MODEL=openai/gpt-oss-120b`
   - MySQL connection variables from the Railway MySQL service: `MYSQL_URL=${{MySQL.MYSQL_URL}}` (or `MYSQLHOST`, `MYSQLPORT`, `MYSQLUSER`, `MYSQLPASSWORD`, `MYSQLDATABASE`).
5. Click **Generate Domain** in the backend service **Settings → Networking**.
6. Update `API_BASE_URL` and `MEDIA_BASE_URL` in `android/app/build.gradle.kts` to your Railway HTTPS domain and rebuild the APK.

# v_buildapp
