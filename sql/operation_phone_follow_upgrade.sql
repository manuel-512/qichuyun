-- =============================================
-- 任务7.1.3 电话跟进闭环升级脚本
-- 执行库：ry-vue
-- =============================================

SET @db_name = DATABASE();

SET @exists_phone_follow_result = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'phone_follow_result'
);
SET @sql_phone_follow_result = IF(
    @exists_phone_follow_result = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN phone_follow_result VARCHAR(16) NULL COMMENT ''电话跟进结果（success/fail）'' AFTER lead_state_time',
    'SELECT ''skip phone_follow_result'''
);
PREPARE stmt_phone_follow_result FROM @sql_phone_follow_result;
EXECUTE stmt_phone_follow_result;
DEALLOCATE PREPARE stmt_phone_follow_result;

SET @exists_phone_fail_reason = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'phone_fail_reason'
);
SET @sql_phone_fail_reason = IF(
    @exists_phone_fail_reason = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN phone_fail_reason VARCHAR(64) NULL COMMENT ''电话失败原因分类'' AFTER phone_follow_result',
    'SELECT ''skip phone_fail_reason'''
);
PREPARE stmt_phone_fail_reason FROM @sql_phone_fail_reason;
EXECUTE stmt_phone_fail_reason;
DEALLOCATE PREPARE stmt_phone_fail_reason;

SET @exists_next_follow_time = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'next_follow_time'
);
SET @sql_next_follow_time = IF(
    @exists_next_follow_time = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN next_follow_time DATETIME NULL COMMENT ''下次跟进时间'' AFTER phone_fail_reason',
    'SELECT ''skip next_follow_time'''
);
PREPARE stmt_next_follow_time FROM @sql_next_follow_time;
EXECUTE stmt_next_follow_time;
DEALLOCATE PREPARE stmt_next_follow_time;

SET @exists_phone_follow_by = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'phone_follow_by'
);
SET @sql_phone_follow_by = IF(
    @exists_phone_follow_by = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN phone_follow_by VARCHAR(64) NULL COMMENT ''电话跟进记录人'' AFTER next_follow_time',
    'SELECT ''skip phone_follow_by'''
);
PREPARE stmt_phone_follow_by FROM @sql_phone_follow_by;
EXECUTE stmt_phone_follow_by;
DEALLOCATE PREPARE stmt_phone_follow_by;

SET @exists_phone_follow_time = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'phone_follow_time'
);
SET @sql_phone_follow_time = IF(
    @exists_phone_follow_time = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN phone_follow_time DATETIME NULL COMMENT ''电话跟进记录时间'' AFTER phone_follow_by',
    'SELECT ''skip phone_follow_time'''
);
PREPARE stmt_phone_follow_time FROM @sql_phone_follow_time;
EXECUTE stmt_phone_follow_time;
DEALLOCATE PREPARE stmt_phone_follow_time;

SET @idx_phone_follow_time_exists = (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_phone_follow_time'
);
SET @sql_idx_phone_follow_time = IF(
    @idx_phone_follow_time_exists = 0,
    'ALTER TABLE operation_interaction_raw ADD KEY idx_phone_follow_time (phone_follow_time)',
    'SELECT ''skip idx_phone_follow_time'''
);
PREPARE stmt_idx_phone_follow_time FROM @sql_idx_phone_follow_time;
EXECUTE stmt_idx_phone_follow_time;
DEALLOCATE PREPARE stmt_idx_phone_follow_time;
