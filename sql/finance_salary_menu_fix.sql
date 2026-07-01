-- =============================================================================
-- 财务部看不到「工资管理」侧栏：原因与修复
-- -----------------------------------------------------------------------------
-- 原因：工资子菜单（工资计算、报表、规则等）的父菜单为顶层目录 sys_menu.menu_id，
--       一般为 path='salary'、parent_id=0 的「M」类型目录（常见 menu_id=2003）。
--       若依组装侧栏时只从 parent_id=0 向下递归；角色若只分配了子菜单而未分配该目录，
--       子菜单会成为「孤儿」节点，不会出现在侧栏（超管走全量菜单故不受影响）。
-- 修复：为财务部主管/员工补上工资根目录；并为财务部员工补全工资模块下已有菜单权限。
-- 说明：菜单 ID 以 path 动态解析，避免硬编码与库不一致；可重复执行。
--
-- 【重要】本文件修改的是数据库，不是 Java。仅「重新编译运行」而不执行本 SQL，菜单不会变。
-- 后端已增加「自动补全父级目录」逻辑：只要角色已勾选工资子菜单，即使未勾父级也会显示侧栏；
-- 若角色下完全没有工资相关 menu_id，仍须执行本脚本或在「角色管理」中勾选工资菜单。
-- =============================================================================

SET NAMES utf8mb4;

SET @salary_root := (
  SELECT menu_id FROM sys_menu
  WHERE menu_type = 'M' AND parent_id = 0 AND path = 'salary' AND status = '0'
  LIMIT 1
);

-- 1) 为财务相关角色一次性写入：工资根目录 + 其下全部 C/F（role_key 或角色名含「财务」均可匹配）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.del_flag = '0' AND r.status = '0'
  AND (
    r.role_key IN ('finance_manager', 'finance_staff')
    OR r.role_name LIKE '%财务%'
  )
  AND @salary_root IS NOT NULL
  AND m.status = '0'
  AND (
    m.menu_id = @salary_root
    OR m.parent_id = @salary_root
    OR m.parent_id IN (SELECT menu_id FROM sys_menu WHERE parent_id = @salary_root)
  )
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_menu x WHERE x.role_id = r.role_id AND x.menu_id = m.menu_id
  );

-- 可选：总经理角色若同样只挂了工资子菜单而未挂根目录，侧栏也会缺工资（按需取消注释）
-- INSERT INTO sys_role_menu (role_id, menu_id)
-- SELECT r.role_id, @salary_root
-- FROM sys_role r
-- WHERE r.del_flag = '0' AND r.status = '0' AND r.role_key = 'general_manager'
--   AND @salary_root IS NOT NULL
--   AND NOT EXISTS (
--     SELECT 1 FROM sys_role_menu x WHERE x.role_id = r.role_id AND x.menu_id = @salary_root
--   );
