-- 销售业绩菜单权限配置
-- 主菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('销售业绩', 1, 6, 'salesPerformance', 'system/salesPerformance/index', 1, 0, 'C', '0', '0', 'system:sales:list', 'chart', 'admin', NOW(), '', NULL, '销售业绩管理');

SET @menuId = LAST_INSERT_ID();

-- 按钮权限
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('销售业绩查询', @menuId, 1, '#', '', 1, 0, 'F', '0', '0', 'system:sales:query', '#', 'admin', NOW(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('销售业绩编辑', @menuId, 2, '#', '', 1, 0, 'F', '0', '0', 'system:sales:edit', '#', 'admin', NOW(), '', NULL, '');

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES ('销售业绩删除', @menuId, 3, '#', '', 1, 0, 'F', '0', '0', 'system:sales:remove', '#', 'admin', NOW(), '', NULL, '');
