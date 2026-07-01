-- Customer AI menu under Customer Management.

START TRANSACTION;

INSERT INTO sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component,
    query, route_name, is_frame, is_cache, menu_type, visible, status,
    perms, icon, create_by, create_time, update_by, update_time, remark
)
SELECT
    3004, CONVERT(UNHEX('e5aea2e688b74149e58886e69e90') USING utf8mb4), 2107, 6, 'ai', 'system/customer/ai/index',
    '', '', 1, 0, 'C', '0', '0',
    'system:customer:list', 'magic-stick', 'admin', NOW(), '', NULL, CONVERT(UNHEX('e5aea2e688b74149e58886e69e90e88f9ce58d95') USING utf8mb4)
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu WHERE menu_id = 3004 OR component = 'system/customer/ai/index'
);

UPDATE sys_menu
SET menu_name = CONVERT(UNHEX('e5aea2e688b74149e58886e69e90') USING utf8mb4),
    parent_id = 2107,
    order_num = 6,
    path = 'ai',
    component = 'system/customer/ai/index',
    menu_type = 'C',
    visible = '0',
    status = '0',
    perms = 'system:customer:list',
    icon = 'magic-stick',
    remark = CONVERT(UNHEX('e5aea2e688b74149e58886e69e90e88f9ce58d95') USING utf8mb4)
WHERE menu_id = 3004;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT rm.role_id, 3004
FROM sys_role_menu rm
WHERE rm.menu_id = 2108
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_menu existing
      WHERE existing.role_id = rm.role_id
        AND existing.menu_id = 3004
  );

COMMIT;
