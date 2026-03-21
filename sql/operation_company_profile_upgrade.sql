-- =============================================
-- 任务6.1.1 企业主体识别（企业画像补全）升级脚本
-- 执行库：ry-vue
-- =============================================

CREATE TABLE IF NOT EXISTS operation_company_profile (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  company_name VARCHAR(200) NOT NULL COMMENT '企业名称',
  company_name_std VARCHAR(200) DEFAULT NULL COMMENT '标准化企业名',
  region_hint VARCHAR(64) DEFAULT NULL COMMENT '地区辅助判断',
  industry_hint VARCHAR(64) DEFAULT NULL COMMENT '行业辅助判断',
  disambiguation_status CHAR(1) NOT NULL DEFAULT '0' COMMENT '歧义状态（0待确认 1清晰 2疑似歧义）',
  source_count INT(11) NOT NULL DEFAULT 1 COMMENT '来源累计次数',
  latest_interaction_id BIGINT(20) DEFAULT NULL COMMENT '最近来源互动ID',
  confidence_score DECIMAL(5,2) DEFAULT NULL COMMENT '识别置信度（0-1）',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_company_name (company_name),
  KEY idx_disambiguation_status (disambiguation_status),
  KEY idx_latest_interaction (latest_interaction_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='企业画像补全表';
