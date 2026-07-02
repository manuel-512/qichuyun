-- =============================================
-- 客情台账导入阶段3：导入审计表
-- 目的：为后续 commit 写库提供批次、问题和来源追踪底座。
-- =============================================

CREATE TABLE IF NOT EXISTS `customer_ledger_import_batch` (
  `batch_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '批次ID',
  `preview_token` varchar(64) DEFAULT NULL COMMENT '预览token',
  `file_name` varchar(255) DEFAULT NULL COMMENT '源文件名',
  `file_hash` varchar(64) DEFAULT NULL COMMENT '源文件hash',
  `total_rows` int DEFAULT 0 COMMENT '总数据行数',
  `master_rows` int DEFAULT 0 COMMENT '总表行数',
  `person_rows` int DEFAULT 0 COMMENT '人员分表行数',
  `valid_rows` int DEFAULT 0 COMMENT '有效客户行数',
  `skipped_rows` int DEFAULT 0 COMMENT '跳过说明/空行数',
  `warning_count` int DEFAULT 0 COMMENT '警告数',
  `error_count` int DEFAULT 0 COMMENT '错误数',
  `success_count` int DEFAULT 0 COMMENT '成功客户数',
  `insert_count` int DEFAULT 0 COMMENT '新增客户数',
  `update_count` int DEFAULT 0 COMMENT '更新客户数',
  `failure_count` int DEFAULT 0 COMMENT '失败客户数',
  `follow_record_count` int DEFAULT 0 COMMENT '生成跟进记录数',
  `visit_record_count` int DEFAULT 0 COMMENT '生成拜访记录数',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人ID',
  `operator_name` varchar(64) DEFAULT NULL COMMENT '操作人姓名',
  `status` varchar(30) NOT NULL DEFAULT 'previewed' COMMENT '状态：previewed/committed/failed/cancelled',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`batch_id`),
  KEY `idx_customer_ledger_batch_status` (`status`),
  KEY `idx_customer_ledger_batch_file_hash` (`file_hash`),
  KEY `idx_customer_ledger_batch_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客情台账导入批次表';

CREATE TABLE IF NOT EXISTS `customer_ledger_import_issue` (
  `issue_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '问题ID',
  `batch_id` bigint(20) DEFAULT NULL COMMENT '批次ID',
  `source_sheet` varchar(100) DEFAULT NULL COMMENT '来源sheet',
  `source_row` int DEFAULT NULL COMMENT '来源行号',
  `field_name` varchar(100) DEFAULT NULL COMMENT '字段名',
  `issue_type` varchar(80) NOT NULL COMMENT '问题类型',
  `severity` varchar(20) NOT NULL DEFAULT 'warning' COMMENT '级别：info/warning/error',
  `source_value_summary` varchar(255) DEFAULT NULL COMMENT '源值摘要（脱敏）',
  `message` varchar(500) DEFAULT NULL COMMENT '问题说明',
  `handling_suggestion` varchar(500) DEFAULT NULL COMMENT '处理建议',
  `resolved` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否已处理',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`issue_id`),
  KEY `idx_customer_ledger_issue_batch` (`batch_id`),
  KEY `idx_customer_ledger_issue_source` (`source_sheet`, `source_row`),
  KEY `idx_customer_ledger_issue_type` (`issue_type`),
  KEY `idx_customer_ledger_issue_severity` (`severity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客情台账导入问题表';

CREATE TABLE IF NOT EXISTS `customer_ledger_import_source` (
  `source_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '来源ID',
  `batch_id` bigint(20) NOT NULL COMMENT '批次ID',
  `customer_id` bigint(20) DEFAULT NULL COMMENT '客户ID',
  `follow_record_id` bigint(20) DEFAULT NULL COMMENT '跟进记录ID',
  `source_file_hash` varchar(64) DEFAULT NULL COMMENT '源文件hash',
  `source_sheet` varchar(100) NOT NULL COMMENT '来源sheet',
  `source_row` int DEFAULT NULL COMMENT '来源行号',
  `source_segment_hash` varchar(64) DEFAULT NULL COMMENT '来源片段hash',
  `source_type` varchar(30) NOT NULL DEFAULT 'customer' COMMENT '来源类型：customer/follow/visit',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`source_id`),
  KEY `idx_customer_ledger_source_batch` (`batch_id`),
  KEY `idx_customer_ledger_source_customer` (`customer_id`),
  KEY `idx_customer_ledger_source_follow` (`follow_record_id`),
  KEY `idx_customer_ledger_source_segment` (`source_file_hash`, `source_sheet`, `source_row`, `source_segment_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客情台账导入来源追踪表';
