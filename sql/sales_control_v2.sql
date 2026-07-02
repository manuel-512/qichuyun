CREATE TABLE IF NOT EXISTS `sales_control_project` (
  `project_id` BIGINT NOT NULL AUTO_INCREMENT,
  `project_name` VARCHAR(100) NOT NULL COMMENT '项目名称',
  `status` VARCHAR(20) NOT NULL DEFAULT 'active' COMMENT 'active=当前项目 archived=归档',
  `remark` VARCHAR(500) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`project_id`),
  KEY `idx_sales_control_project_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销控项目表';

CREATE TABLE IF NOT EXISTS `sales_control_building` (
  `building_id` BIGINT NOT NULL AUTO_INCREMENT,
  `project_id` BIGINT NOT NULL,
  `building_code` VARCHAR(30) NOT NULL COMMENT '幢号/编码',
  `building_name` VARCHAR(50) NOT NULL COMMENT '显示名称',
  `building_type` TINYINT NOT NULL DEFAULT 0 COMMENT '0=厂房 1=宿舍',
  `total_area` DECIMAL(12,2) DEFAULT NULL COMMENT '总面积',
  `floors` INT DEFAULT NULL COMMENT '楼层数',
  `has_basement` TINYINT DEFAULT 0 COMMENT '有地下室',
  `has_power_room` TINYINT DEFAULT 0 COMMENT '有配电房',
  `splittable` TINYINT DEFAULT 0 COMMENT '可分割',
  `layout_x` INT DEFAULT 0 COMMENT '看板X坐标',
  `layout_y` INT DEFAULT 0 COMMENT '看板Y坐标',
  `layout_w` INT DEFAULT 1 COMMENT '看板宽度',
  `layout_h` INT DEFAULT 1 COMMENT '看板高度',
  `source_cell` VARCHAR(20) DEFAULT NULL COMMENT '来源单元格',
  `description` VARCHAR(1000) DEFAULT NULL COMMENT '描述',
  `remark` VARCHAR(500) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`building_id`),
  UNIQUE KEY `uk_sales_control_building` (`project_id`, `building_code`),
  KEY `idx_sales_control_building_project` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销控楼栋表';

CREATE TABLE IF NOT EXISTS `sales_control_space` (
  `space_id` BIGINT NOT NULL AUTO_INCREMENT,
  `building_id` BIGINT NOT NULL,
  `project_id` BIGINT NOT NULL,
  `floor_no` INT DEFAULT NULL COMMENT '楼层',
  `unit_name` VARCHAR(50) NOT NULL COMMENT '房号/单元',
  `area` DECIMAL(12,2) DEFAULT NULL COMMENT '面积',
  `status` VARCHAR(30) NOT NULL DEFAULT 'available' COMMENT 'available/sold/rented/reserved/government_buyback/mixed/unknown',
  `status_text` VARCHAR(300) DEFAULT NULL COMMENT '状态原文/备注',
  `buyer_name` VARCHAR(100) DEFAULT NULL COMMENT '企业/客户/批次名',
  `buyer_code` VARCHAR(100) DEFAULT NULL COMMENT '企业/客户/批次编码',
  `fill_color` VARCHAR(20) DEFAULT NULL COMMENT 'Excel填充色',
  `source_cell` VARCHAR(20) DEFAULT NULL COMMENT '来源单元格',
  `raw_text` VARCHAR(500) DEFAULT NULL COMMENT 'Excel原文',
  `remark` VARCHAR(500) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`space_id`),
  UNIQUE KEY `uk_sales_control_space` (`project_id`, `building_id`, `floor_no`, `unit_name`),
  KEY `idx_sales_control_space_project` (`project_id`),
  KEY `idx_sales_control_space_status` (`status`),
  KEY `idx_sales_control_space_buyer` (`buyer_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销控空间/房源表';

CREATE TABLE IF NOT EXISTS `sales_control_import_batch` (
  `batch_id` BIGINT NOT NULL AUTO_INCREMENT,
  `project_id` BIGINT NOT NULL,
  `file_name` VARCHAR(255) DEFAULT NULL,
  `total_buildings` INT DEFAULT 0,
  `total_spaces` INT DEFAULT 0,
  `issue_count` INT DEFAULT 0,
  `operator_id` BIGINT DEFAULT NULL,
  `operator_name` VARCHAR(50) DEFAULT NULL,
  `status` VARCHAR(30) NOT NULL DEFAULT 'committed',
  `template_snapshot` LONGBLOB DEFAULT NULL COMMENT '用户导入的原始销控Excel快照',
  `template_content_type` VARCHAR(100) DEFAULT NULL COMMENT '原始销控Excel MIME类型',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`batch_id`),
  KEY `idx_sales_control_import_project` (`project_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销控导入批次表';

CREATE TABLE IF NOT EXISTS `sales_control_import_issue` (
  `issue_id` BIGINT NOT NULL AUTO_INCREMENT,
  `batch_id` BIGINT NOT NULL,
  `issue_type` VARCHAR(50) NOT NULL,
  `severity` VARCHAR(20) NOT NULL DEFAULT 'warning',
  `source_cell` VARCHAR(20) DEFAULT NULL,
  `raw_text` VARCHAR(500) DEFAULT NULL,
  `message` VARCHAR(500) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`issue_id`),
  KEY `idx_sales_control_issue_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销控导入问题表';

CREATE TABLE IF NOT EXISTS `sales_control_change_log` (
  `log_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '变更ID',
  `project_id` BIGINT NOT NULL COMMENT '项目ID',
  `target_type` VARCHAR(30) NOT NULL COMMENT 'building/space/import',
  `target_id` BIGINT DEFAULT NULL COMMENT '目标ID',
  `target_name` VARCHAR(120) DEFAULT NULL COMMENT '目标名称',
  `building_id` BIGINT DEFAULT NULL COMMENT '楼栋ID',
  `building_name` VARCHAR(120) DEFAULT NULL COMMENT '楼栋名称',
  `space_id` BIGINT DEFAULT NULL COMMENT '房源ID',
  `space_name` VARCHAR(120) DEFAULT NULL COMMENT '房源名称',
  `field_name` VARCHAR(60) DEFAULT NULL COMMENT '字段名',
  `field_label` VARCHAR(80) DEFAULT NULL COMMENT '字段中文名',
  `old_value` VARCHAR(1000) DEFAULT NULL COMMENT '修改前',
  `new_value` VARCHAR(1000) DEFAULT NULL COMMENT '修改后',
  `change_type` VARCHAR(30) NOT NULL DEFAULT 'update' COMMENT 'update/import',
  `source` VARCHAR(30) DEFAULT NULL COMMENT 'Web/APP/Import',
  `operator_id` BIGINT DEFAULT NULL COMMENT '操作人ID',
  `operator_name` VARCHAR(80) DEFAULT NULL COMMENT '操作人',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`log_id`),
  KEY `idx_sales_control_change_project` (`project_id`, `log_id`),
  KEY `idx_sales_control_change_building` (`building_id`),
  KEY `idx_sales_control_change_space` (`space_id`),
  KEY `idx_sales_control_change_operator` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销控变更明细表';

INSERT INTO `sales_control_project` (`project_name`, `status`, `create_time`, `update_time`)
SELECT '龙泉项目', 'active', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM `sales_control_project` WHERE `status` = 'active');
