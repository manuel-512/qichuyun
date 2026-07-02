-- =============================================
-- 成交档案 - 截止时间保留办理时分秒
-- 说明：
-- 1. 节点截止时间按节点开始时间顺延，保留具体时分秒。
-- 2. 整单16天截止时间按成交单创建时间顺延，保留具体时分秒。
-- 3. 修正历史因日期字段导致的 00:00:00 截止时间。
-- 编码要求：执行本脚本时必须使用 UTF-8/utf8mb4，避免中文乱码。
-- =============================================

SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

UPDATE park_entry_step
SET deadline_time = CASE step_code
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
WHERE step_code IN ('intention','access','registration','contract','bank_account','bank_limit','bank_loan','power')
  AND (start_time IS NOT NULL OR status != 'pending')
  AND (deadline_time IS NULL OR TIME(deadline_time) = '00:00:00');

UPDATE park_entry_step
SET deadline_time = NULL
WHERE status = 'pending'
  AND start_time IS NULL;

UPDATE park_entry_order
SET process_deadline_time = DATE_ADD(COALESCE(create_time, NOW()), INTERVAL 16 DAY)
WHERE process_deadline_time IS NULL
   OR TIME(process_deadline_time) = '00:00:00';

UPDATE park_entry_order o
JOIN park_entry_step s ON s.order_id = o.id AND s.step_code = o.current_step
SET o.deadline_time = s.deadline_time
WHERE o.status NOT IN ('completed','terminated')
  AND (o.deadline_time IS NULL OR TIME(o.deadline_time) = '00:00:00');
