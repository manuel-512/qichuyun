-- =============================================
-- 运营管理：AI规则引擎字段升级脚本（5.1.2）
-- 执行库：ry-vue
-- =============================================

SET @db_name = DATABASE();

-- rule_status
SET @exists_rule_status = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'rule_status'
);
SET @sql_rule_status = IF(
    @exists_rule_status = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN rule_status CHAR(1) NOT NULL DEFAULT ''0'' COMMENT ''规则处理状态（0待处理 1成功 2失败）'' AFTER preprocess_time',
    'SELECT ''skip rule_status'''
);
PREPARE stmt_rule_status FROM @sql_rule_status;
EXECUTE stmt_rule_status;
DEALLOCATE PREPARE stmt_rule_status;

-- rule_tags
SET @exists_rule_tags = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'rule_tags'
);
SET @sql_rule_tags = IF(
    @exists_rule_tags = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN rule_tags VARCHAR(1000) DEFAULT NULL COMMENT ''规则命中标签'' AFTER rule_status',
    'SELECT ''skip rule_tags'''
);
PREPARE stmt_rule_tags FROM @sql_rule_tags;
EXECUTE stmt_rule_tags;
DEALLOCATE PREPARE stmt_rule_tags;

-- contact_flag
SET @exists_contact_flag = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'contact_flag'
);
SET @sql_contact_flag = IF(
    @exists_contact_flag = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN contact_flag CHAR(1) NOT NULL DEFAULT ''0'' COMMENT ''联系方式识别（0否 1是）'' AFTER rule_tags',
    'SELECT ''skip contact_flag'''
);
PREPARE stmt_contact_flag FROM @sql_contact_flag;
EXECUTE stmt_contact_flag;
DEALLOCATE PREPARE stmt_contact_flag;

-- spam_flag
SET @exists_spam_flag = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'spam_flag'
);
SET @sql_spam_flag = IF(
    @exists_spam_flag = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN spam_flag CHAR(1) NOT NULL DEFAULT ''0'' COMMENT ''垃圾风险标记（0否 1是）'' AFTER contact_flag',
    'SELECT ''skip spam_flag'''
);
PREPARE stmt_spam_flag FROM @sql_spam_flag;
EXECUTE stmt_spam_flag;
DEALLOCATE PREPARE stmt_spam_flag;

-- idx_rule_status
SET @idx_rule_status_exists = (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_rule_status'
);
SET @sql_idx_rule_status = IF(
    @idx_rule_status_exists = 0,
    'ALTER TABLE operation_interaction_raw ADD KEY idx_rule_status (rule_status)',
    'SELECT ''skip idx_rule_status'''
);
PREPARE stmt_idx_rule_status FROM @sql_idx_rule_status;
EXECUTE stmt_idx_rule_status;
DEALLOCATE PREPARE stmt_idx_rule_status;
