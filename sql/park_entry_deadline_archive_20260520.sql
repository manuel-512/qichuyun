-- =============================================
-- 成交档案 - 16天总时限与办结归档节点移除
-- 说明：
-- 1. 新增整单16天截止时间 process_deadline_time。
-- 2. 删除办结归档节点，电力开户完成后成交单直接办结。
-- 3. 按新SLA重算现有节点截止时间：
--    意向金1天、准入2天、工商注册2天、签约3天、银行开户3天、
--    银行提额3天、银行放款1天、电力开户1天。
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
    AND COLUMN_NAME = 'process_deadline_time'
);

SET @ddl := IF(
  @column_exists = 0,
  'ALTER TABLE park_entry_order ADD COLUMN process_deadline_time datetime DEFAULT NULL COMMENT ''整单16天截止时间'' AFTER deadline_time',
  'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE park_entry_order
SET process_deadline_time = DATE_ADD(COALESCE(create_time, NOW()), INTERVAL 16 DAY)
WHERE process_deadline_time IS NULL;

UPDATE park_entry_step
SET step_name = CASE step_code
    WHEN 'intention' THEN '意向金缴纳'
    WHEN 'access' THEN '准入材料'
    WHEN 'registration' THEN '工商注册'
    WHEN 'contract' THEN '签约'
    WHEN 'bank_account' THEN '银行开户'
    WHEN 'bank_limit' THEN '银行提额'
    WHEN 'bank_loan' THEN '银行放款'
    WHEN 'power' THEN '电力开户'
    ELSE step_name
  END,
  step_sort = CASE step_code
    WHEN 'intention' THEN 1
    WHEN 'access' THEN 2
    WHEN 'registration' THEN 3
    WHEN 'contract' THEN 4
    WHEN 'bank_account' THEN 5
    WHEN 'bank_limit' THEN 6
    WHEN 'bank_loan' THEN 7
    WHEN 'power' THEN 8
    ELSE step_sort
  END,
  deadline_time = CASE step_code
    WHEN 'intention' THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 1 DAY)
    WHEN 'access' THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 2 DAY)
    WHEN 'registration' THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 2 DAY)
    WHEN 'contract' THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 3 DAY)
    WHEN 'bank_account' THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 3 DAY)
    WHEN 'bank_limit' THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 3 DAY)
    WHEN 'bank_loan' THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 1 DAY)
    WHEN 'power' THEN DATE_ADD(COALESCE(start_time, create_time, NOW()), INTERVAL 1 DAY)
    ELSE deadline_time
  END
WHERE step_code IN ('intention','access','registration','contract','bank_account','bank_limit','bank_loan','power');

DELETE FROM park_entry_material
WHERE step_code = 'archive';

DELETE FROM park_entry_step
WHERE step_code = 'archive';

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = o.current_step
SET o.deadline_time = s.deadline_time
WHERE o.status NOT IN ('completed','terminated');

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = 'power'
SET o.current_step = 'power',
    o.status = 'completed',
    o.finish_time = COALESCE(o.finish_time, s.finish_time, o.update_time, NOW())
WHERE o.current_step = 'archive';

DELETE FROM sys_menu
WHERE perms = 'system:parkEntry:archive';
