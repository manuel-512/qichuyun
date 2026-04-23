-- Customer AI menu under Customer Management
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (3004, '客户AI分析', 2107, 6, 'ai', 'system/customer/ai/index', 1, 0, 'C', '0', '0', 'system:customer:list', 'magic-stick', 'admin', sysdate(), '', NULL, '客户AI分析菜单');
