-- =============================================
-- 运营管理 3.2.4：原始数据追溯机制升级脚本
-- 执行库：ry-vue
-- =============================================

SET @exists := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'operation_content_post'
      AND COLUMN_NAME = 'pull_batch_no'
);
SET @sql := IF(@exists = 0,
    'ALTER TABLE operation_content_post ADD COLUMN pull_batch_no VARCHAR(64) DEFAULT NULL COMMENT ''拉取批次号'' AFTER platform_post_id',
    'SELECT ''operation_content_post.pull_batch_no already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idxExists := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'operation_content_post'
      AND INDEX_NAME = 'idx_pull_batch_no'
);
SET @sql := IF(@idxExists = 0,
    'ALTER TABLE operation_content_post ADD INDEX idx_pull_batch_no (pull_batch_no)',
    'SELECT ''operation_content_post.idx_pull_batch_no already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @exists := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'operation_interaction_raw'
      AND COLUMN_NAME = 'pull_batch_no'
);
SET @sql := IF(@exists = 0,
    'ALTER TABLE operation_interaction_raw ADD COLUMN pull_batch_no VARCHAR(64) DEFAULT NULL COMMENT ''拉取批次号'' AFTER platform_interaction_id',
    'SELECT ''operation_interaction_raw.pull_batch_no already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idxExists := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'operation_interaction_raw'
      AND INDEX_NAME = 'idx_pull_batch_no'
);
SET @sql := IF(@idxExists = 0,
    'ALTER TABLE operation_interaction_raw ADD INDEX idx_pull_batch_no (pull_batch_no)',
    'SELECT ''operation_interaction_raw.idx_pull_batch_no already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @exists := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'operation_sync_log'
      AND COLUMN_NAME = 'sync_batch_no'
);
SET @sql := IF(@exists = 0,
    'ALTER TABLE operation_sync_log ADD COLUMN sync_batch_no VARCHAR(64) DEFAULT NULL COMMENT ''同步批次号'' AFTER sync_scope',
    'SELECT ''operation_sync_log.sync_batch_no already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idxExists := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'operation_sync_log'
      AND INDEX_NAME = 'idx_sync_batch_no'
);
SET @sql := IF(@idxExists = 0,
    'ALTER TABLE operation_sync_log ADD INDEX idx_sync_batch_no (sync_batch_no)',
    'SELECT ''operation_sync_log.idx_sync_batch_no already exists''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
