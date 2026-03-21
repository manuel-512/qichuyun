-- =============================================
-- 任务7.1.4 成交回流机制升级脚本
-- 执行库：ry-vue
-- =============================================

SET @db_name = DATABASE();

SET @exists_deal_customer_id = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'deal_customer_id'
);
SET @sql_deal_customer_id = IF(
    @exists_deal_customer_id = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN deal_customer_id BIGINT NULL COMMENT ''成交客户ID'' AFTER phone_follow_time',
    'SELECT ''skip deal_customer_id'''
);
PREPARE stmt_deal_customer_id FROM @sql_deal_customer_id;
EXECUTE stmt_deal_customer_id;
DEALLOCATE PREPARE stmt_deal_customer_id;

SET @exists_deal_customer_name = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'deal_customer_name'
);
SET @sql_deal_customer_name = IF(
    @exists_deal_customer_name = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN deal_customer_name VARCHAR(128) NULL COMMENT ''成交客户名称'' AFTER deal_customer_id',
    'SELECT ''skip deal_customer_name'''
);
PREPARE stmt_deal_customer_name FROM @sql_deal_customer_name;
EXECUTE stmt_deal_customer_name;
DEALLOCATE PREPARE stmt_deal_customer_name;

SET @exists_deal_time = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'deal_time'
);
SET @sql_deal_time = IF(
    @exists_deal_time = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN deal_time DATETIME NULL COMMENT ''成交时间'' AFTER deal_customer_name',
    'SELECT ''skip deal_time'''
);
PREPARE stmt_deal_time FROM @sql_deal_time;
EXECUTE stmt_deal_time;
DEALLOCATE PREPARE stmt_deal_time;

SET @exists_deal_amount = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'deal_amount'
);
SET @sql_deal_amount = IF(
    @exists_deal_amount = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN deal_amount DECIMAL(16,2) NULL COMMENT ''成交金额'' AFTER deal_time',
    'SELECT ''skip deal_amount'''
);
PREPARE stmt_deal_amount FROM @sql_deal_amount;
EXECUTE stmt_deal_amount;
DEALLOCATE PREPARE stmt_deal_amount;

SET @exists_deal_remark = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'deal_remark'
);
SET @sql_deal_remark = IF(
    @exists_deal_remark = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN deal_remark VARCHAR(300) NULL COMMENT ''成交回流备注'' AFTER deal_amount',
    'SELECT ''skip deal_remark'''
);
PREPARE stmt_deal_remark FROM @sql_deal_remark;
EXECUTE stmt_deal_remark;
DEALLOCATE PREPARE stmt_deal_remark;

SET @exists_deal_feedback_by = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'deal_feedback_by'
);
SET @sql_deal_feedback_by = IF(
    @exists_deal_feedback_by = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN deal_feedback_by VARCHAR(64) NULL COMMENT ''成交回流人'' AFTER deal_remark',
    'SELECT ''skip deal_feedback_by'''
);
PREPARE stmt_deal_feedback_by FROM @sql_deal_feedback_by;
EXECUTE stmt_deal_feedback_by;
DEALLOCATE PREPARE stmt_deal_feedback_by;

SET @exists_deal_feedback_time = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'deal_feedback_time'
);
SET @sql_deal_feedback_time = IF(
    @exists_deal_feedback_time = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN deal_feedback_time DATETIME NULL COMMENT ''成交回流时间'' AFTER deal_feedback_by',
    'SELECT ''skip deal_feedback_time'''
);
PREPARE stmt_deal_feedback_time FROM @sql_deal_feedback_time;
EXECUTE stmt_deal_feedback_time;
DEALLOCATE PREPARE stmt_deal_feedback_time;

SET @idx_deal_feedback_time_exists = (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_deal_feedback_time'
);
SET @sql_idx_deal_feedback_time = IF(
    @idx_deal_feedback_time_exists = 0,
    'ALTER TABLE operation_interaction_raw ADD KEY idx_deal_feedback_time (deal_feedback_time)',
    'SELECT ''skip idx_deal_feedback_time'''
);
PREPARE stmt_idx_deal_feedback_time FROM @sql_idx_deal_feedback_time;
EXECUTE stmt_idx_deal_feedback_time;
DEALLOCATE PREPARE stmt_idx_deal_feedback_time;

SET @idx_deal_customer_id_exists = (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_deal_customer_id'
);
SET @sql_idx_deal_customer_id = IF(
    @idx_deal_customer_id_exists = 0,
    'ALTER TABLE operation_interaction_raw ADD KEY idx_deal_customer_id (deal_customer_id)',
    'SELECT ''skip idx_deal_customer_id'''
);
PREPARE stmt_idx_deal_customer_id FROM @sql_idx_deal_customer_id;
EXECUTE stmt_idx_deal_customer_id;
DEALLOCATE PREPARE stmt_idx_deal_customer_id;
