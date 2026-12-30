CREATE TABLE IF NOT EXISTS schema_migrations (
  version VARCHAR(64) NOT NULL,
  applied_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS content_versions (
  id TINYINT UNSIGNED NOT NULL,
  catalog_version INT UNSIGNED NOT NULL DEFAULT 1,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS users (
  id CHAR(36) NOT NULL,
  email VARCHAR(191) NULL,
  password_hash VARCHAR(255) NULL,
  auth_provider ENUM('GUEST','EMAIL') NOT NULL DEFAULT 'GUEST',
  display_name VARCHAR(100) NOT NULL DEFAULT 'Athlete',
  role ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at DATETIME(3) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS refresh_tokens (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id CHAR(36) NOT NULL,
  token_hash CHAR(64) NOT NULL,
  device_id VARCHAR(128) NULL,
  expires_at DATETIME(3) NOT NULL,
  revoked_at DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uq_refresh_tokens_hash (token_hash),
  KEY idx_refresh_tokens_user (user_id),
  CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_profiles (
  user_id CHAR(36) NOT NULL,
  goal ENUM('BUILD_MUSCLE','KEEP_FIT','LOSE_WEIGHT') NOT NULL DEFAULT 'KEEP_FIT',
  gender VARCHAR(24) NULL,
  focus_areas_json JSON NULL,
  experience_level ENUM('BEGINNER','INTERMEDIATE','ADVANCED') NOT NULL DEFAULT 'BEGINNER',
  pushup_capacity ENUM('LT_5','BETWEEN_5_15','BETWEEN_15_30','GT_30') NULL,
  height_cm DECIMAL(5,2) NOT NULL DEFAULT 170.00,
  current_weight_kg DECIMAL(5,2) NOT NULL DEFAULT 70.00,
  target_weight_kg DECIMAL(5,2) NULL,
  birth_year SMALLINT UNSIGNED NULL,
  onboarding_completed TINYINT(1) NOT NULL DEFAULT 0,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_settings (
  user_id CHAR(36) NOT NULL,
  unit_system ENUM('METRIC','IMPERIAL') NOT NULL DEFAULT 'METRIC',
  theme_mode ENUM('SYSTEM','LIGHT','DARK') NOT NULL DEFAULT 'SYSTEM',
  language_code VARCHAR(10) NOT NULL DEFAULT 'en',
  weekly_goal_days TINYINT UNSIGNED NOT NULL DEFAULT 4,
  default_rest_sec SMALLINT UNSIGNED NOT NULL DEFAULT 25,
  default_countdown_sec SMALLINT UNSIGNED NOT NULL DEFAULT 10,
  coach_voice_enabled TINYINT(1) NOT NULL DEFAULT 1,
  sound_effects_enabled TINYINT(1) NOT NULL DEFAULT 1,
  halfway_cue_enabled TINYINT(1) NOT NULL DEFAULT 1,
  tts_rate DECIMAL(3,2) NOT NULL DEFAULT 1.00,
  wifi_only_sync TINYINT(1) NOT NULL DEFAULT 0,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id),
  CONSTRAINT fk_user_settings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS body_focus_areas (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  slug VARCHAR(64) NOT NULL,
  name VARCHAR(80) NOT NULL,
  description VARCHAR(255) NULL,
  icon_url VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_body_focus_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exercises (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  slug VARCHAR(96) NOT NULL,
  name VARCHAR(120) NOT NULL,
  focus_area_id INT UNSIGNED NOT NULL,
  primary_muscle VARCHAR(64) NOT NULL,
  secondary_muscles JSON NULL,
  default_mode ENUM('TIME','REPS') NOT NULL DEFAULT 'REPS',
  default_value SMALLINT UNSIGNED NOT NULL DEFAULT 12,
  sec_per_rep DECIMAL(4,2) NOT NULL DEFAULT 2.80,
  met_value DECIMAL(4,2) NOT NULL DEFAULT 5.00,
  difficulty TINYINT UNSIGNED NOT NULL DEFAULT 1,
  equipment_required TINYINT(1) NOT NULL DEFAULT 0,
  is_unilateral TINYINT(1) NOT NULL DEFAULT 0,
  is_jumping TINYINT(1) NOT NULL DEFAULT 0,
  animation_url VARCHAR(255) NULL,
  thumbnail_url VARCHAR(255) NULL,
  video_url VARCHAR(255) NULL,
  tips TEXT NULL,
  common_mistakes TEXT NULL,
  breathing_guide VARCHAR(255) NULL,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uq_exercises_slug (slug),
  KEY idx_exercises_focus (focus_area_id),
  CONSTRAINT fk_exercises_focus FOREIGN KEY (focus_area_id) REFERENCES body_focus_areas (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exercise_instructions (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  exercise_id INT UNSIGNED NOT NULL,
  step_no TINYINT UNSIGNED NOT NULL,
  instruction_text TEXT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_exercise_step (exercise_id, step_no),
  CONSTRAINT fk_exercise_instructions_ex FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_categories (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  slug VARCHAR(64) NOT NULL,
  name VARCHAR(80) NOT NULL,
  section ENUM('HOME','DISCOVER') NOT NULL DEFAULT 'DISCOVER',
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_workout_categories_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workouts (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  slug VARCHAR(96) NOT NULL,
  title VARCHAR(120) NOT NULL,
  subtitle VARCHAR(255) NULL,
  focus_area_id INT UNSIGNED NULL,
  category_id INT UNSIGNED NULL,
  difficulty TINYINT UNSIGNED NOT NULL DEFAULT 1,
  estimated_duration_sec INT UNSIGNED NOT NULL DEFAULT 600,
  estimated_calories INT UNSIGNED NOT NULL DEFAULT 120,
  cover_image_url VARCHAR(255) NULL,
  is_featured TINYINT(1) NOT NULL DEFAULT 0,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uq_workouts_slug (slug),
  KEY idx_workouts_focus (focus_area_id),
  KEY idx_workouts_category (category_id),
  CONSTRAINT fk_workouts_focus FOREIGN KEY (focus_area_id) REFERENCES body_focus_areas (id) ON DELETE SET NULL,
  CONSTRAINT fk_workouts_category FOREIGN KEY (category_id) REFERENCES workout_categories (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_exercises (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  workout_id INT UNSIGNED NOT NULL,
  exercise_id INT UNSIGNED NOT NULL,
  order_index SMALLINT UNSIGNED NOT NULL,
  mode ENUM('TIME','REPS') NOT NULL DEFAULT 'REPS',
  target_value SMALLINT UNSIGNED NOT NULL,
  rest_after_sec SMALLINT UNSIGNED NOT NULL DEFAULT 25,
  PRIMARY KEY (id),
  UNIQUE KEY uq_workout_ex_order (workout_id, order_index),
  KEY idx_workout_ex_exercise (exercise_id),
  CONSTRAINT fk_workout_ex_workout FOREIGN KEY (workout_id) REFERENCES workouts (id) ON DELETE CASCADE,
  CONSTRAINT fk_workout_ex_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_plans (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  slug VARCHAR(96) NOT NULL,
  title VARCHAR(120) NOT NULL,
  description TEXT NULL,
  total_days SMALLINT UNSIGNED NOT NULL DEFAULT 28,
  difficulty TINYINT UNSIGNED NOT NULL DEFAULT 1,
  cover_image_url VARCHAR(255) NULL,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uq_workout_plans_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS plan_days (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  plan_id INT UNSIGNED NOT NULL,
  day_number SMALLINT UNSIGNED NOT NULL,
  week_number TINYINT UNSIGNED NOT NULL,
  workout_id INT UNSIGNED NULL,
  is_rest_day TINYINT(1) NOT NULL DEFAULT 0,
  title VARCHAR(100) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_plan_day (plan_id, day_number),
  KEY idx_plan_days_workout (workout_id),
  CONSTRAINT fk_plan_days_plan FOREIGN KEY (plan_id) REFERENCES workout_plans (id) ON DELETE CASCADE,
  CONSTRAINT fk_plan_days_workout FOREIGN KEY (workout_id) REFERENCES workouts (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_plan_enrollments (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  plan_id INT UNSIGNED NOT NULL,
  current_day SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  completed_days_json JSON NOT NULL,
  status ENUM('ACTIVE','COMPLETED','ABANDONED') NOT NULL DEFAULT 'ACTIVE',
  started_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  completed_at DATETIME(3) NULL,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_plan_enroll_user_status (user_id, status),
  KEY idx_plan_enroll_plan (plan_id),
  CONSTRAINT fk_plan_enroll_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_plan_enroll_plan FOREIGN KEY (plan_id) REFERENCES workout_plans (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS custom_workouts (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  title VARCHAR(120) NOT NULL,
  description VARCHAR(255) NULL,
  focus_area_id INT UNSIGNED NULL,
  estimated_duration_sec INT UNSIGNED NOT NULL DEFAULT 0,
  estimated_calories INT UNSIGNED NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at DATETIME(3) NULL,
  PRIMARY KEY (id),
  KEY idx_custom_workouts_user_updated (user_id, updated_at),
  CONSTRAINT fk_custom_workouts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_custom_workouts_focus FOREIGN KEY (focus_area_id) REFERENCES body_focus_areas (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS custom_workout_exercises (
  id CHAR(36) NOT NULL,
  custom_workout_id CHAR(36) NOT NULL,
  exercise_id INT UNSIGNED NOT NULL,
  order_index SMALLINT UNSIGNED NOT NULL,
  mode ENUM('TIME','REPS') NOT NULL DEFAULT 'REPS',
  target_value SMALLINT UNSIGNED NOT NULL,
  rest_after_sec SMALLINT UNSIGNED NOT NULL DEFAULT 25,
  PRIMARY KEY (id),
  UNIQUE KEY uq_custom_ex_order (custom_workout_id, order_index),
  KEY idx_custom_ex_exercise (exercise_id),
  CONSTRAINT fk_custom_ex_workout FOREIGN KEY (custom_workout_id) REFERENCES custom_workouts (id) ON DELETE CASCADE,
  CONSTRAINT fk_custom_ex_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_sessions (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  source_type ENUM('PRESET','PLAN_DAY','CUSTOM') NOT NULL,
  workout_id INT UNSIGNED NULL,
  plan_id INT UNSIGNED NULL,
  plan_day_number SMALLINT UNSIGNED NULL,
  custom_workout_id CHAR(36) NULL,
  workout_title_snapshot VARCHAR(120) NOT NULL,
  started_at DATETIME(3) NOT NULL,
  completed_at DATETIME(3) NOT NULL,
  local_date DATE NOT NULL,
  duration_sec INT UNSIGNED NOT NULL,
  calories_kcal DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  exercises_completed SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  exercises_total SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  difficulty_rating ENUM('TOO_EASY','JUST_RIGHT','TOO_HARD') NULL,
  status ENUM('COMPLETED','ABORTED') NOT NULL DEFAULT 'COMPLETED',
  quit_reason VARCHAR(64) NULL,
  client_mutation_id CHAR(36) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at DATETIME(3) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_sessions_client_mut (client_mutation_id),
  KEY idx_sessions_user_date (user_id, local_date),
  KEY idx_sessions_workout (workout_id),
  CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_sessions_workout FOREIGN KEY (workout_id) REFERENCES workouts (id) ON DELETE SET NULL,
  CONSTRAINT fk_sessions_plan FOREIGN KEY (plan_id) REFERENCES workout_plans (id) ON DELETE SET NULL,
  CONSTRAINT fk_sessions_custom FOREIGN KEY (custom_workout_id) REFERENCES custom_workouts (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_session_exercises (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  session_id CHAR(36) NOT NULL,
  exercise_id INT UNSIGNED NOT NULL,
  order_index SMALLINT UNSIGNED NOT NULL,
  mode ENUM('TIME','REPS') NOT NULL,
  target_value SMALLINT UNSIGNED NOT NULL,
  actual_value SMALLINT UNSIGNED NOT NULL,
  actual_duration_sec INT UNSIGNED NOT NULL DEFAULT 0,
  calories_kcal DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  skipped TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_session_ex_session (session_id),
  KEY idx_session_ex_exercise (exercise_id),
  CONSTRAINT fk_session_ex_session FOREIGN KEY (session_id) REFERENCES workout_sessions (id) ON DELETE CASCADE,
  CONSTRAINT fk_session_ex_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS weight_logs (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  weight_kg DECIMAL(5,2) NOT NULL,
  height_cm_snapshot DECIMAL(5,2) NOT NULL,
  bmi_value DECIMAL(4,2) NOT NULL,
  logged_date DATE NOT NULL,
  note VARCHAR(255) NULL,
  client_mutation_id CHAR(36) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at DATETIME(3) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_weight_client_mut (client_mutation_id),
  KEY idx_weight_user_date (user_id, logged_date),
  CONSTRAINT fk_weight_logs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS daily_activity_summary (
  user_id CHAR(36) NOT NULL,
  local_date DATE NOT NULL,
  workouts_count SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  total_duration_sec INT UNSIGNED NOT NULL DEFAULT 0,
  total_calories_kcal DECIMAL(7,2) NOT NULL DEFAULT 0.00,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id, local_date),
  CONSTRAINT fk_daily_summary_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS reminders (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  label VARCHAR(80) NOT NULL DEFAULT 'Workout Reminder',
  time_hhmm CHAR(5) NOT NULL,
  days_mask TINYINT UNSIGNED NOT NULL DEFAULT 127,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at DATETIME(3) NULL,
  PRIMARY KEY (id),
  KEY idx_reminders_user_updated (user_id, updated_at),
  CONSTRAINT fk_reminders_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS achievements (
  id INT UNSIGNED NOT NULL AUTO_INCREMENT,
  slug VARCHAR(64) NOT NULL,
  title VARCHAR(100) NOT NULL,
  description VARCHAR(255) NOT NULL,
  metric_type ENUM('WORKOUTS','STREAK','CALORIES','MINUTES','PLAN_COMPLETE') NOT NULL,
  threshold INT UNSIGNED NOT NULL,
  badge_icon_url VARCHAR(255) NULL,
  sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_achievements_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_achievements (
  user_id CHAR(36) NOT NULL,
  achievement_id INT UNSIGNED NOT NULL,
  unlocked_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id, achievement_id),
  CONSTRAINT fk_user_ach_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_user_ach_ach FOREIGN KEY (achievement_id) REFERENCES achievements (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sync_mutations (
  client_mutation_id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  entity_type VARCHAR(40) NOT NULL,
  entity_id VARCHAR(64) NULL,
  processed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (client_mutation_id),
  KEY idx_sync_mut_user (user_id, processed_at),
  CONSTRAINT fk_sync_mut_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
