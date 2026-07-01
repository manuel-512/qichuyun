-- 插入年假额度配置记录
INSERT INTO sys_attendance_config (config_name, config_key, config_value, config_type, description, is_enabled, create_time)
VALUES ('年假额度', 'annual_leave_days', '5', 'number', '员工每年的带薪年假天数', 1, NOW());

