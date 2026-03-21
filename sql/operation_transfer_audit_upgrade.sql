-- =============================================
-- 任务6.2.4 入池审计日志升级脚本
-- 执行库：ry-vue
-- =============================================

CREATE TABLE IF NOT EXISTS operation_lead_transfer_audit (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  profile_id BIGINT(20) DEFAULT NULL COMMENT '企业画像ID',
  customer_id BIGINT(20) DEFAULT NULL COMMENT '客户ID',
  action_type VARCHAR(16) NOT NULL COMMENT '动作类型（create/merge）',
  operator_id BIGINT(20) DEFAULT NULL COMMENT '操作人ID',
  operator_name VARCHAR(64) DEFAULT NULL COMMENT '操作人',
  source_channel VARCHAR(128) DEFAULT NULL COMMENT '来源渠道',
  source_remark VARCHAR(500) DEFAULT NULL COMMENT '来源备注',
  before_data LONGTEXT COMMENT '变更前JSON',
  after_data LONGTEXT COMMENT '变更后JSON',
  field_changes LONGTEXT COMMENT '字段差异JSON',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_profile_id (profile_id),
  KEY idx_customer_id (customer_id),
  KEY idx_operator_id (operator_id),
  KEY idx_action_type (action_type),
  KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='线索转客户入池审计日志表';
