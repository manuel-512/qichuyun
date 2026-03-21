-- =============================================
-- 运营管理：数据质量日报表（3.2.3）
-- 执行库：ry-vue
-- =============================================

CREATE TABLE IF NOT EXISTS operation_data_quality_report (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  report_date DATE NOT NULL COMMENT '统计日期',
  channel_account_id BIGINT(20) NOT NULL COMMENT '渠道账号ID',
  sync_scope VARCHAR(20) NOT NULL COMMENT '同步范围：content/interaction/stats',
  total_count INT(11) NOT NULL DEFAULT 0 COMMENT '总记录数',
  invalid_count INT(11) NOT NULL DEFAULT 0 COMMENT '问题记录数',
  empty_field_count INT(11) NOT NULL DEFAULT 0 COMMENT '空值问题数',
  abnormal_count INT(11) NOT NULL DEFAULT 0 COMMENT '异常值问题数',
  illegal_char_count INT(11) NOT NULL DEFAULT 0 COMMENT '非法字符问题数',
  missing_required_count INT(11) NOT NULL DEFAULT 0 COMMENT '关键字段缺失数',
  quality_rate DECIMAL(5,2) NOT NULL DEFAULT 100.00 COMMENT '质量通过率(%)',
  detail_msg VARCHAR(1000) DEFAULT NULL COMMENT '质量说明',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_date_scope_account (report_date, channel_account_id, sync_scope),
  KEY idx_report_date (report_date),
  KEY idx_scope (sync_scope)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运营数据质量日报表';
