-- 销售跟进 Agent MVP 基础表
-- 说明：本脚本只新增 Agent 独立表，不修改现有客户、跟进、通话表。

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS agent_run (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '运行ID',
  run_no VARCHAR(64) NOT NULL COMMENT '运行编号',
  agent_type VARCHAR(64) NOT NULL COMMENT 'Agent类型',
  scenario VARCHAR(64) NOT NULL COMMENT '运行场景',
  user_id BIGINT(20) DEFAULT NULL COMMENT '触发用户ID',
  user_name VARCHAR(64) DEFAULT NULL COMMENT '触发用户名称',
  status VARCHAR(32) NOT NULL DEFAULT 'pending' COMMENT '状态：pending/running/completed/failed/disabled',
  model_name VARCHAR(128) DEFAULT NULL COMMENT '模型名称',
  latency_ms BIGINT(20) DEFAULT NULL COMMENT '耗时毫秒',
  token_count BIGINT(20) DEFAULT NULL COMMENT 'Token数量',
  cost_amount DECIMAL(12,6) DEFAULT NULL COMMENT '成本金额',
  error_code VARCHAR(64) DEFAULT NULL COMMENT '错误码',
  error_message VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
  input_snapshot LONGTEXT COMMENT '输入快照JSON',
  output_snapshot LONGTEXT COMMENT '输出快照JSON',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_agent_run_no (run_no),
  KEY idx_agent_run_user_time (user_id, create_time),
  KEY idx_agent_run_scenario_status (scenario, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent运行记录表';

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent运行步骤审计表';

CREATE TABLE IF NOT EXISTS agent_action_log (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  run_id BIGINT(20) DEFAULT NULL COMMENT '运行ID',
  action_type VARCHAR(64) NOT NULL COMMENT '动作类型',
  action_target_type VARCHAR(64) DEFAULT NULL COMMENT '目标类型',
  action_target_id BIGINT(20) DEFAULT NULL COMMENT '目标ID',
  action_title VARCHAR(200) DEFAULT NULL COMMENT '动作标题',
  action_content LONGTEXT COMMENT '动作内容JSON',
  user_id BIGINT(20) DEFAULT NULL COMMENT '用户ID',
  user_name VARCHAR(64) DEFAULT NULL COMMENT '用户名称',
  adopted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否采纳：0否、1是',
  adopted_time DATETIME DEFAULT NULL COMMENT '采纳时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  KEY idx_agent_action_run (run_id),
  KEY idx_agent_action_target (action_target_type, action_target_id),
  KEY idx_agent_action_user_time (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent动作日志表';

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
  KEY idx_agent_approval_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent人工确认表';

CREATE TABLE IF NOT EXISTS agent_config (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  config_key VARCHAR(128) NOT NULL COMMENT '配置键',
  config_value VARCHAR(1000) NOT NULL COMMENT '配置值',
  config_name VARCHAR(200) DEFAULT NULL COMMENT '配置名称',
  config_group VARCHAR(64) NOT NULL DEFAULT 'sales_follow' COMMENT '配置分组',
  enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用：0否、1是',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_agent_config_key (config_key),
  KEY idx_agent_config_group (config_group)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent配置表';

CREATE TABLE IF NOT EXISTS agent_prompt_template (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '模板ID',
  template_key VARCHAR(128) NOT NULL COMMENT '模板键',
  template_name VARCHAR(200) NOT NULL COMMENT '模板名称',
  scenario VARCHAR(64) NOT NULL COMMENT '场景',
  version_no VARCHAR(32) NOT NULL COMMENT '版本号',
  template_content LONGTEXT NOT NULL COMMENT '模板内容',
  enabled TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否启用：0否、1是',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_agent_prompt_key_version (template_key, version_no),
  KEY idx_agent_prompt_scenario (scenario, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent提示词模板表';

CREATE TABLE IF NOT EXISTS agent_conversation (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  conversation_no VARCHAR(64) NOT NULL COMMENT '会话编号',
  agent_type VARCHAR(64) NOT NULL DEFAULT 'sales_follow' COMMENT 'Agent类型',
  scenario VARCHAR(64) NOT NULL DEFAULT 'sales_agent_chat' COMMENT '会话场景',
  title VARCHAR(200) DEFAULT NULL COMMENT '会话标题',
  user_id BIGINT(20) DEFAULT NULL COMMENT '用户ID',
  user_name VARCHAR(64) DEFAULT NULL COMMENT '用户名称',
  customer_id BIGINT(20) DEFAULT NULL COMMENT '关联客户ID',
  status VARCHAR(32) NOT NULL DEFAULT 'active' COMMENT '状态：active/archived/deleted',
  message_count INT(11) NOT NULL DEFAULT 0 COMMENT '消息数量',
  last_message_time DATETIME DEFAULT NULL COMMENT '最后消息时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_agent_conversation_no (conversation_no),
  KEY idx_agent_conversation_user_time (user_id, last_message_time),
  KEY idx_agent_conversation_customer (customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent会话表';

CREATE TABLE IF NOT EXISTS agent_message (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  conversation_id BIGINT(20) NOT NULL COMMENT '会话ID',
  role VARCHAR(32) NOT NULL COMMENT '角色：user/assistant/system/tool',
  content LONGTEXT NOT NULL COMMENT '消息内容',
  content_json LONGTEXT COMMENT '结构化内容JSON',
  model_name VARCHAR(128) DEFAULT NULL COMMENT '模型名称',
  latency_ms BIGINT(20) DEFAULT NULL COMMENT '耗时毫秒',
  success TINYINT(1) DEFAULT NULL COMMENT '是否成功：0否、1是',
  error_code VARCHAR(64) DEFAULT NULL COMMENT '错误码',
  error_message VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  KEY idx_agent_message_conversation_time (conversation_id, create_time),
  KEY idx_agent_message_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent消息表';

INSERT INTO agent_config (config_key, config_value, config_name, config_group, enabled, remark)
VALUES
  ('agent.sales_follow.enabled', '0', '销售跟进Agent总开关', 'sales_follow', 1, '0关闭，1开启；默认关闭，避免影响现有业务'),
  ('agent.sales_follow.gray_user_ids', '', '销售跟进Agent灰度用户ID', 'sales_follow', 1, '逗号分隔用户ID；为空表示不按用户灰度'),
  ('agent.sales_follow.gray_role_keys', '', '销售跟进Agent灰度角色Key', 'sales_follow', 1, '逗号分隔角色Key；为空表示不按角色灰度'),
  ('agent.sales_follow.today_priority.enabled', '0', '今日优先跟进场景开关', 'sales_follow', 1, '0关闭，1开启')
ON DUPLICATE KEY UPDATE
  config_name = VALUES(config_name),
  config_group = VALUES(config_group),
  enabled = VALUES(enabled),
  remark = VALUES(remark),
  update_time = CURRENT_TIMESTAMP;

-- Web 菜单：销售跟进 Agent / AI 销售副驾
-- 说明：使用固定菜单ID，重复执行会更新菜单名称、路径和权限，不影响已有业务菜单。
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES
  (2600, '销售跟进Agent', 0, 7, 'sales-agent', NULL, NULL, '', 1, 0, 'M', '0', '0', '', 'star', 'admin', SYSDATE(), '', NULL, '销售跟进Agent目录'),
  (2601, 'AI销售副驾', 2600, 1, 'workbench', 'agent/sales/index', NULL, '', 1, 0, 'C', '0', '0', 'system:customer:query', 'message', 'admin', SYSDATE(), '', NULL, '销售跟进Agent工作台菜单')
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  order_num = VALUES(order_num),
  path = VALUES(path),
  component = VALUES(component),
  menu_type = VALUES(menu_type),
  visible = VALUES(visible),
  status = VALUES(status),
  perms = VALUES(perms),
  icon = VALUES(icon),
  remark = VALUES(remark),
  update_time = SYSDATE();
