-- =============================================
-- 成交档案 - 电力开户联系人字段迁移
-- 说明：法人、财务、电器三人联系电话及姓名是表单字段，不是上传材料。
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
    AND COLUMN_NAME = 'power_contact_info'
);

SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN power_contact_info varchar(500) DEFAULT NULL COMMENT ''法人、财务、电器三人联系电话及姓名'' AFTER loan_date',
  'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

DELETE FROM park_entry_material
WHERE step_code = 'power'
  AND material_name = '法人、财务、电器三人联系电话及姓名';
