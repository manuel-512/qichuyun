SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS attendance_location_risk (
    id BIGINT NOT NULL AUTO_INCREMENT,
    record_id BIGINT NULL,
    employee_id BIGINT NOT NULL,
    employee_name VARCHAR(64) NULL,
    dept_id BIGINT NULL,
    dept_name VARCHAR(64) NULL,
    clock_time DATETIME NOT NULL,
    gps_lat DECIMAL(10,6) NULL,
    gps_lng DECIMAL(10,6) NULL,
    address VARCHAR(500) NULL,
    gps_accuracy DECIMAL(10,2) NULL,
    gps_speed DECIMAL(10,2) NULL,
    gps_altitude DECIMAL(10,2) NULL,
    provider VARCHAR(40) NULL,
    client_mocked TINYINT DEFAULT 0,
    developer_mode TINYINT DEFAULT 0,
    mock_location_enabled TINYINT DEFAULT 0,
    sample_count INT DEFAULT 0,
    location_stable TINYINT DEFAULT 0,
    max_jump_distance DECIMAL(10,2) NULL,
    max_speed_mps DECIMAL(10,2) NULL,
    distance_to_company DECIMAL(10,2) NULL,
    risk_score INT DEFAULT 0,
    risk_level VARCHAR(20) DEFAULT 'low',
    risk_flags VARCHAR(500) NULL,
    risk_reason VARCHAR(500) NULL,
    decision VARCHAR(20) DEFAULT 'observe',
    process_status VARCHAR(20) DEFAULT 'pending',
    process_by BIGINT NULL,
    process_time DATETIME NULL,
    process_remark VARCHAR(500) NULL,
    trusted_device_id VARCHAR(64) NULL,
    app_platform VARCHAR(32) NULL,
    app_version VARCHAR(50) NULL,
    client_payload TEXT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NULL,
    PRIMARY KEY (id),
    KEY idx_alr_record_id (record_id),
    KEY idx_alr_employee_time (employee_id, clock_time),
    KEY idx_alr_risk_level (risk_level),
    KEY idx_alr_process_status (process_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '定位风控开关', 'attendance_location_risk_enabled', 'true', 'Y', 'admin', SYSDATE(), 'Enable location risk observe records'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_location_risk_enabled');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '定位风控模式', 'attendance_location_risk_mode', 'observe', 'Y', 'admin', SYSDATE(), 'observe/review/block, default observe does not block clock-in'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_location_risk_mode');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '定位风控复核分', 'attendance_location_risk_review_score', '70', 'Y', 'admin', SYSDATE(), 'Risk score threshold for manual review'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_location_risk_review_score');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '定位风控拦截分', 'attendance_location_risk_block_score', '100', 'Y', 'admin', SYSDATE(), 'Risk score threshold for block mode'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'attendance_location_risk_block_score');
