-- Extend the clock-out window without changing the actual work end time.
-- work_end_time remains 17:30 and is still used by early-leave checks and GPS tracking.

INSERT INTO attendance_config
  (config_name, config_key, config_value, config_type, description, is_enabled, create_by, create_time)
SELECT
  'Clock-out start time', 'clock_out_start_time', '"17:00"', 'time',
  'Earliest allowed clock-out time. Clocking out before work_end_time is still early leave.',
  1, 'admin', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM attendance_config WHERE config_key = 'clock_out_start_time'
);

INSERT INTO attendance_config
  (config_name, config_key, config_value, config_type, description, is_enabled, create_by, create_time)
SELECT
  'Clock-out end time', 'clock_out_end_time', '"21:00"', 'time',
  'Latest allowed clock-out time. Used by clock-out window and evening absence deadline.',
  1, 'admin', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM attendance_config WHERE config_key = 'clock_out_end_time'
);

UPDATE attendance_config
SET config_value = '"17:00"',
    description = 'Earliest allowed clock-out time. Clocking out before work_end_time is still early leave.',
    is_enabled = 1,
    update_by = 'admin',
    update_time = NOW()
WHERE config_key = 'clock_out_start_time';

UPDATE attendance_config
SET config_value = '"21:00"',
    description = 'Latest allowed clock-out time. Used by clock-out window and evening absence deadline.',
    is_enabled = 1,
    update_by = 'admin',
    update_time = NOW()
WHERE config_key = 'clock_out_end_time';

UPDATE sys_job
SET cron_expression = '0 35 21 * * ?',
    update_by = 'admin',
    update_time = NOW()
WHERE invoke_target IN ('attendanceTask.markEveningAbsence()', 'attendanceTask.markEveningAbsence');
