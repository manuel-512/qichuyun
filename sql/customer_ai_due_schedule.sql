-- UTF-8 / utf8mb4
-- Switch the scheduled customer AI level job from a weekly/full refresh label
-- to the incremental due-customer refresh implemented in CustomerAiServiceImpl.

SET NAMES utf8mb4;

UPDATE sys_job
SET job_name = '客户AI等级分析增量刷新',
    invoke_target = 'customerAiTask.updateLevelDays()',
    cron_expression = '0 0 1 * * ?',
    update_by = 'admin',
    update_time = SYSDATE(),
    remark = '每天凌晨筛选需要更新的客户：新跟进/新通话/客户资料变更立即进入候选，高价值7天、活跃14天、普通30天、沉默90天兜底；手动重新分析不受影响'
WHERE invoke_target IN (
    'customerAiTask.updateLevelDays()',
    'customerAiTask.refreshDailyAnalyses()',
    'customerAiTask.refreshWeeklyLevelAnalyses()'
);
