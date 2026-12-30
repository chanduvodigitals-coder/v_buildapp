CREATE INDEX idx_exercises_difficulty_jumping ON exercises (difficulty, is_jumping);
CREATE INDEX idx_workouts_difficulty_featured ON workouts (difficulty, is_featured, sort_order);
CREATE INDEX idx_sessions_user_updated ON workout_sessions (user_id, updated_at);
CREATE INDEX idx_weight_user_updated ON weight_logs (user_id, updated_at);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens (expires_at);
