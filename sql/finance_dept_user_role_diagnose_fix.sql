-- =============================================================================
-- 财务部人员看不到「工资管理」：Empty set / 无菜单 常见根因
-- -----------------------------------------------------------------------------
-- 1) 登录名是 sys_user.user_name（账号），界面显示的「沈伊甸」多为 real_name 或 nick_name，
--    用 WHERE user_name = '沈伊甸' 查会空行。
-- 2) sys_user_role 里没有该 user_id：用户没有任何角色 → 侧栏只有首页等极少菜单，
--    与是否执行「工资菜单」SQL 无关，必须先分配角色。
-- 本脚本：先诊断，再可选地为「财务部」且「当前无任何角色」的用户自动绑定 finance_staff。
-- 可重复执行（NOT EXISTS 防重复）。
-- =============================================================================

SET NAMES utf8mb4;

-- ---------- 诊断（请按需执行，看结果）----------

-- A. 按姓名找登录账号（把 沈伊甸 换成实际姓名）
-- SELECT user_id, user_name, nick_name, real_name, dept_id, status, del_flag
-- FROM sys_user
-- WHERE del_flag = '0'
--   AND (real_name = '沈伊甸' OR nick_name LIKE '%沈伊甸%' OR user_name LIKE '%沈伊甸%');

-- B. 上面查到 user_id 后，看是否分配了角色（无结果 = 未分配任何角色）
-- SELECT ur.user_id, ur.role_id, r.role_key, r.role_name
-- FROM sys_user_role ur
-- JOIN sys_role r ON ur.role_id = r.role_id
-- WHERE ur.user_id = ?;

-- C. 工资相关菜单数（应用 user_name 为登录账号；COUNT 必须用 m.menu_id，否则会误判）
-- SELECT r.role_id, r.role_key, r.role_name, COUNT(m.menu_id) AS salary_menu_cnt
-- FROM sys_user u
-- JOIN sys_user_role ur ON u.user_id = ur.user_id
-- JOIN sys_role r ON ur.role_id = r.role_id
-- LEFT JOIN sys_role_menu rm ON r.role_id = rm.role_id
-- LEFT JOIN sys_menu m ON rm.menu_id = m.menu_id
--   AND m.status = '0'
--   AND (m.perms LIKE 'salary:%' OR (m.menu_type = 'M' AND m.path = 'salary'))
-- WHERE u.user_name = '这里填登录账号'
-- GROUP BY r.role_id, r.role_key, r.role_name;

-- D. 财务部部门 ID（部门名按实际库为准）
-- SELECT dept_id, dept_name, parent_id FROM sys_dept WHERE del_flag = '0' AND dept_name LIKE '%财务%';

-- ---------- 修复：财务部 + 当前没有任何角色 → 绑定「财务部员工」finance_staff ----------

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM sys_user u
CROSS JOIN (
  SELECT role_id FROM sys_role
  WHERE del_flag = '0' AND status = '0' AND role_key = 'finance_staff'
  LIMIT 1
) r
WHERE u.del_flag = '0'
  AND u.dept_id IN (
    SELECT d.dept_id FROM sys_dept d
    WHERE d.del_flag = '0' AND d.status = '0' AND d.dept_name LIKE '%财务%'
  )
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.user_id);

-- 若贵司希望「主管」单独绑定 finance_manager，请按 user_id 手工插入，例如：
-- INSERT INTO sys_user_role (user_id, role_id)
-- SELECT 123, role_id FROM sys_role WHERE role_key = 'finance_manager' AND status = '0' LIMIT 1
-- ON DUPLICATE KEY UPDATE user_id = user_id;
-- （若表无唯一索引，改用 NOT EXISTS 写法）

-- 绑定角色后：再执行 finance_salary_menu_fix.sql，保证财务角色具备工资菜单（若尚未勾选）。
