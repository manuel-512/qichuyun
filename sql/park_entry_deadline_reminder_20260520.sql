-- =============================================
-- 成交档案 - 节点截止前2小时业务提醒
-- 说明：
-- 1. park_entry_remind 用于记录每个成交单每个节点的2小时临期提醒，避免重复推送。
-- 2. Quartz 每10分钟扫描一次当前办理节点，将提醒写入业务待办并推送给对应部门。
-- 编码要求：执行本脚本时必须使用 UTF-8/utf8mb4，避免中文乱码。
-- =============================================

SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

SET @index_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_remind'
    AND INDEX_NAME = 'uk_park_entry_remind_once'
);
SET @ddl := IF(
  @index_exists = 0,
  'ALTER TABLE park_entry_remind ADD UNIQUE KEY uk_park_entry_remind_once (order_id, step_code, remind_type)',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @index_exists := (
  SELECT COUNT(1)
  FROM INFORMATION_SCHEMA.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'park_entry_step'
    AND INDEX_NAME = 'idx_park_entry_step_deadline_status'
);
SET @ddl := IF(
  @index_exists = 0,
  'ALTER TABLE park_entry_step ADD INDEX idx_park_entry_step_deadline_status (status, deadline_time, order_id, step_code)',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO sys_job (
    job_name,
    job_group,
    invoke_target,
    cron_expression,
    misfire_policy,
    concurrent,
    status,
    create_by,
    create_time,
    remark
)
SELECT
    '成交档案节点临期提醒',
    'DEFAULT',
    'parkEntryDeadlineReminderTask.remindUpcomingDeadlines',
    '0 0/10 * * * ?',
    '3',
    '1',
    '0',
    'admin',
    NOW(),
    '每10分钟扫描成交档案当前节点，截止前2小时提醒对应部门'
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_job
    WHERE invoke_target = 'parkEntryDeadlineReminderTask.remindUpcomingDeadlines'
);
