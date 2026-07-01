-- 销售跟进 Agent 运行步骤审计表
-- 注意：使用 utf8mb4，避免中文分析过程、回答内容、工具结果乱码。

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS agent_run_step (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '步骤ID',
  run_id BIGINT(20) NOT NULL COMMENT '运行ID',
  run_no VARCHAR(64) DEFAULT NULL COMMENT '运行编号',
  agent_type VARCHAR(64) DEFAULT NULL COMMENT 'Agent类型',
  scenario VARCHAR(64) DEFAULT NULL COMMENT '运行场景',
  step_no INT(11) NOT NULL COMMENT '事件顺序号',
  stream_seq INT(11) DEFAULT NULL COMMENT 'SSE业务序号',
  event_name VARCHAR(64) NOT NULL COMMENT '事件名称',
  event_type VARCHAR(32) NOT NULL DEFAULT 'event' COMMENT '事件类型：analysis/tool/answer/fallback/terminal/event',
  step_title VARCHAR(200) DEFAULT NULL COMMENT '步骤标题',
  step_content TEXT COMMENT '步骤内容',
  delta_content TEXT COMMENT '增量内容',
  tool_name VARCHAR(128) DEFAULT NULL COMMENT '工具名称',
  step_status VARCHAR(32) NOT NULL DEFAULT 'streaming' COMMENT '步骤状态：started/streaming/completed/failed',
  payload_json LONGTEXT COMMENT '事件原始载荷JSON',
  user_id BIGINT(20) DEFAULT NULL COMMENT '触发用户ID',
  user_name VARCHAR(64) DEFAULT NULL COMMENT '触发用户名称',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  KEY idx_agent_run_step_run (run_id, step_no),
  KEY idx_agent_run_step_event (event_name, event_type),
  KEY idx_agent_run_step_user_time (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Agent运行步骤审计表';
