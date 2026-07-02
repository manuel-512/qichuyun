-- DingTalk attendance migration phase 4.
-- Interpret DingTalk raw clock records into local attendance_record.

SET @schema_name = DATABASE();

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_attendance_raw' AND column_name = 'local_record_id'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_attendance_raw ADD COLUMN local_record_id bigint DEFAULT NULL COMMENT ''local attendance_record id'' AFTER sync_log_id',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_attendance_raw' AND column_name = 'interpret_status'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_attendance_raw ADD COLUMN interpret_status varchar(32) DEFAULT NULL COMMENT ''pending/success/failed'' AFTER local_record_id',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_attendance_raw' AND column_name = 'interpret_error'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_attendance_raw ADD COLUMN interpret_error varchar(1000) DEFAULT NULL COMMENT ''interpret error'' AFTER interpret_status',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_attendance_raw' AND column_name = 'interpreted_time'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_attendance_raw ADD COLUMN interpreted_time datetime DEFAULT NULL COMMENT ''interpreted time'' AFTER interpret_error',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_exists = (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_attendance_raw' AND index_name = 'idx_dingtalk_att_interpret'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE dingtalk_attendance_raw ADD KEY idx_dingtalk_att_interpret (interpret_status, work_date)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_exists = (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = @schema_name AND table_name = 'attendance_record' AND index_name = 'idx_attendance_clock_request'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE attendance_record ADD KEY idx_attendance_clock_request (employee_id, clock_request_id)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO sys_job (
  job_name, job_group, invoke_target, cron_expression, misfire_policy,
  concurrent, status, create_by, create_time, remark
)
SELECT
  'DingTalk attendance raw interpret',
  'SYSTEM',
  'attendanceTask.interpretRecentDingTalkAttendanceRaw',
  '0 */10 * * * ?',
  '3',
  '1',
  '1',
  'admin',
  SYSDATE(),
  'Disabled by default. Enable after raw DingTalk attendance sync is verified.'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_job WHERE invoke_target = 'attendanceTask.interpretRecentDingTalkAttendanceRaw'
);
