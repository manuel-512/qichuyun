-- 补卡申请跨月自动拒绝任务
-- 每天 00:05 执行，处理上月及更早仍待审批的补卡申请。
insert into sys_job (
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
select
    '补卡申请跨月自动拒绝',
    'SYSTEM',
    'attendanceTask.rejectExpiredPendingMakeupApplications',
    '0 5 0 * * ?',
    '3',
    '1',
    '0',
    'admin',
    now(),
    '每天自动拒绝已跨月仍待审批的补卡申请'
where not exists (
    select 1
    from sys_job
    where invoke_target = 'attendanceTask.rejectExpiredPendingMakeupApplications'
);
