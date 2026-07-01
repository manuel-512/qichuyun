-- 销售目标表结构优化
-- 将面积和金额目标合并到同一条记录

-- 1. 备份旧数据
CREATE TABLE IF NOT EXISTS `sales_target_backup` LIKE `sales_target`;
INSERT INTO `sales_target_backup` SELECT * FROM `sales_target`;

-- 2. 删除旧表
DROP TABLE IF EXISTS `sales_target`;

-- 3. 创建新表结构
CREATE TABLE `sales_target` (
  `target_id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '目标ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `user_name` varchar(50) NOT NULL COMMENT '用户姓名',
  `year` int(4) NOT NULL COMMENT '年份',

  -- 面积目标（平方米）
  `q1_area_target` decimal(15,2) DEFAULT 0.00 COMMENT '一季度面积目标',
  `q2_area_target` decimal(15,2) DEFAULT 0.00 COMMENT '二季度面积目标',
  `q3_area_target` decimal(15,2) DEFAULT 0.00 COMMENT '三季度面积目标',
  `q4_area_target` decimal(15,2) DEFAULT 0.00 COMMENT '四季度面积目标',
  `annual_area_target` decimal(15,2) DEFAULT 0.00 COMMENT '年度面积总目标',

  -- 金额目标（元）
  `q1_amount_target` decimal(15,2) DEFAULT 0.00 COMMENT '一季度金额目标',
  `q2_amount_target` decimal(15,2) DEFAULT 0.00 COMMENT '二季度金额目标',
  `q3_amount_target` decimal(15,2) DEFAULT 0.00 COMMENT '三季度金额目标',
  `q4_amount_target` decimal(15,2) DEFAULT 0.00 COMMENT '四季度金额目标',
  `annual_amount_target` decimal(15,2) DEFAULT 0.00 COMMENT '年度金额总目标',

  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`target_id`),
  UNIQUE KEY `uk_user_year` (`user_id`, `year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售目标表';

-- 4. 迁移旧数据（如果有）
-- 将面积和金额数据合并到同一条记录
INSERT INTO `sales_target` (
  `user_id`, `user_name`, `year`,
  `q1_area_target`, `q2_area_target`, `q3_area_target`, `q4_area_target`, `annual_area_target`,
  `q1_amount_target`, `q2_amount_target`, `q3_amount_target`, `q4_amount_target`, `annual_amount_target`
)
SELECT
  a.user_id,
  a.user_name,
  a.year,
  COALESCE(a.q1_target, 0), COALESCE(a.q2_target, 0), COALESCE(a.q3_target, 0), COALESCE(a.q4_target, 0), COALESCE(a.annual_target, 0),
  COALESCE(m.q1_target, 0), COALESCE(m.q2_target, 0), COALESCE(m.q3_target, 0), COALESCE(m.q4_target, 0), COALESCE(m.annual_target, 0)
FROM
  (SELECT * FROM sales_target_backup WHERE target_type = 'area') a
LEFT JOIN
  (SELECT * FROM sales_target_backup WHERE target_type = 'amount') m
ON a.user_id = m.user_id AND a.year = m.year
UNION
SELECT
  m.user_id,
  m.user_name,
  m.year,
  COALESCE(a.q1_target, 0), COALESCE(a.q2_target, 0), COALESCE(a.q3_target, 0), COALESCE(a.q4_target, 0), COALESCE(a.annual_target, 0),
  COALESCE(m.q1_target, 0), COALESCE(m.q2_target, 0), COALESCE(m.q3_target, 0), COALESCE(m.q4_target, 0), COALESCE(m.annual_target, 0)
FROM
  (SELECT * FROM sales_target_backup WHERE target_type = 'amount') m
LEFT JOIN
  (SELECT * FROM sales_target_backup WHERE target_type = 'area') a
ON m.user_id = a.user_id AND m.year = a.year
WHERE a.user_id IS NULL;
