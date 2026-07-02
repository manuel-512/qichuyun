-- Attendance device-risk phase 1.
-- Safe to run multiple times on MySQL 8.0.

SET @db_name = DATABASE();

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'clock_request_id') = 0,
  'ALTER TABLE attendance_record ADD COLUMN clock_request_id varchar(64) NULL COMMENT ''Clock request id'' AFTER late_scene_photo',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'risk_level') = 0,
  'ALTER TABLE attendance_record ADD COLUMN risk_level varchar(20) NULL DEFAULT ''low'' COMMENT ''Risk level'' AFTER clock_request_id',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'risk_types') = 0,
  'ALTER TABLE attendance_record ADD COLUMN risk_types varchar(500) NULL COMMENT ''Risk types'' AFTER risk_level',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'device_risk_type') = 0,
  'ALTER TABLE attendance_record ADD COLUMN device_risk_type varchar(40) NULL COMMENT ''Device risk type'' AFTER risk_types',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'device_risk_confirmed') = 0,
  'ALTER TABLE attendance_record ADD COLUMN device_risk_confirmed tinyint NULL DEFAULT 0 COMMENT ''Device risk confirmed'' AFTER device_risk_type',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'device_owner_id') = 0,
  'ALTER TABLE attendance_record ADD COLUMN device_owner_id bigint NULL COMMENT ''Device owner user id'' AFTER device_risk_confirmed',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'device_owner_name') = 0,
  'ALTER TABLE attendance_record ADD COLUMN device_owner_name varchar(64) NULL COMMENT ''Device owner name'' AFTER device_owner_id',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'abnormal_scene_photo') = 0,
  'ALTER TABLE attendance_record ADD COLUMN abnormal_scene_photo varchar(500) NULL COMMENT ''Abnormal scene photo'' AFTER device_owner_name',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'abnormal_remark') = 0,
  'ALTER TABLE attendance_record ADD COLUMN abnormal_remark varchar(500) NULL COMMENT ''Abnormal remark'' AFTER abnormal_scene_photo',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'abnormal_process_status') = 0,
  'ALTER TABLE attendance_record ADD COLUMN abnormal_process_status varchar(20) NULL DEFAULT ''none'' COMMENT ''Abnormal process status'' AFTER abnormal_remark',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'abnormal_process_by') = 0,
  'ALTER TABLE attendance_record ADD COLUMN abnormal_process_by bigint NULL COMMENT ''Abnormal processor'' AFTER abnormal_process_status',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'abnormal_process_time') = 0,
  'ALTER TABLE attendance_record ADD COLUMN abnormal_process_time datetime NULL COMMENT ''Abnormal process time'' AFTER abnormal_process_by',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND COLUMN_NAME = 'abnormal_process_remark') = 0,
  'ALTER TABLE attendance_record ADD COLUMN abnormal_process_remark varchar(500) NULL COMMENT ''Abnormal process remark'' AFTER abnormal_process_time',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND INDEX_NAME = 'uk_attendance_clock_request') = 0,
  'ALTER TABLE attendance_record ADD UNIQUE KEY uk_attendance_clock_request (employee_id, clock_request_id)',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'attendance_record' AND INDEX_NAME = 'idx_attendance_device_risk') = 0,
  'ALTER TABLE attendance_record ADD KEY idx_attendance_device_risk (device_risk_type, abnormal_process_status)',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
