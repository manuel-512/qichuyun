-- DingTalk attendance migration phase 1.
-- Disable local clock device-risk enforcement while keeping historical data readable.
-- DingTalk native attendance will own device and anti-cheat controls for normal clock-in.

INSERT INTO attendance_config
  (config_name, config_key, config_value, config_type, description, is_enabled, create_by, create_time)
SELECT
  'Local device risk enforcement', 'local_device_risk_enabled', 'false', 'boolean',
  'false disables local trusted-device/main-device/other-user-device blocking for clock-in',
  1, 'admin', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM attendance_config WHERE config_key = 'local_device_risk_enabled'
);

UPDATE attendance_config
SET config_value = 'false',
    description = 'false disables local trusted-device/main-device/other-user-device blocking for clock-in',
    is_enabled = 1,
    update_by = 'admin',
    update_time = NOW()
WHERE config_key = 'local_device_risk_enabled';

INSERT INTO sys_config
  (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT
  'Local trusted device signature required for clock-in',
  'trusted_device_clock_required',
  'false',
  'N',
  'admin',
  SYSDATE(),
  'false means DingTalk/native attendance owns clock device risk'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_config WHERE config_key = 'trusted_device_clock_required'
);

UPDATE sys_config
SET config_value = 'false',
    update_by = 'admin',
    update_time = SYSDATE(),
    remark = 'false means DingTalk/native attendance owns clock device risk'
WHERE config_key = 'trusted_device_clock_required';
