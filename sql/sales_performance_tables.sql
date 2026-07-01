-- 销售目标表
CREATE TABLE IF NOT EXISTS `sales_target` (
  `target_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '目标ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `user_name` varchar(50) NOT NULL COMMENT '用户姓名',
  `year` int(4) NOT NULL COMMENT '年份',
  `target_type` varchar(20) NOT NULL COMMENT '指标类型：area=面积,amount=金额',
  `q1_target` decimal(15,2) DEFAULT 0.00 COMMENT '一季度目标',
  `q2_target` decimal(15,2) DEFAULT 0.00 COMMENT '二季度目标',
  `q3_target` decimal(15,2) DEFAULT 0.00 COMMENT '三季度目标',
  `q4_target` decimal(15,2) DEFAULT 0.00 COMMENT '四季度目标',
  `annual_target` decimal(15,2) DEFAULT 0.00 COMMENT '年度总目标',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`target_id`),
  UNIQUE KEY `uk_user_year_type` (`user_id`, `year`, `target_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售目标表';

-- 销售记录表
CREATE TABLE IF NOT EXISTS `sales_record` (
  `record_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `user_id` bigint(20) NOT NULL COMMENT '销售员ID',
  `user_name` varchar(50) NOT NULL COMMENT '销售员姓名',
  `unit_id` bigint(20) DEFAULT NULL COMMENT '房源ID',
  `unit_name` varchar(100) DEFAULT NULL COMMENT '房源号',
  `deal_area` decimal(10,2) DEFAULT 0.00 COMMENT '成交面积',
  `deal_amount` decimal(15,2) DEFAULT 0.00 COMMENT '成交金额',
  `deal_date` date NOT NULL COMMENT '成交日期',
  `deal_month` int(2) NOT NULL COMMENT '成交月份(1-12)',
  `deal_quarter` int(1) NOT NULL COMMENT '成交季度(1-4)',
  `deal_year` int(4) NOT NULL COMMENT '成交年份',
  `buyer_name` varchar(200) DEFAULT NULL COMMENT '购买企业名称',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`record_id`),
  KEY `idx_user_date` (`user_id`, `deal_date`),
  KEY `idx_year_quarter` (`deal_year`, `deal_quarter`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售记录表';
