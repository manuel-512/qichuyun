-- Adjust customer AI scheduled refresh to weekly level analysis only.
-- Follow-record AI analysis and call-record AI analysis are generated when content is created/uploaded,
-- and are no longer re-scored by the scheduled task.

UPDATE sys_job
SET job_name = '客户AI等级分析每周刷新',
    invoke_target = 'customerAiTask.updateLevelDays()',
    cron_expression = '0 0 2 ? * MON',
    update_by = 'admin',
    update_time = SYSDATE(),
    remark = '每周刷新客户AI等级分析；跟进AI和通话录音AI不再定时重算'
WHERE invoke_target IN (
    'customerAiTask.updateLevelDays()',
    'customerAiTask.refreshDailyAnalyses()',
    'customerAiTask.refreshWeeklyLevelAnalyses()'
);
