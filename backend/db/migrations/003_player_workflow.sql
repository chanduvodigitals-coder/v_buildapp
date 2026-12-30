CREATE TABLE IF NOT EXISTS exercise_feedback (
  user_id CHAR(36) NOT NULL,
  exercise_id INT UNSIGNED NOT NULL,
  reaction ENUM('LIKE','DISLIKE') NOT NULL,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id, exercise_id),
  KEY idx_ex_feedback_exercise (exercise_id),
  CONSTRAINT fk_ex_feedback_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_ex_feedback_exercise FOREIGN KEY (exercise_id) REFERENCES exercises (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_resume_states (
  user_id CHAR(36) NOT NULL,
  workout_id INT UNSIGNED NOT NULL,
  exercise_index SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  total_exercises SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  percent_complete TINYINT UNSIGNED NOT NULL DEFAULT 0,
  elapsed_sec INT UNSIGNED NOT NULL DEFAULT 0,
  quit_reason VARCHAR(64) NULL,
  updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id, workout_id),
  CONSTRAINT fk_resume_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_resume_workout FOREIGN KEY (workout_id) REFERENCES workouts (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_feedback_notes (
  id CHAR(36) NOT NULL,
  user_id CHAR(36) NOT NULL,
  workout_id INT UNSIGNED NULL,
  session_id CHAR(36) NULL,
  rating ENUM('TOO_EASY','JUST_RIGHT','TOO_HARD') NULL,
  quit_reason VARCHAR(64) NULL,
  message VARCHAR(1000) NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_feedback_notes_user (user_id, created_at),
  CONSTRAINT fk_feedback_notes_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
