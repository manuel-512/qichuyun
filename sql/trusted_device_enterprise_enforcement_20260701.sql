-- 企业主考勤设备约束加固
-- 执行前先确认下面两个检查没有返回数据；如果有返回数据，需要先由管理员处理重复主设备。

SELECT user_id, COUNT(*) AS primary_count
FROM user_trusted_device
WHERE status = 'active' AND is_primary = 1
GROUP BY user_id
HAVING COUNT(*) > 1;

SELECT device_fingerprint_hash, COUNT(DISTINCT user_id) AS user_count
FROM user_trusted_device
WHERE status = 'active'
  AND is_primary = 1
  AND device_fingerprint_hash IS NOT NULL
  AND device_fingerprint_hash <> ''
GROUP BY device_fingerprint_hash
HAVING COUNT(DISTINCT user_id) > 1;

DELIMITER $$

DROP PROCEDURE IF EXISTS add_trusted_device_enterprise_constraints $$
CREATE PROCEDURE add_trusted_device_enterprise_constraints()
BEGIN
  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user_trusted_device'
      AND COLUMN_NAME = 'active_primary_user_id'
  ) THEN
    ALTER TABLE user_trusted_device
      ADD COLUMN active_primary_user_id BIGINT
      GENERATED ALWAYS AS (
        CASE WHEN status = 'active' AND is_primary = 1 THEN user_id ELSE NULL END
      ) STORED COMMENT 'active主设备员工唯一约束辅助列';
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user_trusted_device'
      AND COLUMN_NAME = 'active_primary_fingerprint_hash'
  ) THEN
    ALTER TABLE user_trusted_device
      ADD COLUMN active_primary_fingerprint_hash VARCHAR(64)
      GENERATED ALWAYS AS (
        CASE
          WHEN status = 'active' AND is_primary = 1
            AND device_fingerprint_hash IS NOT NULL
            AND device_fingerprint_hash <> ''
          THEN device_fingerprint_hash
          ELSE NULL
        END
      ) STORED COMMENT 'active主设备指纹唯一约束辅助列';
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user_trusted_device'
      AND INDEX_NAME = 'uk_trusted_device_active_primary_user'
  ) THEN
    ALTER TABLE user_trusted_device
      ADD UNIQUE KEY uk_trusted_device_active_primary_user (active_primary_user_id);
  END IF;

  IF NOT EXISTS (
    SELECT 1
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user_trusted_device'
      AND INDEX_NAME = 'uk_trusted_device_active_primary_fingerprint'
  ) THEN
    ALTER TABLE user_trusted_device
      ADD UNIQUE KEY uk_trusted_device_active_primary_fingerprint (active_primary_fingerprint_hash);
  END IF;
END $$

CALL add_trusted_device_enterprise_constraints() $$
DROP PROCEDURE IF EXISTS add_trusted_device_enterprise_constraints $$

DROP PROCEDURE IF EXISTS add_attendance_record_trusted_device_columns $$
CREATE PROCEDURE add_attendance_record_trusted_device_columns()
BEGIN
  IF EXISTS (
    SELECT 1
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'attendance_record'
  ) THEN
    IF NOT EXISTS (
      SELECT 1
      FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'attendance_record'
        AND COLUMN_NAME = 'trusted_device_id'
    ) THEN
      ALTER TABLE attendance_record
        ADD COLUMN trusted_device_id VARCHAR(64) NULL COMMENT '可信设备ID' AFTER clock_request_id;
    END IF;

    IF NOT EXISTS (
      SELECT 1
      FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'attendance_record'
        AND COLUMN_NAME = 'trusted_challenge_id'
    ) THEN
      ALTER TABLE attendance_record
        ADD COLUMN trusted_challenge_id VARCHAR(64) NULL COMMENT '可信设备挑战ID' AFTER trusted_device_id;
    END IF;

    IF NOT EXISTS (
      SELECT 1
      FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE()
        AND TABLE_NAME = 'attendance_record'
        AND COLUMN_NAME = 'trusted_signature'
    ) THEN
      ALTER TABLE attendance_record
        ADD COLUMN trusted_signature TEXT NULL COMMENT '可信设备签名' AFTER trusted_challenge_id;
    END IF;
  END IF;
END $$

CALL add_attendance_record_trusted_device_columns() $$
DROP PROCEDURE IF EXISTS add_attendance_record_trusted_device_columns $$

DELIMITER ;
