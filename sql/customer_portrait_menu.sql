-- 客户画像统计菜单，挂在“客户管理”下。

SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component,
    query, route_name, is_frame, is_cache, menu_type, visible, status,
    perms, icon, create_by, create_time, update_by, update_time, remark
)
SELECT
    3005, '客户画像', 2107, 7, 'portrait', 'system/customer/portrait/index',
    '', '', 1, 0, 'C', '0', '0',
    'system:customer:list', 'chart', 'admin', NOW(), '', NULL, '客户画像统计菜单'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu WHERE menu_id = 3005 OR component = 'system/customer/portrait/index'
);

UPDATE sys_menu
SET menu_name = '客户画像',
    parent_id = 2107,
    order_num = 7,
    path = 'portrait',
    component = 'system/customer/portrait/index',
    menu_type = 'C',
    visible = '0',
    status = '0',
    perms = 'system:customer:list',
    icon = 'chart',
    remark = '客户画像统计菜单'
WHERE menu_id = 3005;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT rm.role_id, 3005
FROM sys_role_menu rm
WHERE rm.menu_id = 2108
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_menu existing
      WHERE existing.role_id = rm.role_id
        AND existing.menu_id = 3005
  );

COMMIT;

