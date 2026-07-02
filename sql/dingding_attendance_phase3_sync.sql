-- DingTalk attendance migration phase 3.
-- Raw DingTalk attendance/approval sync foundation. Keep final attendance decisions in local rules.

CREATE TABLE IF NOT EXISTS dingtalk_user_binding (
  id bigint NOT NULL AUTO_INCREMENT COMMENT 'binding id',
  user_id bigint NOT NULL COMMENT 'local sys_user.user_id',
  corp_id varchar(128) NOT NULL DEFAULT 'default' COMMENT 'DingTalk corp id',
  ding_userid varchar(128) NOT NULL COMMENT 'DingTalk userId',
  unionid varchar(128) DEFAULT NULL COMMENT 'DingTalk unionId',
  mobile varchar(30) DEFAULT NULL COMMENT 'mobile',
  ding_name varchar(64) DEFAULT NULL COMMENT 'DingTalk name snapshot',
  active_flag tinyint NOT NULL DEFAULT 1 COMMENT '1 active, 0 disabled',
  bind_time datetime DEFAULT NULL COMMENT 'bind time',
  last_sync_time datetime DEFAULT NULL COMMENT 'last sync time',
  remark varchar(500) DEFAULT NULL COMMENT 'remark',
  create_time datetime DEFAULT NULL COMMENT 'create time',
  update_time datetime DEFAULT NULL COMMENT 'update time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dingtalk_binding_user (user_id),
  UNIQUE KEY uk_dingtalk_binding_ding (corp_id, ding_userid),
  KEY idx_dingtalk_binding_mobile (mobile)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DingTalk user binding';

CREATE TABLE IF NOT EXISTS dingtalk_attendance_raw (
  id bigint NOT NULL AUTO_INCREMENT COMMENT 'raw record id',
  record_key varchar(128) NOT NULL COMMENT 'stable dedupe key',
  user_id bigint DEFAULT NULL COMMENT 'local sys_user.user_id',
  corp_id varchar(128) NOT NULL DEFAULT 'default' COMMENT 'DingTalk corp id',
  ding_userid varchar(128) NOT NULL COMMENT 'DingTalk userId',
  check_type varchar(32) DEFAULT NULL COMMENT 'OnDuty/OffDuty',
  source_type varchar(32) DEFAULT NULL COMMENT 'DingTalk sourceType',
  time_result varchar(32) DEFAULT NULL COMMENT 'DingTalk time result',
  location_result varchar(32) DEFAULT NULL COMMENT 'DingTalk location result',
  approve_id varchar(128) DEFAULT NULL COMMENT 'DingTalk approve id',
  proc_inst_id varchar(128) DEFAULT NULL COMMENT 'DingTalk process instance id',
  user_check_time datetime DEFAULT NULL COMMENT 'actual check time',
  base_check_time datetime DEFAULT NULL COMMENT 'base check time',
  work_date date DEFAULT NULL COMMENT 'work date',
  gps_lat decimal(10,7) DEFAULT NULL COMMENT 'latitude',
  gps_lng decimal(10,7) DEFAULT NULL COMMENT 'longitude',
  address varchar(500) DEFAULT NULL COMMENT 'address',
  device_id varchar(128) DEFAULT NULL COMMENT 'DingTalk device id',
  sync_log_id bigint DEFAULT NULL COMMENT 'sync log id',
  raw_payload varchar(4000) DEFAULT NULL COMMENT 'raw DingTalk payload',
  create_time datetime DEFAULT NULL COMMENT 'create time',
  update_time datetime DEFAULT NULL COMMENT 'update time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dingtalk_att_raw_key (record_key),
  KEY idx_dingtalk_att_user_time (user_id, user_check_time),
  KEY idx_dingtalk_att_ding_time (corp_id, ding_userid, user_check_time),
  KEY idx_dingtalk_att_work_date (work_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DingTalk attendance raw records';

CREATE TABLE IF NOT EXISTS dingtalk_approval_raw (
  id bigint NOT NULL AUTO_INCREMENT COMMENT 'raw approval id',
  corp_id varchar(128) NOT NULL DEFAULT 'default' COMMENT 'DingTalk corp id',
  process_instance_id varchar(128) NOT NULL COMMENT 'process instance id',
  process_code varchar(128) DEFAULT NULL COMMENT 'process code',
  title varchar(200) DEFAULT NULL COMMENT 'approval title',
  ding_userid varchar(128) DEFAULT NULL COMMENT 'originator DingTalk userId',
  user_id bigint DEFAULT NULL COMMENT 'local sys_user.user_id',
  status varchar(32) DEFAULT NULL COMMENT 'approval status',
  result varchar(32) DEFAULT NULL COMMENT 'approval result',
  start_time datetime DEFAULT NULL COMMENT 'start time',
  finish_time datetime DEFAULT NULL COMMENT 'finish time',
  sync_log_id bigint DEFAULT NULL COMMENT 'sync log id',
  local_biz_type varchar(32) DEFAULT NULL COMMENT 'leave/day_off/makeup',
  local_biz_id bigint DEFAULT NULL COMMENT 'local business id',
  interpret_status varchar(32) DEFAULT NULL COMMENT 'pending/success/failed',
  interpret_error varchar(1000) DEFAULT NULL COMMENT 'interpret error',
  interpreted_time datetime DEFAULT NULL COMMENT 'interpreted time',
  raw_payload varchar(4000) DEFAULT NULL COMMENT 'raw DingTalk payload',
  create_time datetime DEFAULT NULL COMMENT 'create time',
  update_time datetime DEFAULT NULL COMMENT 'update time',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dingtalk_approval_instance (process_instance_id),
  KEY idx_dingtalk_approval_user_time (user_id, start_time),
  KEY idx_dingtalk_approval_process (process_code, status, result),
  KEY idx_dingtalk_approval_interpret (interpret_status, start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DingTalk approval raw records';

CREATE TABLE IF NOT EXISTS dingtalk_sync_log (
  id bigint NOT NULL AUTO_INCREMENT COMMENT 'sync log id',
  sync_type varchar(64) NOT NULL COMMENT 'attendance_record/approval',
  status varchar(32) NOT NULL COMMENT 'running/success/failed',
  window_start datetime DEFAULT NULL COMMENT 'sync window start',
  window_end datetime DEFAULT NULL COMMENT 'sync window end',
  total_count int DEFAULT 0 COMMENT 'total count',
  success_count int DEFAULT 0 COMMENT 'success count',
  fail_count int DEFAULT 0 COMMENT 'fail count',
  request_payload varchar(4000) DEFAULT NULL COMMENT 'request summary',
  response_payload varchar(4000) DEFAULT NULL COMMENT 'response summary',
  error_message varchar(1000) DEFAULT NULL COMMENT 'error message',
  create_by varchar(64) DEFAULT NULL COMMENT 'operator',
  create_time datetime DEFAULT NULL COMMENT 'create time',
  update_time datetime DEFAULT NULL COMMENT 'update time',
  PRIMARY KEY (id),
  KEY idx_dingtalk_sync_type_time (sync_type, create_time),
  KEY idx_dingtalk_sync_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='DingTalk sync log';

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk attendance sync enabled', 'dingtalk_attendance_enabled', 'false', 'N', 'admin', SYSDATE(),
       'Set true after app key/secret and permissions are configured'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_attendance_enabled');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk API base URL', 'dingtalk_api_base_url', 'https://oapi.dingtalk.com', 'N', 'admin', SYSDATE(),
       'DingTalk OpenAPI base URL'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_api_base_url');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk corp id', 'dingtalk_corp_id', '', 'N', 'admin', SYSDATE(), 'DingTalk corp id'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_corp_id');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk app key', 'dingtalk_app_key', '', 'N', 'admin', SYSDATE(), 'DingTalk internal app appKey'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_app_key');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk app secret', 'dingtalk_app_secret', '', 'N', 'admin', SYSDATE(), 'DingTalk internal app appSecret'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_app_secret');

INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT 'DingTalk attendance recent sync minutes', 'dingtalk_attendance_sync_recent_minutes', '180', 'N', 'admin', SYSDATE(),
       'Recent window pulled by scheduled DingTalk attendance job'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'dingtalk_attendance_sync_recent_minutes');

INSERT INTO sys_job (
  job_name, job_group, invoke_target, cron_expression, misfire_policy,
  concurrent, status, create_by, create_time, remark
)
SELECT
  'DingTalk attendance recent sync',
  'SYSTEM',
  'attendanceTask.syncRecentDingTalkAttendanceRecords',
  '0 */10 * * * ?',
  '3',
  '1',
  '1',
  'admin',
  SYSDATE(),
  'Disabled by default. Enable after DingTalk app permissions and configs are verified.'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_job WHERE invoke_target = 'attendanceTask.syncRecentDingTalkAttendanceRecords'
);
