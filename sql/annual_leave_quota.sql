-- =============================================
-- 年假额度管理表
-- =============================================

-- 创建年假额度表
CREATE TABLE IF NOT EXISTS `annual_leave_quota` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `employee_id` bigint NOT NULL COMMENT '员工ID',
  `employee_name` varchar(50) NOT NULL COMMENT '员工姓名',
  `year` int NOT NULL COMMENT '年份',
  `total_days` decimal(5,1) NOT NULL DEFAULT 5.0 COMMENT '年假总天数',
  `used_days` decimal(5,1) NOT NULL DEFAULT 0.0 COMMENT '已使用天数',
  `remaining_days` decimal(5,1) NOT NULL DEFAULT 5.0 COMMENT '剩余天数',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employee_year` (`employee_id`, `year`),
  KEY `idx_employee_id` (`employee_id`),
  KEY `idx_year` (`year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='年假额度管理表';

-- 为leave_application表添加is_paid字段
ALTER TABLE `leave_application`
ADD COLUMN `is_paid` tinyint NOT NULL DEFAULT 0 COMMENT '是否带薪(0=否,1=是)' AFTER `leave_days`;
