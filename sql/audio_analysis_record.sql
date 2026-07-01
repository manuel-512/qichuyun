-- 录音AI分析表
CREATE TABLE IF NOT EXISTS `audio_analysis_record` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `customer_id` bigint(20) DEFAULT NULL COMMENT '客户ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `user_name` varchar(50) NOT NULL COMMENT '用户名',
  `file_url` varchar(500) NOT NULL COMMENT '录音文件URL',
  `transcript_text` text COMMENT '识别文本',
  `ai_analysis` text COMMENT 'AI分析结果',
  `duration` int(11) DEFAULT 0 COMMENT '通话时长(秒)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_customer_id` (`customer_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='录音AI分析表';
