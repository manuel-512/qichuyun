-- =============================================
-- 任务7.1.1 线索状态机升级脚本
-- 执行库：ry-vue
-- =============================================

SET @db_name = DATABASE();

SET @exists_lead_state = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'lead_state'
);
SET @sql_lead_state = IF(
    @exists_lead_state = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN lead_state VARCHAR(32) NULL COMMENT ''线索状态（pending/following/opportunity/deal/invalid）'' AFTER review_time',
    'SELECT ''skip lead_state'''
);
PREPARE stmt_lead_state FROM @sql_lead_state;
EXECUTE stmt_lead_state;
DEALLOCATE PREPARE stmt_lead_state;

SET @exists_lead_state_reason = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'lead_state_reason'
);
SET @sql_lead_state_reason = IF(
    @exists_lead_state_reason = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN lead_state_reason VARCHAR(500) NULL COMMENT ''状态变更原因'' AFTER lead_state',
    'SELECT ''skip lead_state_reason'''
);
PREPARE stmt_lead_state_reason FROM @sql_lead_state_reason;
EXECUTE stmt_lead_state_reason;
DEALLOCATE PREPARE stmt_lead_state_reason;

SET @exists_lead_state_evidence = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'lead_state_evidence'
);
SET @sql_lead_state_evidence = IF(
    @exists_lead_state_evidence = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN lead_state_evidence VARCHAR(1000) NULL COMMENT ''状态变更证据'' AFTER lead_state_reason',
    'SELECT ''skip lead_state_evidence'''
);
PREPARE stmt_lead_state_evidence FROM @sql_lead_state_evidence;
EXECUTE stmt_lead_state_evidence;
DEALLOCATE PREPARE stmt_lead_state_evidence;

SET @exists_lead_state_time = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'lead_state_time'
);
SET @sql_lead_state_time = IF(
    @exists_lead_state_time = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN lead_state_time DATETIME NULL COMMENT ''状态变更时间'' AFTER lead_state_evidence',
    'SELECT ''skip lead_state_time'''
);
PREPARE stmt_lead_state_time FROM @sql_lead_state_time;
EXECUTE stmt_lead_state_time;
DEALLOCATE PREPARE stmt_lead_state_time;

UPDATE operation_interaction_raw
SET lead_state = 'pending'
WHERE lead_state IS NULL;
