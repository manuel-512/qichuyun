-- DingTalk attendance migration phase 6.
-- Web menu entries and H5 JSAPI config key.

SET NAMES utf8mb4;

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk agent id', 'dingtalk_agent_id', '', 'N', 'admin', SYSDATE(),
       'DingTalk internal app AgentId, used by H5 JSAPI auth'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_agent_id');

SET @attendance_menu_id := (
    SELECT menu_id
    FROM sys_menu
    WHERE parent_id = 0
      AND menu_name IN ('考勤管理', '鑰冨嫟绠＄悊')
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
    '钉钉考勤', @attendance_menu_id, 70, 'dingtalkAttendance', 'system/dingtalkAttendance/index', NULL, 'DingTalkAttendance',
    1, 0, 'C', '0', '0', 'system:dingtalkAttendance:list', 'guide',
    'admin', SYSDATE(), '', NULL, 'DingTalk attendance sync and raw data workspace'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu
    WHERE component = 'system/dingtalkAttendance/index'
       OR perms = 'system:dingtalkAttendance:list'
);

INSERT INTO sys_menu (
    menu_name, parent_id, order_num, path, component, query, route_name,
    is_frame, is_cache, menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark
)
SELECT
    '轨迹中断审核', @attendance_menu_id, 71, 'attendanceTrack', 'system/attendanceTrack/index', NULL, 'AttendanceTrack',
    1, 0, 'C', '0', '0', 'system:attendanceTrack:list', 'map',
    'admin', SYSDATE(), '', NULL, 'DingTalk H5 attendance track session review'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu
    WHERE component = 'system/attendanceTrack/index'
       OR perms = 'system:attendanceTrack:list'
);
