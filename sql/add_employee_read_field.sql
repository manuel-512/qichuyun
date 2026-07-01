-- 为请假申请表添加申请人已读字段
ALTER TABLE leave_application ADD COLUMN employee_read TINYINT(1) DEFAULT 0 COMMENT '申请人是否已读审批结果(0未读 1已读)';

-- 为补卡申请表添加申请人已读字段
ALTER TABLE makeup_clock_application ADD COLUMN employee_read TINYINT(1) DEFAULT 0 COMMENT '申请人是否已读审批结果(0未读 1已读)';

-- 为调休申请表添加申请人已读字段
ALTER TABLE day_off_request ADD COLUMN employee_read TINYINT(1) DEFAULT 0 COMMENT '申请人是否已读审批结果(0未读 1已读)';
