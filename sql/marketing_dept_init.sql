-- =============================================
-- 企宣部初始化脚本（部门/岗位/角色/用户）
-- 执行库：ry-vue
-- 说明：按当前系统已有行政部/招商部风格新增企宣部主管与员工（最多2个用户）
-- =============================================

START TRANSACTION;

-- 1) 部门：企宣部（挂在起初园区管理 dept_id=100 下）
INSERT INTO sys_dept (dept_id, parent_id, ancestors, dept_name, order_num, leader, phone, email, status, del_flag, create_by, create_time, update_by, update_time)
SELECT 104, 100, '0,100', '企宣部', 4, '待定', '13800000000', 'qixuan@qichuyun.com', '0', '0', 'admin', NOW(), '', NULL
WHERE NOT EXISTS (SELECT 1 FROM sys_dept WHERE dept_id = 104 OR dept_name = '企宣部');

-- 2) 岗位：企宣部主管 / 企宣部员工
INSERT INTO sys_post (post_id, post_code, post_name, post_sort, status, create_by, create_time, update_by, update_time, remark)
SELECT 5, 'qixuan_manager', '企宣部主管', 5, '0', 'admin', NOW(), '', NULL, '企宣部岗位'
WHERE NOT EXISTS (SELECT 1 FROM sys_post WHERE post_id = 5 OR post_code = 'qixuan_manager');

INSERT INTO sys_post (post_id, post_code, post_name, post_sort, status, create_by, create_time, update_by, update_time, remark)
SELECT 6, 'qixuan_staff', '企宣部员工', 6, '0', 'admin', NOW(), '', NULL, '企宣部岗位'
WHERE NOT EXISTS (SELECT 1 FROM sys_post WHERE post_id = 6 OR post_code = 'qixuan_staff');

-- 3) 角色：企宣部主管 / 企宣部员工
INSERT INTO sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, update_by, update_time, remark)
SELECT 10, '企宣部主管', 'promo_manager', 9, '1', 1, 1, '0', '0', 'admin', NOW(), '', NULL, '企宣部主管角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_id = 10 OR role_key = 'promo_manager');

INSERT INTO sys_role (role_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, update_by, update_time, remark)
SELECT 11, '企宣部员工', 'promo_staff', 10, '2', 1, 1, '0', '0', 'admin', NOW(), '', NULL, '企宣部员工角色'
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_id = 11 OR role_key = 'promo_staff');

-- 4) 角色菜单映射（先复制招商部权限，后续2.2再挂“运营管理”新菜单）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 10, rm.menu_id
FROM sys_role_menu rm
WHERE rm.role_id = 5
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu x WHERE x.role_id = 10 AND x.menu_id = rm.menu_id);

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 11, rm.menu_id
FROM sys_role_menu rm
WHERE rm.role_id = 6
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu x WHERE x.role_id = 11 AND x.menu_id = rm.menu_id);

-- 5) 用户（默认密码哈希沿用现有admin哈希；如需改密请在系统用户管理中重置）
INSERT INTO sys_user (dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, login_ip, login_date, pwd_update_date, create_by, create_time, update_by, update_time, remark)
SELECT 104, 'qixuan_manager', '企宣主管', '00', 'qixuan_manager@qichuyun.com', '13800000001', '0', '',
       '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2',
       '0', '0', '', NULL, NOW(), 'admin', NOW(), '', NULL, '企宣部主管账号'
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'qixuan_manager');

INSERT INTO sys_user (dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, login_ip, login_date, pwd_update_date, create_by, create_time, update_by, update_time, remark)
SELECT 104, 'qixuan_staff', '企宣员工', '00', 'qixuan_staff@qichuyun.com', '13800000002', '0', '',
       '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2',
       '0', '0', '', NULL, NOW(), 'admin', NOW(), '', NULL, '企宣部员工账号'
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'qixuan_staff');

-- 6) 用户-岗位映射
INSERT INTO sys_user_post (user_id, post_id)
SELECT u.user_id, 5
FROM sys_user u
WHERE u.user_name = 'qixuan_manager'
  AND NOT EXISTS (SELECT 1 FROM sys_user_post up WHERE up.user_id = u.user_id AND up.post_id = 5);

INSERT INTO sys_user_post (user_id, post_id)
SELECT u.user_id, 6
FROM sys_user u
WHERE u.user_name = 'qixuan_staff'
  AND NOT EXISTS (SELECT 1 FROM sys_user_post up WHERE up.user_id = u.user_id AND up.post_id = 6);

-- 7) 用户-角色映射
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.user_id, 10
FROM sys_user u
WHERE u.user_name = 'qixuan_manager'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = 10);

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.user_id, 11
FROM sys_user u
WHERE u.user_name = 'qixuan_staff'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = 11);

COMMIT;

-- 8) 结果检查
SELECT dept_id, parent_id, dept_name, order_num, status FROM sys_dept WHERE dept_name = '企宣部';
SELECT role_id, role_name, role_key, role_sort, status FROM sys_role WHERE role_key IN ('promo_manager', 'promo_staff') ORDER BY role_id;
SELECT user_id, user_name, nick_name, dept_id, status FROM sys_user WHERE user_name IN ('qixuan_manager', 'qixuan_staff') ORDER BY user_id;
