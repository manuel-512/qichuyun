-- =============================================
-- 运营管理：AI模型分类字段升级脚本（5.1.3）
-- 执行库：ry-vue
-- =============================================

SET @db_name = DATABASE();

-- model_status
SET @exists_model_status = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'model_status'
);
SET @sql_model_status = IF(
    @exists_model_status = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN model_status CHAR(1) NOT NULL DEFAULT ''0'' COMMENT ''模型分类状态（0待处理 1成功 2失败）'' AFTER spam_flag',
    'SELECT ''skip model_status'''
);
PREPARE stmt_model_status FROM @sql_model_status;
EXECUTE stmt_model_status;
DEALLOCATE PREPARE stmt_model_status;

-- model_category
SET @exists_model_category = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'model_category'
);
SET @sql_model_category = IF(
    @exists_model_category = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN model_category VARCHAR(32) DEFAULT NULL COMMENT ''模型分类（consult/compare/clear_demand/invalid）'' AFTER model_status',
    'SELECT ''skip model_category'''
);
PREPARE stmt_model_category FROM @sql_model_category;
EXECUTE stmt_model_category;
DEALLOCATE PREPARE stmt_model_category;

-- model_confidence
SET @exists_model_confidence = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'model_confidence'
);
SET @sql_model_confidence = IF(
    @exists_model_confidence = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN model_confidence DECIMAL(6,4) DEFAULT NULL COMMENT ''模型置信度'' AFTER model_category',
    'SELECT ''skip model_confidence'''
);
PREPARE stmt_model_confidence FROM @sql_model_confidence;
EXECUTE stmt_model_confidence;
DEALLOCATE PREPARE stmt_model_confidence;

-- invalid_reason
SET @exists_invalid_reason = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'invalid_reason'
);
SET @sql_invalid_reason = IF(
    @exists_invalid_reason = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN invalid_reason VARCHAR(255) DEFAULT NULL COMMENT ''无效互动原因'' AFTER model_confidence',
    'SELECT ''skip invalid_reason'''
);
PREPARE stmt_invalid_reason FROM @sql_invalid_reason;
EXECUTE stmt_invalid_reason;
DEALLOCATE PREPARE stmt_invalid_reason;

-- idx_model_status
SET @idx_model_status_exists = (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_model_status'
);
SET @sql_idx_model_status = IF(
    @idx_model_status_exists = 0,
    'ALTER TABLE operation_interaction_raw ADD KEY idx_model_status (model_status)',
    'SELECT ''skip idx_model_status'''
);
PREPARE stmt_idx_model_status FROM @sql_idx_model_status;
EXECUTE stmt_idx_model_status;
DEALLOCATE PREPARE stmt_idx_model_status;
