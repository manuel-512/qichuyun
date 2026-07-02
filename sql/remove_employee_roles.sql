-- Collapse department staff roles into department manager roles.
-- Safe to run more than once.

START TRANSACTION;

SET @general_manager := (SELECT role_id FROM sys_role WHERE role_key = 'general_manager' AND del_flag = '0' LIMIT 1);
SET @admin_manager := (SELECT role_id FROM sys_role WHERE role_key = 'admin_manager' AND del_flag = '0' LIMIT 1);
SET @sales_manager := (SELECT role_id FROM sys_role WHERE role_key = 'sales_manager' AND del_flag = '0' LIMIT 1);
SET @finance_manager := (SELECT role_id FROM sys_role WHERE role_key = 'finance_manager' AND del_flag = '0' LIMIT 1);
SET @promo_manager := (SELECT role_id FROM sys_role WHERE role_key = 'promo_manager' AND del_flag = '0' LIMIT 1);

INSERT INTO sys_user_role (user_id, role_id)
SELECT DISTINCT ur.user_id, @admin_manager
FROM sys_user_role ur
JOIN sys_role r ON r.role_id = ur.role_id
WHERE r.role_key = 'admin_staff'
  AND @admin_manager IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_role x WHERE x.user_id = ur.user_id AND x.role_id = @admin_manager
  );

INSERT INTO sys_user_role (user_id, role_id)
SELECT DISTINCT ur.user_id, @sales_manager
FROM sys_user_role ur
JOIN sys_role r ON r.role_id = ur.role_id
WHERE r.role_key = 'sales_staff'
  AND @sales_manager IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_role x WHERE x.user_id = ur.user_id AND x.role_id = @sales_manager
  );

INSERT INTO sys_user_role (user_id, role_id)
SELECT DISTINCT ur.user_id, @finance_manager
FROM sys_user_role ur
JOIN sys_role r ON r.role_id = ur.role_id
WHERE r.role_key = 'finance_staff'
  AND @finance_manager IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_role x WHERE x.user_id = ur.user_id AND x.role_id = @finance_manager
  );

INSERT INTO sys_user_role (user_id, role_id)
SELECT DISTINCT ur.user_id, @promo_manager
FROM sys_user_role ur
JOIN sys_role r ON r.role_id = ur.role_id
WHERE r.role_key = 'promo_staff'
  AND @promo_manager IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_role x WHERE x.user_id = ur.user_id AND x.role_id = @promo_manager
  );

INSERT INTO sys_user_role (user_id, role_id)
SELECT mapped.user_id, mapped.role_id
FROM (
  SELECT DISTINCT ur.user_id,
         CASE u.dept_id
           WHEN 100 THEN @general_manager
           WHEN 101 THEN @admin_manager
           WHEN 102 THEN @sales_manager
           WHEN 103 THEN @finance_manager
           WHEN 104 THEN @promo_manager
           ELSE NULL
         END AS role_id
  FROM sys_user_role ur
  JOIN sys_role r ON r.role_id = ur.role_id
  JOIN sys_user u ON u.user_id = ur.user_id
  WHERE r.role_key = 'employee'
) mapped
WHERE mapped.role_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM sys_user_role x WHERE x.user_id = mapped.user_id AND x.role_id = mapped.role_id
  );

DELETE ur
FROM sys_user_role ur
JOIN sys_role r ON r.role_id = ur.role_id
WHERE r.role_key REGEXP '(^employee$|_staff$)';

DELETE rm
FROM sys_role_menu rm
JOIN sys_role r ON r.role_id = rm.role_id
WHERE r.role_key REGEXP '(^employee$|_staff$)';

DELETE rd
FROM sys_role_dept rd
JOIN sys_role r ON r.role_id = rd.role_id
WHERE r.role_key REGEXP '(^employee$|_staff$)';

UPDATE sys_role
SET status = '1',
    del_flag = '2',
    update_by = 'system',
    update_time = NOW(),
    remark = CONCAT(IFNULL(remark, ''), ' | removed by remove_employee_roles.sql')
WHERE role_key REGEXP '(^employee$|_staff$)'
  AND del_flag = '0';

COMMIT;
