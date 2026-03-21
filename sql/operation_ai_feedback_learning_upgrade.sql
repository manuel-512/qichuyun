-- =============================================
-- 运营管理：反馈回流机制升级脚本（5.2.2）
-- 执行库：ry-vue
-- =============================================

CREATE TABLE IF NOT EXISTS operation_ai_rule_weight (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  rule_key VARCHAR(64) NOT NULL COMMENT '规则键',
  rule_name VARCHAR(100) NOT NULL COMMENT '规则名称',
  weight_value INT(11) NOT NULL DEFAULT 0 COMMENT '权重值',
  status CHAR(1) NOT NULL DEFAULT '1' COMMENT '状态（1启用 0停用）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_rule_key (rule_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI规则权重配置表';

CREATE TABLE IF NOT EXISTS operation_ai_feedback_sample (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  interaction_id BIGINT(20) NOT NULL COMMENT '互动ID',
  clean_content VARCHAR(1000) DEFAULT NULL COMMENT '清洗文本',
  predicted_level CHAR(1) DEFAULT NULL COMMENT '模型预测等级',
  review_result VARCHAR(16) DEFAULT NULL COMMENT '人工复核结果',
  review_by VARCHAR(64) DEFAULT NULL COMMENT '复核人',
  review_time DATETIME DEFAULT NULL COMMENT '复核时间',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_interaction_id (interaction_id),
  KEY idx_review_time (review_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI反馈训练样本表';

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'base', '基础分', 40, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'base');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'contact', '联系方式识别加分', 20, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'contact');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'intent_keyword', '意向词加分', 12, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'intent_keyword');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'budget_keyword', '预算词加分', 14, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'budget_keyword');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'procurement_keyword', '采购词加分', 14, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'procurement_keyword');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'model_clear_demand', '明确需求类加分', 16, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'model_clear_demand');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'model_compare', '比价类加分', 10, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'model_compare');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'model_consult', '咨询类加分', 6, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'model_consult');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'model_invalid', '无效互动扣分', 30, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'model_invalid');

INSERT INTO operation_ai_rule_weight(rule_key, rule_name, weight_value, status)
SELECT 'spam_risk', '垃圾风险扣分', 35, '1' FROM dual
WHERE NOT EXISTS (SELECT 1 FROM operation_ai_rule_weight WHERE rule_key = 'spam_risk');
