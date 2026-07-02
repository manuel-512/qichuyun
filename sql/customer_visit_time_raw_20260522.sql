-- 客户台账字段补齐：保存 Excel/手填的拜访时间原文。
-- 用于承接多次拜访日期文本；结构化统计仍使用 visit_date / visit_count。

SET @db_name := DATABASE();
SET @column_exists := (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name
      AND TABLE_NAME = 'customer_info'
      AND COLUMN_NAME = 'visit_time_raw'
);
SET @alter_sql := IF(
    @column_exists = 0,
    'ALTER TABLE customer_info ADD COLUMN visit_time_raw varchar(255) DEFAULT NULL COMMENT ''拜访时间原文（可保存多次日期）'' AFTER visit_date',
    'SELECT 1'
);
PREPARE stmt FROM @alter_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
