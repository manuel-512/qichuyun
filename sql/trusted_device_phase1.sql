-- Trusted device binding and challenge verification tables.
-- ASCII-only DDL to avoid console/client charset surprises.

CREATE TABLE IF NOT EXISTS user_trusted_device (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'primary key',
  user_id BIGINT NOT NULL COMMENT 'user id',
  device_id VARCHAR(64) NOT NULL COMMENT 'server generated trusted device id',
  public_key TEXT NOT NULL COMMENT 'device public key, base64 encoded X509',
  public_key_hash CHAR(64) NOT NULL COMMENT 'sha256 hash of public key',
  key_algorithm VARCHAR(32) NOT NULL DEFAULT 'EC' COMMENT 'key algorithm',
  platform VARCHAR(32) DEFAULT NULL COMMENT 'platform',
  device_model VARCHAR(120) DEFAULT NULL COMMENT 'device model',
  app_version VARCHAR(50) DEFAULT NULL COMMENT 'app version',
  status VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/active/review/blocked/replaced',
  is_primary TINYINT NOT NULL DEFAULT 0 COMMENT 'primary device flag',
  bind_time DATETIME NOT NULL COMMENT 'bind time',
  activated_time DATETIME DEFAULT NULL COMMENT 'activated time',
  last_seen_time DATETIME DEFAULT NULL COMMENT 'last seen time',
  last_clock_time DATETIME DEFAULT NULL COMMENT 'last clock time',
  bind_ip VARCHAR(64) DEFAULT NULL COMMENT 'bind ip',
  last_ip VARCHAR(64) DEFAULT NULL COMMENT 'last ip',
  risk_score INT DEFAULT 0 COMMENT 'risk score',
  risk_reason VARCHAR(500) DEFAULT NULL COMMENT 'risk reason',
  create_time DATETIME DEFAULT NULL COMMENT 'create time',
  update_time DATETIME DEFAULT NULL COMMENT 'update time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_trusted_device_id (device_id),
  -- Same physical phone may be reused by different employees; public_key_hash stays unique only while one key pair is active.
  UNIQUE KEY uk_trusted_device_public_hash (public_key_hash),
  KEY idx_trusted_device_user (user_id),
  KEY idx_trusted_device_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='trusted clock device';

CREATE TABLE IF NOT EXISTS device_challenge (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'primary key',
  challenge_id VARCHAR(64) NOT NULL COMMENT 'challenge id',
  user_id BIGINT NOT NULL COMMENT 'user id',
  device_id VARCHAR(64) NOT NULL COMMENT 'device id',
  challenge VARCHAR(256) NOT NULL COMMENT 'random challenge',
  purpose VARCHAR(32) NOT NULL DEFAULT 'clock' COMMENT 'bind/clock/login',
  expires_at DATETIME NOT NULL COMMENT 'expires at',
  used TINYINT NOT NULL DEFAULT 0 COMMENT 'used flag',
  used_time DATETIME DEFAULT NULL COMMENT 'used time',
  create_time DATETIME DEFAULT NULL COMMENT 'create time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_device_challenge_id (challenge_id),
  KEY idx_device_challenge_device (device_id),
  KEY idx_device_challenge_user (user_id),
  KEY idx_device_challenge_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='trusted device challenge';

CREATE TABLE IF NOT EXISTS user_device_event_log (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT 'primary key',
  user_id BIGINT DEFAULT NULL COMMENT 'user id',
  device_id VARCHAR(64) DEFAULT NULL COMMENT 'device id',
  event_type VARCHAR(40) NOT NULL COMMENT 'event type',
  result VARCHAR(20) NOT NULL COMMENT 'event result',
  ip VARCHAR(64) DEFAULT NULL COMMENT 'ip',
  user_agent VARCHAR(255) DEFAULT NULL COMMENT 'user agent',
  risk_score INT DEFAULT 0 COMMENT 'risk score',
  remark VARCHAR(500) DEFAULT NULL COMMENT 'remark',
  create_time DATETIME DEFAULT NULL COMMENT 'create time',
  PRIMARY KEY (id),
  KEY idx_device_event_user (user_id),
  KEY idx_device_event_device (device_id),
  KEY idx_device_event_type (event_type),
  KEY idx_device_event_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='trusted device event log';

INSERT INTO sys_config(config_name, config_key, config_value, config_type, create_by, create_time, update_by, update_time, remark)
SELECT 'Trusted device signature required for clock-in', 'trusted_device_clock_required', 'false', 'N', 'admin', SYSDATE(), '', NULL, 'false means compatible logging mode, true means mandatory signature verification'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'trusted_device_clock_required');
