-- =============================================
-- 成交档案 - 电力开户三人联系方式拆分为6个字段
-- 说明：电力开户不再使用一个“三人联系方式”大文本框，
--      改为法人、财务、电气三类人员的姓名和联系电话。
-- 编码要求：执行本脚本时必须使用 UTF-8/utf8mb4，避免中文乱码。
-- =============================================

SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

SET @column_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND COLUMN_NAME = 'power_legal_name'
);
SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN power_legal_name varchar(50) DEFAULT NULL COMMENT ''电力开户法人姓名'' AFTER loan_date',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND COLUMN_NAME = 'power_legal_phone'
);
SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN power_legal_phone varchar(30) DEFAULT NULL COMMENT ''电力开户法人联系电话'' AFTER power_legal_name',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND COLUMN_NAME = 'power_finance_name'
);
SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN power_finance_name varchar(50) DEFAULT NULL COMMENT ''电力开户财务姓名'' AFTER power_legal_phone',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND COLUMN_NAME = 'power_finance_phone'
);
SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN power_finance_phone varchar(30) DEFAULT NULL COMMENT ''电力开户财务联系电话'' AFTER power_finance_name',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND COLUMN_NAME = 'power_electric_name'
);
SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN power_electric_name varchar(50) DEFAULT NULL COMMENT ''电力开户电气姓名'' AFTER power_finance_phone',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND COLUMN_NAME = 'power_electric_phone'
);
SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN power_electric_phone varchar(30) DEFAULT NULL COMMENT ''电力开户电气联系电话'' AFTER power_electric_name',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND COLUMN_NAME = 'power_contact_info'
);
SET @ddl := IF(
  @column_exists = 1,
  'ALTER TABLE park_entry_order DROP COLUMN power_contact_info',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
