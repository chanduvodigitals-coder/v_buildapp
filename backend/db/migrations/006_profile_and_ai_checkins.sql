ALTER TABLE users
  ADD COLUMN avatar_url VARCHAR(500) NULL AFTER display_name;

ALTER TABLE user_profiles
  ADD COLUMN phone VARCHAR(32) NULL AFTER gender,
  ADD COLUMN address VARCHAR(255) NULL AFTER phone,
  ADD COLUMN bio VARCHAR(255) NULL AFTER address,
  ADD COLUMN health_notes TEXT NULL AFTER bio;

CREATE TABLE IF NOT EXISTS user_daily_checkins (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  local_date DATE NOT NULL,
  time_slot ENUM('MORNING','AFTERNOON','EVENING','NIGHT') NOT NULL DEFAULT 'MORNING',
  feeling_text TEXT NOT NULL,
  energy_level TINYINT UNSIGNED NULL,
  pain_areas_json JSON NULL,
  calories_burned_today DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  morning_calories DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  afternoon_calories DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  evening_calories DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  ai_greeting VARCHAR(255) NOT NULL,
  ai_summary TEXT NOT NULL,
  ai_question VARCHAR(255) NOT NULL,
  ai_safety_note VARCHAR(255) NULL,
  ai_relief_tips_json JSON NOT NULL,
  recommended_workout_ids_json JSON NOT NULL,
  recommended_exercise_ids_json JSON NOT NULL,
  model_used VARCHAR(80) NOT NULL DEFAULT 'rule-engine',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_checkins_user_date (user_id, local_date, created_at),
  CONSTRAINT fk_checkins_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
