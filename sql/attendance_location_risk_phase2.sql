SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS add_attendance_location_risk_column;
DROP PROCEDURE IF EXISTS add_attendance_location_risk_index;

DELIMITER //

CREATE PROCEDURE add_attendance_location_risk_column(
    IN p_column_name VARCHAR(64),
    IN p_column_definition TEXT,
    IN p_after_column VARCHAR(64)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'attendance_location_risk'
          AND COLUMN_NAME = p_column_name
    ) THEN
        SET @alter_sql = CONCAT(
            'ALTER TABLE attendance_location_risk ADD COLUMN `',
            p_column_name,
            '` ',
            p_column_definition,
            IF(p_after_column IS NULL OR p_after_column = '', '', CONCAT(' AFTER `', p_after_column, '`'))
        );
        PREPARE stmt FROM @alter_sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END//

CREATE PROCEDURE add_attendance_location_risk_index(
    IN p_index_name VARCHAR(64),
    IN p_index_definition TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'attendance_location_risk'
          AND INDEX_NAME = p_index_name
    ) THEN
        SET @alter_sql = CONCAT('ALTER TABLE attendance_location_risk ADD INDEX `', p_index_name, '` ', p_index_definition);
        PREPARE stmt FROM @alter_sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END//

DELIMITER ;

CALL add_attendance_location_risk_column('wifi_ssid', 'VARCHAR(128) NULL', 'distance_to_company');
CALL add_attendance_location_risk_column('wifi_bssid', 'VARCHAR(64) NULL', 'wifi_ssid');
CALL add_attendance_location_risk_column('network_type', 'VARCHAR(32) NULL', 'wifi_bssid');
CALL add_attendance_location_risk_column('client_ip', 'VARCHAR(64) NULL', 'network_type');
CALL add_attendance_location_risk_column('office_ip_matched', 'TINYINT DEFAULT NULL', 'client_ip');
CALL add_attendance_location_risk_column('client_time_millis', 'BIGINT NULL', 'office_ip_matched');
CALL add_attendance_location_risk_column('timezone_offset_minutes', 'INT NULL', 'client_time_millis');
CALL add_attendance_location_risk_column('clock_skew_seconds', 'INT NULL', 'timezone_offset_minutes');

CALL add_attendance_location_risk_index('idx_alr_network_type', '(network_type)');
CALL add_attendance_location_risk_index('idx_alr_client_ip', '(client_ip)');

DROP PROCEDURE IF EXISTS add_attendance_location_risk_column;
DROP PROCEDURE IF EXISTS add_attendance_location_risk_index;

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '办公 Wi-Fi SSID 白名单', 'attendance_office_wifi_ssids', '', 'Y', 'admin', SYSDATE(), '多个 SSID 用英文逗号分隔；为空时不启用 Wi-Fi 白名单判断'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_office_wifi_ssids');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '办公 Wi-Fi BSSID 白名单', 'attendance_office_wifi_bssids', '', 'Y', 'admin', SYSDATE(), '多个 BSSID 用英文逗号分隔；为空时不启用 BSSID 判断'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_office_wifi_bssids');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '办公 IP 规则', 'attendance_office_ip_patterns', '', 'Y', 'admin', SYSDATE(), '支持精确 IP、前缀通配如 192.168.1.*、CIDR 如 10.0.0.0/24；为空时不启用 IP 判断'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_office_ip_patterns');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '定位距离复核阈值', 'attendance_location_distance_review_meters', '300', 'Y', 'admin', SYSDATE(), '距离公司超过该米数时进入位置风险复核观察'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_location_distance_review_meters');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '定位距离高风险阈值', 'attendance_location_distance_block_meters', '1000', 'Y', 'admin', SYSDATE(), '距离公司超过该米数时标记为高位置风险；默认不直接阻断打卡'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_location_distance_block_meters');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '设备时间复核阈值', 'attendance_device_time_review_seconds', '60', 'Y', 'admin', SYSDATE(), '客户端时间与服务端时间偏差超过该秒数时进入观察'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_device_time_review_seconds');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '设备时间高风险阈值', 'attendance_device_time_block_seconds', '300', 'Y', 'admin', SYSDATE(), '客户端时间与服务端时间偏差超过该秒数时标记为高风险；默认不直接阻断打卡'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_device_time_block_seconds');
