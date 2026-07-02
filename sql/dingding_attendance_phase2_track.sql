-- DingTalk attendance migration phase 2.
-- H5 track collection session model: start, heartbeat, pause, interruption, close.

CREATE TABLE IF NOT EXISTS attendance_track_session (
  id bigint NOT NULL AUTO_INCREMENT COMMENT 'session id',
  employee_id bigint NOT NULL COMMENT 'employee id',
  employee_name varchar(64) DEFAULT NULL COMMENT 'employee name snapshot',
  dept_id bigint DEFAULT NULL COMMENT 'department id snapshot',
  dept_name varchar(64) DEFAULT NULL COMMENT 'department name snapshot',
  track_date date NOT NULL COMMENT 'track date',
  status varchar(32) NOT NULL DEFAULT 'tracking' COMMENT 'tracking/paused/interrupted/closed/exempt',
  source varchar(32) NOT NULL DEFAULT 'dingtalk_h5' COMMENT 'track source',
  start_time datetime NOT NULL COMMENT 'session start time',
  end_time datetime DEFAULT NULL COMMENT 'session end time',
  last_heartbeat_time datetime DEFAULT NULL COMMENT 'last heartbeat time',
  expected_end_time datetime DEFAULT NULL COMMENT 'expected end time',
  heartbeat_timeout_seconds int NOT NULL DEFAULT 300 COMMENT 'heartbeat timeout seconds',
  point_count int NOT NULL DEFAULT 0 COMMENT 'uploaded point count',
  start_reason varchar(100) DEFAULT NULL COMMENT 'start reason',
  close_reason varchar(100) DEFAULT NULL COMMENT 'close reason',
  interrupt_reason varchar(100) DEFAULT NULL COMMENT 'interrupt reason',
  process_status varchar(32) NOT NULL DEFAULT 'none' COMMENT 'none/pending/processed/ignored',
  process_by bigint DEFAULT NULL COMMENT 'review user id',
  process_time datetime DEFAULT NULL COMMENT 'review time',
  process_remark varchar(500) DEFAULT NULL COMMENT 'review remark',
  remark varchar(500) DEFAULT NULL COMMENT 'remark',
  create_time datetime DEFAULT NULL COMMENT 'create time',
  update_time datetime DEFAULT NULL COMMENT 'update time',
  PRIMARY KEY (id),
  KEY idx_att_track_session_emp_date (employee_id, track_date),
  KEY idx_att_track_session_status (status, last_heartbeat_time),
  KEY idx_att_track_session_process (process_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='attendance H5 track session';

CREATE TABLE IF NOT EXISTS attendance_track_point (
  id bigint NOT NULL AUTO_INCREMENT COMMENT 'point id',
  session_id bigint NOT NULL COMMENT 'session id',
  employee_id bigint NOT NULL COMMENT 'employee id',
  record_time datetime NOT NULL COMMENT 'location record time',
  gps_lat decimal(10,7) NOT NULL COMMENT 'latitude',
  gps_lng decimal(10,7) NOT NULL COMMENT 'longitude',
  address varchar(500) DEFAULT NULL COMMENT 'address',
  accuracy decimal(10,2) DEFAULT NULL COMMENT 'accuracy meters',
  speed decimal(10,2) DEFAULT NULL COMMENT 'speed',
  client_time_millis bigint DEFAULT NULL COMMENT 'client timestamp',
  provider varchar(40) DEFAULT NULL COMMENT 'location provider',
  network_type varchar(32) DEFAULT NULL COMMENT 'network type',
  app_platform varchar(32) DEFAULT NULL COMMENT 'app platform',
  app_version varchar(50) DEFAULT NULL COMMENT 'app version',
  client_ip varchar(64) DEFAULT NULL COMMENT 'client ip',
  abnormal_flags varchar(500) DEFAULT NULL COMMENT 'client abnormal flags',
  payload varchar(4000) DEFAULT NULL COMMENT 'raw client payload',
  create_time datetime DEFAULT NULL COMMENT 'create time',
  PRIMARY KEY (id),
  KEY idx_att_track_point_session_time (session_id, record_time),
  KEY idx_att_track_point_emp_time (employee_id, record_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='attendance H5 track point';

INSERT INTO attendance_config
  (config_name, config_key, config_value, config_type, description, is_enabled, create_by, create_time)
SELECT
  'Track heartbeat timeout seconds', 'track_heartbeat_timeout_seconds', '300', 'number',
  'DingTalk H5 track heartbeat timeout; overdue sessions become interrupted',
  1, 'admin', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM attendance_config WHERE config_key = 'track_heartbeat_timeout_seconds'
);

UPDATE attendance_config
SET description = 'DingTalk H5 track heartbeat timeout; overdue sessions become interrupted',
    is_enabled = 1,
    update_by = 'admin',
    update_time = NOW()
WHERE config_key = 'track_heartbeat_timeout_seconds';

INSERT INTO attendance_config
  (config_name, config_key, config_value, config_type, description, is_enabled, create_by, create_time)
SELECT
  'Track collection source', 'track_collection_source', 'dingtalk_h5', 'string',
  'Current track collection source. DingTalk H5 is used for compliant location collection and interruption detection.',
  1, 'admin', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM attendance_config WHERE config_key = 'track_collection_source'
);

INSERT INTO sys_job (
  job_name, job_group, invoke_target, cron_expression, misfire_policy,
  concurrent, status, create_by, create_time, remark
)
SELECT
  'DingTalk H5 track interruption scan',
  'SYSTEM',
  'attendanceTask.markInterruptedTrackSessions',
  '0 */1 * * * ?',
  '3',
  '1',
  '0',
  'admin',
  SYSDATE(),
  'Scan H5 track sessions and mark heartbeat timeout as interrupted'
WHERE NOT EXISTS (
  SELECT 1 FROM sys_job WHERE invoke_target = 'attendanceTask.markInterruptedTrackSessions'
);
