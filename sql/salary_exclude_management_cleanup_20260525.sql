-- 工资模块排除超级管理员与总经理的历史数据清理
-- 说明：工资计算与工资报表不展示/不统计 role_key 为 admin、general_manager 的用户。

DELETE sc
FROM salary_calculation sc
INNER JOIN sys_user_role ur ON ur.user_id = sc.employee_id
INNER JOIN sys_role r ON r.role_id = ur.role_id
WHERE r.role_key IN ('admin', 'general_manager');
