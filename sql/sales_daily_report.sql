-- 招商日报：表结构与菜单

CREATE TABLE IF NOT EXISTS `daily_sales_report` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `report_date` date NOT NULL COMMENT '日报日期',
  `user_id` bigint NOT NULL COMMENT '员工ID',
  `user_name` varchar(80) NOT NULL COMMENT '员工姓名快照',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `dept_name` varchar(80) DEFAULT NULL COMMENT '部门名称快照',
  `status` varchar(20) NOT NULL DEFAULT 'draft' COMMENT 'draft/submitted/returned/locked',
  `completion_rate` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '完成率',
  `customer_situation` text COMMENT '客情段落',
  `summary_text` text COMMENT '微信群格式文本快照',
  `submit_time` datetime DEFAULT NULL COMMENT '提交时间',
  `review_by` bigint DEFAULT NULL COMMENT '审核人',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `review_comment` varchar(500) DEFAULT NULL COMMENT '审核意见',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_daily_sales_report_user_date` (`user_id`, `report_date`),
  KEY `idx_daily_sales_report_date` (`report_date`),
  KEY `idx_daily_sales_report_status` (`status`),
  KEY `idx_daily_sales_report_dept` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='招商日报主表';

CREATE TABLE IF NOT EXISTS `daily_sales_metric` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `report_id` bigint NOT NULL COMMENT '日报ID',
  `metric_code` varchar(40) NOT NULL COMMENT '指标编码',
  `metric_name` varchar(80) NOT NULL COMMENT '指标名称',
  `actual_value` int NOT NULL DEFAULT 0 COMMENT '完成数',
  `target_value` int NOT NULL DEFAULT 0 COMMENT '目标数',
  `auto_value` int NOT NULL DEFAULT 0 COMMENT '系统自动统计值',
  `manual_value` int NOT NULL DEFAULT 0 COMMENT '人工修正值',
  `source_type` varchar(20) NOT NULL DEFAULT 'manual' COMMENT 'auto/manual/mixed',
  `sort_order` int NOT NULL DEFAULT 0 COMMENT '排序',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_daily_sales_metric_report_code` (`report_id`, `metric_code`),
  KEY `idx_daily_sales_metric_report` (`report_id`),
  CONSTRAINT `fk_daily_sales_metric_report` FOREIGN KEY (`report_id`) REFERENCES `daily_sales_report` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='招商日报指标明细';

-- 全员可见菜单：把招商日报菜单授权给当前所有启用角色。
INSERT INTO sys_menu
(menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT '招商日报', 0, 7, 'salesDailyReport', NULL, '', '', 1, 0, 'M', '0', '0', '', 'chart', 'admin', sysdate(), '', NULL, '招商日报'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE path = 'salesDailyReport' AND parent_id = 0);

SET @sales_daily_parent_id = (SELECT menu_id FROM sys_menu WHERE path = 'salesDailyReport' AND parent_id = 0 LIMIT 1);

INSERT INTO sys_menu
(menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
SELECT '日报看板', @sales_daily_parent_id, 1, 'dashboard', 'system/salesDailyReport/index', '', '', 1, 0, 'C', '0', '0', '', 'dashboard', 'admin', sysdate(), '', NULL, '招商日报卡片墙'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = @sales_daily_parent_id AND path = 'dashboard');

SET @sales_daily_dashboard_id = (SELECT menu_id FROM sys_menu WHERE parent_id = @sales_daily_parent_id AND path = 'dashboard' LIMIT 1);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT role_id, @sales_daily_parent_id FROM sys_role WHERE del_flag = '0' AND status = '0';

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT role_id, @sales_daily_dashboard_id FROM sys_role WHERE del_flag = '0' AND status = '0';
