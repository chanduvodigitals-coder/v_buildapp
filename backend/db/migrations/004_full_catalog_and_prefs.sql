-- Idempotent schema upgrade for 500-exercise catalog, GIF URLs, equipment,
-- anim_type, recommended flag, and weekly goal first_day_of_week preference.

SET @db := DATABASE();

-- exercises.equipment
SET @sql := IF(
  EXISTS(SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='exercises' AND COLUMN_NAME='equipment'),
  'SELECT 1',
  'ALTER TABLE exercises ADD COLUMN equipment VARCHAR(48) NULL AFTER equipment_required'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- exercises.anim_type
SET @sql := IF(
  EXISTS(SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='exercises' AND COLUMN_NAME='anim_type'),
  'SELECT 1',
  'ALTER TABLE exercises ADD COLUMN anim_type VARCHAR(40) NULL AFTER equipment'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- exercises.gif_url
SET @sql := IF(
  EXISTS(SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='exercises' AND COLUMN_NAME='gif_url'),
  'SELECT 1',
  'ALTER TABLE exercises ADD COLUMN gif_url VARCHAR(512) NULL AFTER video_url'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- exercises.is_recommended
SET @sql := IF(
  EXISTS(SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='exercises' AND COLUMN_NAME='is_recommended'),
  'SELECT 1',
  'ALTER TABLE exercises ADD COLUMN is_recommended TINYINT(1) NOT NULL DEFAULT 0 AFTER is_jumping'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

-- user_settings.first_day_of_week
SET @sql := IF(
  EXISTS(SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='user_settings' AND COLUMN_NAME='first_day_of_week'),
  'SELECT 1',
  'ALTER TABLE user_settings ADD COLUMN first_day_of_week ENUM(''SUNDAY'',''MONDAY'',''TUESDAY'',''WEDNESDAY'',''THURSDAY'',''FRIDAY'',''SATURDAY'') NOT NULL DEFAULT ''SUNDAY'' AFTER weekly_goal_days'
);
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;
