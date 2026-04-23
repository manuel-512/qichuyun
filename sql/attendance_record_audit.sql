CREATE TABLE IF NOT EXISTS attendance_record_audit (
  id BIGINT NOT NULL AUTO_INCREMENT,
  record_id BIGINT NULL,
  employee_id BIGINT NOT NULL,
  record_date DATE NOT NULL,
  clock_type BIGINT NOT NULL,
  before_status BIGINT NULL,
  after_status BIGINT NULL,
  before_attendance_type BIGINT NULL,
  after_attendance_type BIGINT NULL,
  before_remark VARCHAR(500) NULL,
  after_remark VARCHAR(500) NULL,
  operator_id BIGINT NOT NULL,
  operator_name VARCHAR(64) NOT NULL,
  operate_time DATETIME NOT NULL,
  PRIMARY KEY (id),
  KEY idx_att_audit_emp_date (employee_id, record_date),
  KEY idx_att_audit_record (record_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
