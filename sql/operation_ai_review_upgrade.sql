-- =============================================
-- 运营管理：AI复核工作台字段升级脚本（5.2.1）
-- 执行库：ry-vue
-- =============================================

SET @db_name = DATABASE();

-- review_status
SET @exists_review_status = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'review_status'
);
SET @sql_review_status = IF(
    @exists_review_status = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN review_status CHAR(1) NOT NULL DEFAULT ''0'' COMMENT ''复核状态（0待复核 1已复核）'' AFTER reason_tags',
    'SELECT ''skip review_status'''
);
PREPARE stmt_review_status FROM @sql_review_status;
EXECUTE stmt_review_status;
DEALLOCATE PREPARE stmt_review_status;

-- review_result
SET @exists_review_result = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'review_result'
);
SET @sql_review_result = IF(
    @exists_review_result = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN review_result VARCHAR(16) DEFAULT NULL COMMENT ''复核结果（pass/reject）'' AFTER review_status',
    'SELECT ''skip review_result'''
);
PREPARE stmt_review_result FROM @sql_review_result;
EXECUTE stmt_review_result;
DEALLOCATE PREPARE stmt_review_result;

-- review_note
SET @exists_review_note = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'review_note'
);
SET @sql_review_note = IF(
    @exists_review_note = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN review_note VARCHAR(500) DEFAULT NULL COMMENT ''复核备注'' AFTER review_result',
    'SELECT ''skip review_note'''
);
PREPARE stmt_review_note FROM @sql_review_note;
EXECUTE stmt_review_note;
DEALLOCATE PREPARE stmt_review_note;

-- review_by
SET @exists_review_by = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'review_by'
);
SET @sql_review_by = IF(
    @exists_review_by = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN review_by VARCHAR(64) DEFAULT NULL COMMENT ''复核人'' AFTER review_note',
    'SELECT ''skip review_by'''
);
PREPARE stmt_review_by FROM @sql_review_by;
EXECUTE stmt_review_by;
DEALLOCATE PREPARE stmt_review_by;

-- review_time
SET @exists_review_time = (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'review_time'
);
SET @sql_review_time = IF(
    @exists_review_time = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN review_time DATETIME DEFAULT NULL COMMENT ''复核时间'' AFTER review_by',
    'SELECT ''skip review_time'''
);
PREPARE stmt_review_time FROM @sql_review_time;
EXECUTE stmt_review_time;
DEALLOCATE PREPARE stmt_review_time;

-- idx_review_status
SET @idx_review_status_exists = (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_review_status'
);
SET @sql_idx_review_status = IF(
    @idx_review_status_exists = 0,
    'ALTER TABLE operation_interaction_raw ADD KEY idx_review_status (review_status)',
    'SELECT ''skip idx_review_status'''
);
PREPARE stmt_idx_review_status FROM @sql_idx_review_status;
EXECUTE stmt_idx_review_status;
DEALLOCATE PREPARE stmt_idx_review_status;
