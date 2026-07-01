-- =============================================
-- 成交档案 - 部门级可见范围、招商专员与办理人员
-- 说明：
-- 1. 成交单记录招商专员ID/姓名。
-- 2. 招商部按本人创建过滤；财务部/总经理查看全部由后端控制。
-- 3. 节点办理人员姓名允许记录多人。
-- 4. 菜单角色授权移除非成交档案范围角色，部门账号由后端按部门补路由和权限。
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
    AND COLUMN_NAME = 'sales_specialist_id'
);
SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN sales_specialist_id bigint(20) DEFAULT NULL COMMENT ''招商专员ID'' AFTER customer_id',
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
    AND COLUMN_NAME = 'sales_specialist_name'
);
SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN sales_specialist_name varchar(50) DEFAULT NULL COMMENT ''招商专员姓名'' AFTER sales_specialist_id',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @index_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_order'
    AND INDEX_NAME = 'idx_sales_specialist_id'
);
SET @ddl := IF(
  @index_exists = 0,
  'ALTER TABLE park_entry_order ADD INDEX idx_sales_specialist_id (sales_specialist_id)',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

ALTER TABLE park_entry_step
  MODIFY COLUMN handler_name varchar(500) DEFAULT NULL COMMENT '办理人员姓名，多个用顿号分隔';

UPDATE park_entry_order o
JOIN sys_user u ON u.user_name COLLATE utf8mb4_unicode_ci = o.create_by COLLATE utf8mb4_unicode_ci
SET o.sales_specialist_id = COALESCE(o.sales_specialist_id, u.user_id),
    o.sales_specialist_name = COALESCE(o.sales_specialist_name, u.nick_name, u.user_name)
WHERE o.sales_specialist_id IS NULL;

DELETE rm
FROM sys_role_menu rm
JOIN sys_role r ON r.role_id = rm.role_id
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE (m.menu_name = '成交档案' OR m.perms LIKE 'system:parkEntry:%')
  AND r.role_key NOT IN ('admin', 'general_manager', 'sales_manager', 'finance_manager');

DELETE rm
FROM sys_role_menu rm
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE m.perms = 'system:parkEntry:audit';

DELETE FROM sys_menu WHERE perms = 'system:parkEntry:audit';
