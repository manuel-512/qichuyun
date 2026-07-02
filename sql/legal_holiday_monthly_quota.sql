-- Company monthly legal holiday quota.
-- National holiday rows stay in legal_holiday_config. This table stores the company override used by day-off quota.

CREATE TABLE IF NOT EXISTS `legal_holiday_monthly_quota` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `year` int NOT NULL COMMENT 'Year',
  `month` tinyint NOT NULL COMMENT 'Month 1-12',
  `national_holiday_days` decimal(4,1) NOT NULL DEFAULT 0.0 COMMENT 'National legal holiday days in this month',
  `company_holiday_days` decimal(4,1) NOT NULL DEFAULT 0.0 COMMENT 'Company legal holiday quota in this month',
  `customized` tinyint NOT NULL DEFAULT 0 COMMENT 'Customized flag: 0 no, 1 yes',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT 'Create time',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Update time',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_year_month` (`year`, `month`),
  KEY `idx_year` (`year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Company monthly legal holiday quota';
