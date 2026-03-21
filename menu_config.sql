-- 客户管理菜单SQL
-- 父菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('客户管理', 0, 4, 'customer', NULL, 1, 0, 'M', '0', '0', '', 'peoples', 'admin', sysdate(), '', NULL, '客户管理目录');

-- 获取刚插入的父菜单ID（假设为2000，实际执行时需要查询获取）
-- SELECT @parent_id := LAST_INSERT_ID();

-- 客户列表菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('客户列表', 2000, 1, 'customer', 'system/customer/index', 1, 0, 'C', '0', '0', 'system:customer:list', 'user', 'admin', sysdate(), '', NULL, '客户列表菜单');

-- 客户列表按钮权限
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('客户查询', 2001, 1, '#', '', 1, 0, 'F', '0', '0', 'system:customer:query', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('客户新增', 2001, 2, '#', '', 1, 0, 'F', '0', '0', 'system:customer:add', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('客户修改', 2001, 3, '#', '', 1, 0, 'F', '0', '0', 'system:customer:edit', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('客户删除', 2001, 4, '#', '', 1, 0, 'F', '0', '0', 'system:customer:remove', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('客户导出', 2001, 5, '#', '', 1, 0, 'F', '0', '0', 'system:customer:export', '#', 'admin', sysdate(), '', NULL, '');

-- 跟进记录菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('跟进记录', 2000, 2, 'follow', 'system/follow/index', 1, 0, 'C', '0', '0', 'system:follow:list', 'edit', 'admin', sysdate(), '', NULL, '跟进记录菜单');

-- 跟进记录按钮权限
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('跟进查询', 2002, 1, '#', '', 1, 0, 'F', '0', '0', 'system:follow:query', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('跟进新增', 2002, 2, '#', '', 1, 0, 'F', '0', '0', 'system:follow:add', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('跟进修改', 2002, 3, '#', '', 1, 0, 'F', '0', '0', 'system:follow:edit', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('跟进删除', 2002, 4, '#', '', 1, 0, 'F', '0', '0', 'system:follow:remove', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('跟进导出', 2002, 5, '#', '', 1, 0, 'F', '0', '0', 'system:follow:export', '#', 'admin', sysdate(), '', NULL, '');

-- 公海池菜单（组件路径修正为customer/pool/index）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('公海池', 2000, 3, 'pool', 'customer/pool/index', 1, 0, 'C', '0', '0', 'system:customer:list', 'star', 'admin', sysdate(), '', NULL, '公海池菜单');

-- 公海池规则配置菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('公海池规则', 2000, 5, 'poolConfig', 'customer/poolConfig/index', 1, 0, 'C', '0', '0', 'system:poolConfig:list', 'tool', 'admin', sysdate(), '', NULL, '公海池规则配置菜单');

-- 公海池规则按钮权限
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('规则查询', 2005, 1, '#', '', 1, 0, 'F', '0', '0', 'system:poolConfig:list', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('规则修改', 2005, 2, '#', '', 1, 0, 'F', '0', '0', 'system:poolConfig:edit', '#', 'admin', sysdate(), '', NULL, '');

-- 客户档案菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('客户档案', 2000, 4, 'archive', 'system/archive/index', 1, 0, 'C', '0', '0', 'system:archive:list', 'documentation', 'admin', sysdate(), '', NULL, '客户档案菜单');

-- 客户档案按钮权限
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('档案查询', 2004, 1, '#', '', 1, 0, 'F', '0', '0', 'system:archive:query', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('档案新增', 2004, 2, '#', '', 1, 0, 'F', '0', '0', 'system:archive:add', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('档案修改', 2004, 3, '#', '', 1, 0, 'F', '0', '0', 'system:archive:edit', '#', 'admin', sysdate(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('档案删除', 2004, 4, '#', '', 1, 0, 'F', '0', '0', 'system:archive:remove', '#', 'admin', sysdate(), '', NULL, '');

-- 注意：执行此SQL前，需要先查询sys_menu表获取父菜单ID，将上面的2000替换为实际的父菜单ID
-- 子菜单的parent_id也需要相应调整（2001, 2002, 2003, 2004）
