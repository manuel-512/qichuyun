-- =============================================
-- 任务6.1.2 第三方企业信息对接升级脚本
-- 执行库：ry-vue
-- =============================================

ALTER TABLE operation_company_profile
  ADD COLUMN IF NOT EXISTS third_source VARCHAR(32) DEFAULT NULL COMMENT '第三方来源' AFTER confidence_score,
  ADD COLUMN IF NOT EXISTS third_sync_status CHAR(1) NOT NULL DEFAULT '0' COMMENT '第三方同步状态（0未同步 1成功 2失败）' AFTER third_source,
  ADD COLUMN IF NOT EXISTS third_sync_time DATETIME DEFAULT NULL COMMENT '第三方同步时间' AFTER third_sync_status,
  ADD COLUMN IF NOT EXISTS credit_code VARCHAR(64) DEFAULT NULL COMMENT '统一社会信用代码' AFTER third_sync_time,
  ADD COLUMN IF NOT EXISTS legal_person VARCHAR(64) DEFAULT NULL COMMENT '法人代表' AFTER credit_code,
  ADD COLUMN IF NOT EXISTS establish_date DATE DEFAULT NULL COMMENT '成立日期' AFTER legal_person,
  ADD COLUMN IF NOT EXISTS register_status VARCHAR(32) DEFAULT NULL COMMENT '登记状态' AFTER establish_date,
  ADD COLUMN IF NOT EXISTS registered_capital VARCHAR(64) DEFAULT NULL COMMENT '注册资本' AFTER register_status,
  ADD COLUMN IF NOT EXISTS enterprise_type VARCHAR(64) DEFAULT NULL COMMENT '企业类型' AFTER registered_capital,
  ADD COLUMN IF NOT EXISTS risk_level VARCHAR(16) DEFAULT NULL COMMENT '风险等级（可选）' AFTER enterprise_type,
  ADD COLUMN IF NOT EXISTS risk_tags VARCHAR(255) DEFAULT NULL COMMENT '风险标签（可选）' AFTER risk_level;

ALTER TABLE operation_company_profile
  ADD INDEX IF NOT EXISTS idx_third_sync_status (third_sync_status),
  ADD INDEX IF NOT EXISTS idx_credit_code (credit_code);
