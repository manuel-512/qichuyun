SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS add_trusted_device_column;
DROP PROCEDURE IF EXISTS add_trusted_device_index;

DELIMITER //

CREATE PROCEDURE add_trusted_device_column(
    IN p_column_name VARCHAR(64),
    IN p_column_definition TEXT,
    IN p_after_column VARCHAR(64)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'user_trusted_device'
          AND COLUMN_NAME = p_column_name
    ) THEN
        SET @alter_sql = CONCAT(
            'ALTER TABLE user_trusted_device ADD COLUMN `',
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

CREATE PROCEDURE add_trusted_device_index(
    IN p_index_name VARCHAR(64),
    IN p_index_definition TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'user_trusted_device'
          AND INDEX_NAME = p_index_name
    ) THEN
        SET @alter_sql = CONCAT('ALTER TABLE user_trusted_device ADD INDEX `', p_index_name, '` ', p_index_definition);
        PREPARE stmt FROM @alter_sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END//

DELIMITER ;

CALL add_trusted_device_column('install_id', 'VARCHAR(64) NULL COMMENT ''app install id; changes after reinstall''', 'app_version');
CALL add_trusted_device_column('device_fingerprint_hash', 'CHAR(64) NULL COMMENT ''sha256 hash of stable device fingerprint''', 'install_id');
CALL add_trusted_device_column('recover_from_device_id', 'VARCHAR(64) NULL COMMENT ''old trusted device id when automatically recovered''', 'device_fingerprint_hash');
CALL add_trusted_device_column('recovery_type', 'VARCHAR(40) NULL COMMENT ''reinstall/fingerprint recovery type''', 'recover_from_device_id');

CALL add_trusted_device_index('idx_trusted_device_fingerprint', '(device_fingerprint_hash)');
CALL add_trusted_device_index('idx_trusted_device_install', '(install_id)');
CALL add_trusted_device_index('idx_trusted_device_user_bind', '(user_id, bind_time)');

DROP PROCEDURE IF EXISTS add_trusted_device_column;
DROP PROCEDURE IF EXISTS add_trusted_device_index;

INSERT INTO sys_config(config_name, config_key, config_value, config_type, create_by, create_time, update_by, update_time, remark)
SELECT '可信设备自动恢复策略', 'trusted_device_recover_requires_fingerprint', 'true', 'Y', 'admin', SYSDATE(), '', NULL, 'true means reinstall recovery requires same stable device fingerprint'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'trusted_device_recover_requires_fingerprint');
