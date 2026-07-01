-- 销售业绩：按成交客户日期统计季度完成值；首次标记为成交客户时写入成交日期
SET @exists_deal_date = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'customer_info' AND COLUMN_NAME = 'deal_date'
);
SET @sql = IF(@exists_deal_date = 0,
  'ALTER TABLE customer_info ADD COLUMN deal_date DATE NULL COMMENT ''转为成交客户日期（用于业绩按季统计）'' AFTER customer_status',
  'SELECT ''skip deal_date''');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
