ALTER TABLE users
  ADD COLUMN plan_tier ENUM('FREE','PRO') NOT NULL DEFAULT 'FREE' AFTER role,
  ADD COLUMN trial_started_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) AFTER plan_tier,
  ADD COLUMN pro_expires_at DATETIME(3) NULL AFTER trial_started_at;

CREATE TABLE IF NOT EXISTS subscription_orders (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  plan_code ENUM('PRO_MONTHLY','PRO_YEARLY') NOT NULL,
  amount_minor INT UNSIGNED NOT NULL,
  currency CHAR(3) NOT NULL DEFAULT 'INR',
  provider VARCHAR(32) NOT NULL DEFAULT 'SANDBOX',
  provider_ref VARCHAR(128) NULL,
  status ENUM('PENDING','PAID','FAILED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  period_start DATETIME(3) NULL,
  period_end DATETIME(3) NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_sub_orders_user (user_id, created_at),
  CONSTRAINT fk_sub_orders_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_workout_reminders (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  time_slot ENUM('MORNING','AFTERNOON','EVENING') NOT NULL,
  time_hhmm CHAR(5) NOT NULL,
  enabled TINYINT(1) NOT NULL DEFAULT 1,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uq_user_workout_slot (user_id, time_slot),
  CONSTRAINT fk_uwr_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ai_usage_daily (
  user_id CHAR(36) NOT NULL,
  local_date DATE NOT NULL,
  checkins_count SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id, local_date),
  CONSTRAINT fk_ai_usage_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS alert_dispatch_daily (
  user_id CHAR(36) NOT NULL,
  local_date DATE NOT NULL,
  alerts_sent SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id, local_date),
  CONSTRAINT fk_alert_disp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS walking_sessions (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  local_date DATE NOT NULL,
  start_lat DECIMAL(10,7) NULL,
  start_lng DECIMAL(10,7) NULL,
  end_lat DECIMAL(10,7) NULL,
  end_lng DECIMAL(10,7) NULL,
  route_json JSON NULL,
  distance_m DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  duration_sec INT UNSIGNED NOT NULL DEFAULT 0,
  calories_kcal DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  steps INT UNSIGNED NOT NULL DEFAULT 0,
  avg_speed_kmh DECIMAL(5,2) NOT NULL DEFAULT 0.00,
  slowdown_alerts_count SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  started_at DATETIME(3) NOT NULL,
  completed_at DATETIME(3) NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_walk_user_date (user_id, local_date, completed_at),
  CONSTRAINT fk_walk_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_motivation_tracks (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  title VARCHAR(120) NOT NULL,
  file_url VARCHAR(500) NOT NULL,
  file_size_bytes INT UNSIGNED NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_tracks_user (user_id, created_at),
  CONSTRAINT fk_tracks_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS camera_exercise_sessions (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  local_date DATE NOT NULL,
  exercise_name VARCHAR(120) NOT NULL,
  reps_completed SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  form_score_pct TINYINT UNSIGNED NOT NULL DEFAULT 0,
  pause_count SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  last_feeling_text VARCHAR(255) NULL,
  ai_decision ENUM('RESUME','SWITCH_TO_RELIEF','STOP_FOR_TODAY','COMPLETED') NOT NULL DEFAULT 'COMPLETED',
  duration_sec INT UNSIGNED NOT NULL DEFAULT 0,
  calories_kcal DECIMAL(8,2) NOT NULL DEFAULT 0.00,
  started_at DATETIME(3) NOT NULL,
  completed_at DATETIME(3) NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_cam_user_date (user_id, local_date, completed_at),
  CONSTRAINT fk_cam_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
