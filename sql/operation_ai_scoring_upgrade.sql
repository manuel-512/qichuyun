-- =============================================
-- 运营管理：AI评分字段升级脚本（5.1.4）
-- 执行库：ry-vue
-- =============================================

SET @db_name = DATABASE();

-- score_status
SET @exists_score_status = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'score_status'
);
SET @sql_score_status = IF(
    @exists_score_status = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN score_status CHAR(1) NOT NULL DEFAULT ''0'' COMMENT ''评分状态（0待处理 1成功 2失败）'' AFTER invalid_reason',
    'SELECT ''skip score_status'''
);
PREPARE stmt_score_status FROM @sql_score_status;
EXECUTE stmt_score_status;
DEALLOCATE PREPARE stmt_score_status;

-- intent_score
SET @exists_intent_score = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'intent_score'
);
SET @sql_intent_score = IF(
    @exists_intent_score = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN intent_score INT(11) DEFAULT NULL COMMENT ''意向分（0-100）'' AFTER score_status',
    'SELECT ''skip intent_score'''
);
PREPARE stmt_intent_score FROM @sql_intent_score;
EXECUTE stmt_intent_score;
DEALLOCATE PREPARE stmt_intent_score;

-- intent_level
SET @exists_intent_level = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'intent_level'
);
SET @sql_intent_level = IF(
    @exists_intent_level = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN intent_level CHAR(1) DEFAULT NULL COMMENT ''意向等级（A/B/C）'' AFTER intent_score',
    'SELECT ''skip intent_level'''
);
PREPARE stmt_intent_level FROM @sql_intent_level;
EXECUTE stmt_intent_level;
DEALLOCATE PREPARE stmt_intent_level;

-- reason_tags
SET @exists_reason_tags = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'reason_tags'
);
SET @sql_reason_tags = IF(
    @exists_reason_tags = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN reason_tags VARCHAR(1000) DEFAULT NULL COMMENT ''评分解释标签'' AFTER intent_level',
    'SELECT ''skip reason_tags'''
);
PREPARE stmt_reason_tags FROM @sql_reason_tags;
EXECUTE stmt_reason_tags;
DEALLOCATE PREPARE stmt_reason_tags;

-- idx_score_status
SET @idx_score_status_exists = (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_score_status'
);
SET @sql_idx_score_status = IF(
    @idx_score_status_exists = 0,
    'ALTER TABLE operation_interaction_raw ADD KEY idx_score_status (score_status)',
    'SELECT ''skip idx_score_status'''
);
PREPARE stmt_idx_score_status FROM @sql_idx_score_status;
EXECUTE stmt_idx_score_status;
DEALLOCATE PREPARE stmt_idx_score_status;
