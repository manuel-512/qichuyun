-- 销售跟进 Agent 人工确认链路
-- 说明：幂等创建 agent_approval 表，避免测试库未执行 sales_agent_mvp.sql 时缺表。

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS agent_approval (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '审批ID',
  run_id BIGINT(20) DEFAULT NULL COMMENT '运行ID',
  approval_type VARCHAR(64) NOT NULL COMMENT '确认类型',
  target_type VARCHAR(64) DEFAULT NULL COMMENT '目标类型',
  target_id BIGINT(20) DEFAULT NULL COMMENT '目标ID',
  approval_status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态：pending/approved/rejected/cancelled/executed',
  request_content LONGTEXT COMMENT '待确认内容JSON',
  result_content LONGTEXT COMMENT '执行结果JSON',
  requester_id BIGINT(20) DEFAULT NULL COMMENT '申请用户ID',
  requester_name VARCHAR(64) DEFAULT NULL COMMENT '申请用户名称',
  approver_id BIGINT(20) DEFAULT NULL COMMENT '确认用户ID',
  approver_name VARCHAR(64) DEFAULT NULL COMMENT '确认用户名称',
  approved_time DATETIME DEFAULT NULL COMMENT '确认时间',
  executed_time DATETIME DEFAULT NULL COMMENT '执行时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  KEY idx_agent_approval_run (run_id),
  KEY idx_agent_approval_status (approval_status),
  KEY idx_agent_approval_requester_status (requester_id, approval_status, create_time),
  KEY idx_agent_approval_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent人工确认表';
