-- =============================================
-- 客户管理模块 - 数据库表结构
-- =============================================

-- =============================================
-- 1. 客户信息表
-- =============================================
CREATE TABLE IF NOT EXISTS `customer_info` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `customer_name` varchar(100) NOT NULL COMMENT '客户名称/企业名称',
  `contact_person` varchar(50) DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(20) NOT NULL COMMENT '联系电话',
  `gender` varchar(10) DEFAULT NULL COMMENT '性别',
  `company_address` varchar(200) DEFAULT NULL COMMENT '公司地址',
  `region` varchar(50) DEFAULT NULL COMMENT '所在区域',
  `industry_type` varchar(50) DEFAULT NULL COMMENT '行业类型',
  `main_products` varchar(200) DEFAULT NULL COMMENT '主要产品',
  `last_year_output` decimal(15,2) DEFAULT NULL COMMENT '去年产值（万元）',
  `last_year_tax` decimal(15,2) DEFAULT NULL COMMENT '去年税收（万元）',
  `site_nature` varchar(50) DEFAULT NULL COMMENT '场地性质',
  `rent` decimal(15,2) DEFAULT NULL COMMENT '租金（元）',
  `area` decimal(15,2) DEFAULT NULL COMMENT '面积（平方米）',
  `pain_points` text COMMENT '企业痛点',
  `deal_resistance` text COMMENT '成交阻力',
  `required_area` decimal(15,2) DEFAULT NULL COMMENT '需求面积（平方米）',
  `required_layout` varchar(100) DEFAULT NULL COMMENT '需求户型',
  `dormitory_count` int(11) DEFAULT NULL COMMENT '宿舍数量',
  `parking_spaces` int(11) DEFAULT NULL COMMENT '停车位数量',
  `visit_date` date DEFAULT NULL COMMENT '拜访日期',
  `visit_channel` varchar(50) DEFAULT NULL COMMENT '拜访渠道',
  `visit_count` int(11) DEFAULT 0 COMMENT '拜访次数',
  `intention` varchar(20) DEFAULT NULL COMMENT '意向度（低/中/高）',
  `customer_category` varchar(50) DEFAULT NULL COMMENT '客户类别',
  `customer_status` int(1) DEFAULT 0 COMMENT '客户状态（0潜在客户/1意向客户/2成交客户）',
  `deal_date` date DEFAULT NULL COMMENT '转为成交客户日期（销售业绩按季统计用）',
  `owner_id` bigint(20) DEFAULT NULL COMMENT '负责人ID',
  `owner_name` varchar(50) DEFAULT NULL COMMENT '负责人姓名',
  `last_follow_time` datetime DEFAULT NULL COMMENT '最后跟进时间',
  `next_follow_time` datetime DEFAULT NULL COMMENT '下次跟进时间',
  `is_in_pool` int(1) DEFAULT 0 COMMENT '是否在公海池（0否/1是）',
  `pool_time` datetime DEFAULT NULL COMMENT '进入公海池时间',
  `claim_time` datetime DEFAULT NULL COMMENT '认领时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_customer_name` (`customer_name`),
  KEY `idx_contact_phone` (`contact_phone`),
  KEY `idx_owner_id` (`owner_id`),
  KEY `idx_customer_status` (`customer_status`),
  KEY `idx_is_in_pool` (`is_in_pool`),
  KEY `idx_last_follow_time` (`last_follow_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户信息表';

-- =============================================
-- 2. 客户跟进记录表
-- =============================================
CREATE TABLE IF NOT EXISTS `customer_follow_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `customer_id` bigint(20) NOT NULL COMMENT '客户ID（关联customer_info.id）',
  `follow_type` int(1) DEFAULT NULL COMMENT '跟进方式（0电话/1拜访/2其他）',
  `customer_situation` text COMMENT '客情（文字段落，可包含时间信息）',
  `follow_content` text COMMENT '跟进内容',
  `extracted_date` date DEFAULT NULL COMMENT '从客情中提取的日期',
  `next_follow_time` date DEFAULT NULL COMMENT '下次跟进时间',
  `attachment_url` varchar(500) DEFAULT NULL COMMENT '附件URL',
  `follow_by` bigint(20) DEFAULT NULL COMMENT '跟进人ID（关联sys_user.user_id）',
  `follower_snapshot` varchar(200) DEFAULT NULL COMMENT '登记时招商专员展示名（历史快照）',
  `follow_time` datetime DEFAULT NULL COMMENT '跟进时间（从客情中提取或系统时间）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_customer_id` (`customer_id`),
  KEY `idx_follow_by` (`follow_by`),
  KEY `idx_follow_time` (`follow_time`),
  CONSTRAINT `fk_follow_customer` FOREIGN KEY (`customer_id`) REFERENCES `customer_info` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户跟进记录表';

-- =============================================
-- 3. 客户档案表
-- =============================================
CREATE TABLE IF NOT EXISTS `customer_archive` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `customer_id` bigint(20) NOT NULL COMMENT '客户ID（关联customer_info.id）',
  `file_name` varchar(200) NOT NULL COMMENT '文件名称',
  `file_path` varchar(500) NOT NULL COMMENT '文件路径',
  `file_type` varchar(50) DEFAULT NULL COMMENT '文件类型',
  `file_size` bigint(20) DEFAULT NULL COMMENT '文件大小（字节）',
  `upload_by` varchar(64) DEFAULT NULL COMMENT '上传人',
  `upload_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_customer_id` (`customer_id`),
  KEY `idx_upload_time` (`upload_time`),
  CONSTRAINT `fk_archive_customer` FOREIGN KEY (`customer_id`) REFERENCES `customer_info` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户档案表';

-- =============================================
-- 4. customer_industry_chain
-- =============================================
CREATE TABLE IF NOT EXISTS `customer_industry_chain` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT 'primary key',
  `customer_id` bigint(20) NOT NULL COMMENT 'customer id (fk customer_info.id)',
  `chain_text` text COMMENT 'industry chain description',
  `upstream_node` varchar(200) DEFAULT NULL COMMENT 'upstream node label',
  `downstream_node` varchar(200) DEFAULT NULL COMMENT 'downstream node label',
  `create_by` varchar(64) DEFAULT '' COMMENT 'created by',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT 'create time',
  `update_by` varchar(64) DEFAULT '' COMMENT 'updated by',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'update time',
  `remark` varchar(500) DEFAULT NULL COMMENT 'remark',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_customer_id` (`customer_id`),
  CONSTRAINT `fk_chain_customer` FOREIGN KEY (`customer_id`) REFERENCES `customer_info` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='customer industry chain';

-- =============================================
-- 5. 公海池规则配置表
-- =============================================
CREATE TABLE IF NOT EXISTS `pool_config` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_key` varchar(100) NOT NULL COMMENT '配置键',
  `config_value` varchar(500) NOT NULL COMMENT '配置值',
  `config_name` varchar(200) DEFAULT NULL COMMENT '配置名称',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公海池规则配置表';

-- 初始化公海池默认配置
INSERT INTO `pool_config` (`config_key`, `config_value`, `config_name`, `remark`) VALUES
('pool_days_threshold', '30', '未跟进天数阈值', '超过该天数未跟进的客户自动进入公海池'),
('reminder_days_before', '3', '提醒提前天数', '进入公海池前N天发送提醒'),
('auto_pool_enabled', '1', '自动入池开关', '0关闭/1开启，关闭后不自动将客户放入公海池'),
('monthly_claim_limit', '10', '每月认领上限', '每人每月最多可认领的客户数量');

-- =============================================
-- 使用说明
-- =============================================
-- 1. 执行此SQL前，请确保数据库已创建
-- 2. 建议按顺序执行：先创建customer_info表，再创建其他表（因为有外键约束）
-- 3. 如果需要删除表重建，请先删除有外键约束的表（customer_follow_record、customer_archive），再删除主表（customer_info）
-- 4. 索引说明：
--    - 为常用查询字段添加了索引以提高查询性能
--    - 外键字段自动创建索引
-- 5. 字符集说明：
--    - 使用utf8mb4字符集，支持emoji等特殊字符
-- 6. 数据权限：
--    - owner_id字段用于数据权限控制
--    - is_in_pool字段用于公海池管理
-- 7. 时间字段：
--    - create_time和update_time使用自动时间戳
--    - follow_time支持从客情中智能提取
