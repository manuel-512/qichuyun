-- =============================================
-- 成交档案工作台 - 表结构和单菜单初始化
-- 说明：只新增一个可见菜单「成交档案」，其余为按钮权限。
-- 编码要求：执行本脚本时必须使用 UTF-8/utf8mb4，避免中文菜单和注释乱码。
-- =============================================

SET NAMES utf8mb4;
SET character_set_client = utf8mb4;
SET character_set_connection = utf8mb4;
SET character_set_results = utf8mb4;

CREATE TABLE IF NOT EXISTS `park_entry_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_no` varchar(50) NOT NULL COMMENT '成交单号',
  `customer_id` bigint(20) DEFAULT NULL COMMENT '关联客户ID',
  `sales_specialist_id` bigint(20) DEFAULT NULL COMMENT '招商专员ID',
  `sales_specialist_name` varchar(50) DEFAULT NULL COMMENT '招商专员姓名',
  `company_name` varchar(120) NOT NULL COMMENT '企业名称',
  `contact_phone` varchar(30) DEFAULT NULL COMMENT '联系电话',
  `legal_person` varchar(50) DEFAULT NULL COMMENT '法人姓名',
  `park_name` varchar(120) DEFAULT NULL COMMENT '园区名称',
  `factory_room_no` varchar(120) NOT NULL COMMENT '厂房/房源号',
  `dormitory_room_no` varchar(120) NOT NULL COMMENT '宿舍/房源号',
  `area` decimal(12,2) DEFAULT NULL COMMENT '面积',
  `total_house_payment` decimal(14,2) NOT NULL COMMENT '总房款',
  `first_payment_amount` decimal(14,2) NOT NULL COMMENT '首付款金额',
  `first_payment_ratio` decimal(8,2) NOT NULL COMMENT '首付款比例',
  `loan_amount` decimal(14,2) NOT NULL COMMENT '贷款金额',
  `loan_disbursement_amount` decimal(14,2) DEFAULT NULL COMMENT '放款金额',
  `annual_interest_rate` decimal(8,4) NOT NULL COMMENT '年利率',
  `bank_name` varchar(120) NOT NULL COMMENT '银行',
  `current_step` varchar(40) DEFAULT 'intention' COMMENT '当前节点',
  `status` varchar(30) DEFAULT 'draft' COMMENT '主单状态',
  `deposit_date` date DEFAULT NULL COMMENT '下定日期',
  `access_date` date DEFAULT NULL COMMENT '准入日期',
  `contract_date` date DEFAULT NULL COMMENT '签约日期',
  `first_payment_date` date DEFAULT NULL COMMENT '首付日期',
  `loan_date` date DEFAULT NULL COMMENT '放款日期',
  `power_legal_name` varchar(50) DEFAULT NULL COMMENT '电力开户法人姓名',
  `power_legal_phone` varchar(30) DEFAULT NULL COMMENT '电力开户法人联系电话',
  `power_finance_name` varchar(50) DEFAULT NULL COMMENT '电力开户财务姓名',
  `power_finance_phone` varchar(30) DEFAULT NULL COMMENT '电力开户财务联系电话',
  `power_electric_name` varchar(50) DEFAULT NULL COMMENT '电力开户电气姓名',
  `power_electric_phone` varchar(30) DEFAULT NULL COMMENT '电力开户电气联系电话',
  `deadline_time` datetime DEFAULT NULL COMMENT '当前节点截止时间',
  `process_deadline_time` datetime DEFAULT NULL COMMENT '整单16天截止时间',
  `finish_time` datetime DEFAULT NULL COMMENT '办结时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_customer_id` (`customer_id`),
  KEY `idx_sales_specialist_id` (`sales_specialist_id`),
  KEY `idx_company_name` (`company_name`),
  KEY `idx_current_step` (`current_step`),
  KEY `idx_status` (`status`),
  KEY `idx_factory_room_no` (`factory_room_no`),
  KEY `idx_dormitory_room_no` (`dormitory_room_no`),
  KEY `idx_deadline_time` (`deadline_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成交档案主单';

CREATE TABLE IF NOT EXISTS `park_entry_step` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_id` bigint(20) NOT NULL COMMENT '入园主单ID',
  `step_code` varchar(40) NOT NULL COMMENT '节点编码',
  `step_name` varchar(60) NOT NULL COMMENT '节点名称',
  `step_sort` int(11) NOT NULL COMMENT '节点排序',
  `status` varchar(30) DEFAULT 'pending' COMMENT '节点状态',
  `handler_id` bigint(20) DEFAULT NULL COMMENT '办理人ID',
  `handler_name` varchar(500) DEFAULT NULL COMMENT '办理人员姓名，多个用顿号分隔',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `deadline_time` datetime DEFAULT NULL COMMENT '截止时间',
  `finish_time` datetime DEFAULT NULL COMMENT '完成时间',
  `form_json` text COMMENT '节点表单JSON',
  `audit_comment` varchar(500) DEFAULT NULL COMMENT '审核意见',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_step` (`order_id`,`step_code`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_step_code` (`step_code`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_park_entry_step_order` FOREIGN KEY (`order_id`) REFERENCES `park_entry_order` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成交档案节点';

CREATE TABLE IF NOT EXISTS `park_entry_material` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_id` bigint(20) NOT NULL COMMENT '入园主单ID',
  `step_code` varchar(40) NOT NULL COMMENT '所属节点',
  `material_code` varchar(80) NOT NULL COMMENT '材料编码',
  `material_name` varchar(120) NOT NULL COMMENT '材料名称',
  `required_flag` char(1) DEFAULT '1' COMMENT '是否必传 1是 0否',
  `file_name` varchar(200) DEFAULT NULL COMMENT '文件名称',
  `file_path` varchar(500) DEFAULT NULL COMMENT '文件路径',
  `file_size` bigint(20) DEFAULT NULL COMMENT '文件大小',
  `upload_by` varchar(64) DEFAULT NULL COMMENT '上传人',
  `upload_time` datetime DEFAULT NULL COMMENT '上传时间',
  `audit_status` varchar(30) DEFAULT 'pending' COMMENT '审核状态',
  `audit_by` varchar(64) DEFAULT NULL COMMENT '审核人',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `audit_comment` varchar(500) DEFAULT NULL COMMENT '审核意见',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_step_code` (`step_code`),
  KEY `idx_audit_status` (`audit_status`),
  CONSTRAINT `fk_park_entry_material_order` FOREIGN KEY (`order_id`) REFERENCES `park_entry_order` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成交档案材料';

CREATE TABLE IF NOT EXISTS `park_entry_log` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_id` bigint(20) NOT NULL COMMENT '入园主单ID',
  `step_code` varchar(40) DEFAULT NULL COMMENT '节点编码',
  `action_type` varchar(40) NOT NULL COMMENT '操作类型',
  `action_name` varchar(80) NOT NULL COMMENT '操作名称',
  `action_content` varchar(1000) DEFAULT NULL COMMENT '操作内容',
  `operator_id` bigint(20) DEFAULT NULL COMMENT '操作人ID',
  `operator_name` varchar(50) DEFAULT NULL COMMENT '操作人姓名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_step_code` (`step_code`),
  KEY `idx_action_type` (`action_type`),
  CONSTRAINT `fk_park_entry_log_order` FOREIGN KEY (`order_id`) REFERENCES `park_entry_order` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成交档案操作日志';

CREATE TABLE IF NOT EXISTS `park_entry_remind` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_id` bigint(20) NOT NULL COMMENT '入园主单ID',
  `step_code` varchar(40) DEFAULT NULL COMMENT '节点编码',
  `remind_type` varchar(40) NOT NULL COMMENT '提醒类型',
  `remind_level` varchar(20) DEFAULT 'normal' COMMENT '提醒等级',
  `remind_title` varchar(120) NOT NULL COMMENT '提醒标题',
  `remind_content` varchar(500) DEFAULT NULL COMMENT '提醒内容',
  `status` varchar(20) DEFAULT 'todo' COMMENT '状态',
  `handler_id` bigint(20) DEFAULT NULL COMMENT '处理人ID',
  `handler_name` varchar(50) DEFAULT NULL COMMENT '处理人姓名',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_step_code` (`step_code`),
  KEY `idx_remind_type` (`remind_type`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_park_entry_remind_order` FOREIGN KEY (`order_id`) REFERENCES `park_entry_order` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成交档案提醒';

-- 单菜单初始化：只插入一个可见菜单，按钮权限挂在该菜单下。
-- 当前线上 sys_menu 包含 route_name 字段；本脚本按真实库结构补齐该字段。
-- 默认为顶层菜单，保证只新增一个可见入口；如需挂到客户管理下，可将 @parentId 改为 2107。
SET @parentId := 0;

DELETE FROM sys_menu WHERE perms LIKE 'system:parkEntry:%' OR menu_name IN ('入园流程', '成交档案');

SET @parkEntryMenuId := (SELECT IFNULL(MAX(menu_id), 3004) + 1 FROM sys_menu);

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@parkEntryMenuId, '成交档案', @parentId, 9, 'parkEntry', 'park/entry/index', NULL, 'ParkEntry', 1, 0, 'C', '0', '0', 'system:parkEntry:list', 'guide', 'admin', NOW(), '', NULL, '成交档案工作台');

INSERT INTO `sys_menu`
(`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@parkEntryMenuId + 1, '成交档案查询', @parkEntryMenuId, 1, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'system:parkEntry:query', '#', 'admin', NOW(), '', NULL, ''),
(@parkEntryMenuId + 2, '成交档案新增', @parkEntryMenuId, 2, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'system:parkEntry:add', '#', 'admin', NOW(), '', NULL, ''),
(@parkEntryMenuId + 3, '成交档案修改', @parkEntryMenuId, 3, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'system:parkEntry:edit', '#', 'admin', NOW(), '', NULL, ''),
(@parkEntryMenuId + 4, '成交档案删除', @parkEntryMenuId, 4, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'system:parkEntry:remove', '#', 'admin', NOW(), '', NULL, ''),
(@parkEntryMenuId + 5, '成交档案导出', @parkEntryMenuId, 5, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'system:parkEntry:export', '#', 'admin', NOW(), '', NULL, ''),
(@parkEntryMenuId + 6, '成交节点办理', @parkEntryMenuId, 6, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'system:parkEntry:step', '#', 'admin', NOW(), '', NULL, '');
