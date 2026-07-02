SET NAMES utf8mb4;

SET @attendance_menu_id := (
    SELECT menu_id
    FROM sys_menu
    WHERE menu_name = '考勤管理' AND parent_id = 0
    ORDER BY menu_id
    LIMIT 1
);

SET @attendance_menu_id := IFNULL(@attendance_menu_id, 1);

INSERT INTO sys_menu (
    menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
)
SELECT
    '主考勤设备', @attendance_menu_id, 4, 'trustedDevice', 'system/trustedDevice/index', NULL, 'TrustedDevice',
    1, 0, 'C', '0', '0', 'system:trustedDevice:list', 'phone',
    'admin', SYSDATE(), '', NULL, '主考勤设备管理菜单'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_menu
    WHERE component = 'system/trustedDevice/index'
       OR perms = 'system:trustedDevice:list'
);

SET @trusted_device_menu_id := (
    SELECT menu_id
    FROM sys_menu
    WHERE component = 'system/trustedDevice/index'
       OR perms = 'system:trustedDevice:list'
    ORDER BY menu_id
    LIMIT 1
);

INSERT INTO sys_menu (
    menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
)
SELECT
    '设备查询', @trusted_device_menu_id, 1, '#', '', NULL, '',
    1, 0, 'F', '0', '0', 'system:trustedDevice:query', '#',
    'admin', SYSDATE(), '', NULL, ''
FROM DUAL
WHERE @trusted_device_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:trustedDevice:query');

INSERT INTO sys_menu (
    menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
)
SELECT
    '设备确认', @trusted_device_menu_id, 2, '#', '', NULL, '',
    1, 0, 'F', '0', '0', 'system:trustedDevice:edit', '#',
    'admin', SYSDATE(), '', NULL, ''
FROM DUAL
WHERE @trusted_device_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:trustedDevice:edit');
