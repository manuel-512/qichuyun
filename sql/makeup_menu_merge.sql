-- 考勤管理下合并重复的「补卡申请」菜单（保留 2064 及子权限，删除 2094 副本）
-- 执行建议：mysql --default-character-set=utf8mb4 ... （或在会话中 SET NAMES utf8mb4;）
SET NAMES utf8mb4;
-- 1) 在 2064 下增加「补卡审批」按钮（perms: system:makeup:approve）
-- 2) 将原绑定在 2094～2097 的角色权限迁移到 2064 体系
-- 3) 总经理(role_id=2)不分配「新增」2066（不打卡、不补卡；超管 userId=1 仍可通过 isAdmin 在后端新增）
-- menu_id 2284：若已存在同 perms+parent 则跳过插入（可重复执行）

SET @approve_mid := (
  SELECT menu_id FROM sys_menu WHERE parent_id = 2064 AND perms = 'system:makeup:approve' LIMIT 1
);

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT '补卡审批', 2064, 6, '#', '', 1, 0, 'F', '0', '0', 'system:makeup:approve', '#', 'admin', NOW(), '合并补卡菜单-审批按钮'
FROM DUAL WHERE @approve_mid IS NULL;

SET @approve_mid := (
  SELECT menu_id FROM sys_menu WHERE parent_id = 2064 AND perms = 'system:makeup:approve' LIMIT 1
);

-- 有 2094 无 2064 的角色：补上父菜单
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT r.role_id, 2064
FROM sys_role_menu r
WHERE r.menu_id = 2094
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu x WHERE x.role_id = r.role_id AND x.menu_id = 2064);

-- 有 2095 无 2065
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT r.role_id, 2065
FROM sys_role_menu r
WHERE r.menu_id = 2095
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu x WHERE x.role_id = r.role_id AND x.menu_id = 2065);

-- 有 2096 且非总经理：补 2066（新增）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT r.role_id, 2066
FROM sys_role_menu r
WHERE r.menu_id = 2096 AND r.role_id <> 2
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu x WHERE x.role_id = r.role_id AND x.menu_id = 2066);

-- 有 2097：补审批按钮
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT r.role_id, @approve_mid
FROM sys_role_menu r
WHERE r.menu_id = 2097 AND @approve_mid IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu x WHERE x.role_id = r.role_id AND x.menu_id = @approve_mid);

-- 总经理：去掉新增权限（2066、2096）
DELETE FROM sys_role_menu WHERE role_id = 2 AND menu_id IN (2066, 2096);

-- 行政部员工等：若仅有 2094 体系而无 2064 体系，上面已补；再确保行政部员工有 2064/2065/2066
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 4, 2064 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id = 4 AND menu_id = 2064);
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 4, 2065 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id = 4 AND menu_id = 2065);
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 4, 2066 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id = 4 AND menu_id = 2066);

-- 删除重复菜单的角色关联与菜单本身
DELETE FROM sys_role_menu WHERE menu_id IN (2094, 2095, 2096, 2097);
DELETE FROM sys_menu WHERE menu_id IN (2094, 2095, 2096, 2097);
