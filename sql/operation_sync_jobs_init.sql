-- =============================================
-- 运营管理：渠道同步定时任务初始化（3.1.3）
-- 执行库：ry-vue
-- =============================================

START TRANSACTION;

-- 内容同步：每30分钟
INSERT INTO sys_job (job_id, job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, update_by, update_time, remark)
SELECT 2301, '运营-内容数据同步', 'DEFAULT', 'operationSyncTask.syncContent()', '0 0/30 * * * ?', '3', '1', '0', 'admin', NOW(), '', NULL, '运营管理内容数据同步任务'
WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE job_id = 2301);

-- 互动同步：每10分钟
INSERT INTO sys_job (job_id, job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, update_by, update_time, remark)
SELECT 2302, '运营-互动数据同步', 'DEFAULT', 'operationSyncTask.syncInteraction()', '0 0/10 * * * ?', '3', '1', '0', 'admin', NOW(), '', NULL, '运营管理评论私信同步任务'
WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE job_id = 2302);

-- 统计同步：每小时
INSERT INTO sys_job (job_id, job_name, job_group, invoke_target, cron_expression, misfire_policy, concurrent, status, create_by, create_time, update_by, update_time, remark)
SELECT 2303, '运营-统计数据同步', 'DEFAULT', 'operationSyncTask.syncStats()', '0 0 * * * ?', '3', '1', '0', 'admin', NOW(), '', NULL, '运营管理统计数据同步任务'
WHERE NOT EXISTS (SELECT 1 FROM sys_job WHERE job_id = 2303);

COMMIT;

-- 校验
SELECT job_id, job_name, invoke_target, cron_expression, status
FROM sys_job
WHERE job_id IN (2301, 2302, 2303)
ORDER BY job_id;
