SET @db_name = DATABASE();

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'day_off_request' AND COLUMN_NAME = 'quota_type') = 0,
  'ALTER TABLE day_off_request ADD COLUMN quota_type tinyint NOT NULL DEFAULT 1 COMMENT ''额度类型：1普通调休 2法定带薪假期'' AFTER day_off_type',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'quota_type') = 0,
  'ALTER TABLE attendance_record ADD COLUMN quota_type tinyint NULL DEFAULT NULL COMMENT ''调休额度类型：1普通调休 2法定带薪假期'' AFTER status',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE day_off_request SET quota_type = 1 WHERE quota_type IS NULL;
