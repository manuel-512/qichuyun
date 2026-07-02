-- DingTalk attendance migration phase 5.
-- Interpret DingTalk approval raw records into local leave/day-off/makeup tables.

SET @schema_name = DATABASE();

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_approval_raw' AND column_name = 'local_biz_type'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_approval_raw ADD COLUMN local_biz_type varchar(32) DEFAULT NULL COMMENT ''leave/day_off/makeup'' AFTER sync_log_id',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_approval_raw' AND column_name = 'local_biz_id'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_approval_raw ADD COLUMN local_biz_id bigint DEFAULT NULL COMMENT ''local business id'' AFTER local_biz_type',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_approval_raw' AND column_name = 'interpret_status'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_approval_raw ADD COLUMN interpret_status varchar(32) DEFAULT NULL COMMENT ''pending/success/failed'' AFTER local_biz_id',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_approval_raw' AND column_name = 'interpret_error'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_approval_raw ADD COLUMN interpret_error varchar(1000) DEFAULT NULL COMMENT ''interpret error'' AFTER interpret_status',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists = (
  SELECT COUNT(1) FROM information_schema.columns
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_approval_raw' AND column_name = 'interpreted_time'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE dingtalk_approval_raw ADD COLUMN interpreted_time datetime DEFAULT NULL COMMENT ''interpreted time'' AFTER interpret_error',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_exists = (
  SELECT COUNT(1) FROM information_schema.statistics
  WHERE table_schema = @schema_name AND table_name = 'dingtalk_approval_raw' AND index_name = 'idx_dingtalk_approval_interpret'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE dingtalk_approval_raw ADD KEY idx_dingtalk_approval_interpret (interpret_status, start_time)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk leave process codes', 'dingtalk_leave_process_codes', '', 'N', 'admin', SYSDATE(),
       'Comma-separated DingTalk processCode values for leave approvals'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_leave_process_codes');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk day off process codes', 'dingtalk_dayoff_process_codes', '', 'N', 'admin', SYSDATE(),
       'Comma-separated DingTalk processCode values for day-off approvals'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_dayoff_process_codes');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk makeup process codes', 'dingtalk_makeup_process_codes', '', 'N', 'admin', SYSDATE(),
       'Comma-separated DingTalk processCode values for makeup clock approvals'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_makeup_process_codes');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk approval interpret recent minutes', 'dingtalk_approval_interpret_recent_minutes', '1440', 'N', 'admin', SYSDATE(),
       'Recent window interpreted by scheduled DingTalk approval job'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_approval_interpret_recent_minutes');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk approval sync recent minutes', 'dingtalk_approval_sync_recent_minutes', '1440', 'N', 'admin', SYSDATE(),
       'Recent window pulled by scheduled DingTalk approval sync job'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_approval_sync_recent_minutes');

INSERT INTO sys_job (
  job_name, job_group, invoke_target, cron_expression, misfire_policy,
  concurrent, status, create_by, create_time, remark
)
SELECT
  'DingTalk approval recent sync',
  'SYSTEM',
  'attendanceTask.syncRecentDingTalkApprovalRecords',
  '0 */10 * * * ?',
  '3',
  '1',
  '1',
  'admin',
  SYSDATE(),
  'Disabled by default. Enable after DingTalk approval process codes and permissions are verified.'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_job WHERE invoke_target = 'attendanceTask.syncRecentDingTalkApprovalRecords'
);

INSERT INTO sys_job (
  job_name, job_group, invoke_target, cron_expression, misfire_policy,
  concurrent, status, create_by, create_time, remark
)
SELECT
  'DingTalk approval raw interpret',
  'SYSTEM',
  'attendanceTask.interpretRecentDingTalkApprovalRaw',
  '0 */10 * * * ?',
  '3',
  '1',
  '1',
  'admin',
  SYSDATE(),
  'Disabled by default. Enable after DingTalk approval raw sync and process code mapping are verified.'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_job WHERE invoke_target = 'attendanceTask.interpretRecentDingTalkApprovalRaw'
);
