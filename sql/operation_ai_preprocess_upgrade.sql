-- =============================================
-- 运营管理：AI预处理字段升级脚本（5.1.1）
-- 执行库：ry-vue
-- =============================================

SET @db_name = DATABASE();

-- clean_content
SET @exists_clean_content = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'clean_content'
);
SET @sql_clean_content = IF(
    @exists_clean_content = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN clean_content VARCHAR(1000) DEFAULT NULL COMMENT ''预处理清洗文本'' AFTER ai_status',
    'SELECT ''skip clean_content'''
);
PREPARE stmt_clean_content FROM @sql_clean_content;
EXECUTE stmt_clean_content;
DEALLOCATE PREPARE stmt_clean_content;

-- entity_tags
SET @exists_entity_tags = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'entity_tags'
);
SET @sql_entity_tags = IF(
    @exists_entity_tags = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN entity_tags VARCHAR(500) DEFAULT NULL COMMENT ''实体提取标签（phone/wechat/company）'' AFTER clean_content',
    'SELECT ''skip entity_tags'''
);
PREPARE stmt_entity_tags FROM @sql_entity_tags;
EXECUTE stmt_entity_tags;
DEALLOCATE PREPARE stmt_entity_tags;

-- language_code
SET @exists_language_code = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'language_code'
);
SET @sql_language_code = IF(
    @exists_language_code = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN language_code VARCHAR(16) DEFAULT NULL COMMENT ''语言识别结果（zh/en/mixed）'' AFTER entity_tags',
    'SELECT ''skip language_code'''
);
PREPARE stmt_language_code FROM @sql_language_code;
EXECUTE stmt_language_code;
DEALLOCATE PREPARE stmt_language_code;

-- industry_tags
SET @exists_industry_tags = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'industry_tags'
);
SET @sql_industry_tags = IF(
    @exists_industry_tags = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN industry_tags VARCHAR(500) DEFAULT NULL COMMENT ''行业词标签'' AFTER language_code',
    'SELECT ''skip industry_tags'''
);
PREPARE stmt_industry_tags FROM @sql_industry_tags;
EXECUTE stmt_industry_tags;
DEALLOCATE PREPARE stmt_industry_tags;

-- preprocess_status
SET @exists_preprocess_status = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'preprocess_status'
);
SET @sql_preprocess_status = IF(
    @exists_preprocess_status = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN preprocess_status CHAR(1) NOT NULL DEFAULT ''0'' COMMENT ''预处理状态（0待处理 1成功 2失败）'' AFTER industry_tags',
    'SELECT ''skip preprocess_status'''
);
PREPARE stmt_preprocess_status FROM @sql_preprocess_status;
EXECUTE stmt_preprocess_status;
DEALLOCATE PREPARE stmt_preprocess_status;

-- preprocess_time
SET @exists_preprocess_time = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'preprocess_time'
);
SET @sql_preprocess_time = IF(
    @exists_preprocess_time = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN preprocess_time DATETIME DEFAULT NULL COMMENT ''预处理时间'' AFTER preprocess_status',
    'SELECT ''skip preprocess_time'''
);
PREPARE stmt_preprocess_time FROM @sql_preprocess_time;
EXECUTE stmt_preprocess_time;
DEALLOCATE PREPARE stmt_preprocess_time;

-- index preprocess_status
SET @idx_preprocess_status_exists = (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_preprocess_status'
);
SET @sql_idx_preprocess_status = IF(
    @idx_preprocess_status_exists = 0,
    'ALTER TABLE operation_interaction_raw ADD KEY idx_preprocess_status (preprocess_status)',
    'SELECT ''skip idx_preprocess_status'''
);
PREPARE stmt_idx_preprocess_status FROM @sql_idx_preprocess_status;
EXECUTE stmt_idx_preprocess_status;
DEALLOCATE PREPARE stmt_idx_preprocess_status;
