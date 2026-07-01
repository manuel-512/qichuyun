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
    '定位风险', @attendance_menu_id, 5, 'locationRisk', 'system/locationRisk/index', NULL, 'LocationRisk',
    1, 0, 'C', '0', '0', 'system:locationRisk:list', 'map',
    'admin', SYSDATE(), '', NULL, '定位风险记录菜单'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_menu
    WHERE component = 'system/locationRisk/index'
       OR perms = 'system:locationRisk:list'
);

SET @location_risk_menu_id := (
    SELECT menu_id
    FROM sys_menu
    WHERE component = 'system/locationRisk/index'
       OR perms = 'system:locationRisk:list'
    ORDER BY menu_id
    LIMIT 1
);

INSERT INTO sys_menu (
    menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
)
SELECT
    '风险查询', @location_risk_menu_id, 1, '#', '', NULL, '',
    1, 0, 'F', '0', '0', 'system:locationRisk:query', '#',
    'admin', SYSDATE(), '', NULL, ''
FROM DUAL
WHERE @location_risk_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:locationRisk:query');

INSERT INTO sys_menu (
    menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
)
SELECT
    '风险处理', @location_risk_menu_id, 2, '#', '', NULL, '',
    1, 0, 'F', '0', '0', 'system:locationRisk:edit', '#',
    'admin', SYSDATE(), '', NULL, ''
FROM DUAL
WHERE @location_risk_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:locationRisk:edit');

INSERT INTO sys_menu (
    menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
)
SELECT
    '风险删除', @location_risk_menu_id, 3, '#', '', NULL, '',
    1, 0, 'F', '0', '0', 'system:locationRisk:remove', '#',
    'admin', SYSDATE(), '', NULL, ''
FROM DUAL
WHERE @location_risk_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'system:locationRisk:remove');
