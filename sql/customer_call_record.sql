-- 客户通话记录表
CREATE TABLE IF NOT EXISTS `customer_call_record` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '通话记录ID',
  `customer_id` BIGINT(20) NOT NULL COMMENT '客户ID',
  `call_type` TINYINT(1) NOT NULL COMMENT '通话类型：1呼出 2呼入',
  `call_time` DATETIME NOT NULL COMMENT '通话时间',
  `call_duration` INT(11) DEFAULT NULL COMMENT '通话时长（秒）',
  `call_content` TEXT COMMENT '通话内容（文字记录）',
  `audio_url` VARCHAR(500) DEFAULT NULL COMMENT '录音文件URL（阶段2使用）',
  `transcript` TEXT DEFAULT NULL COMMENT '语音转文字结果（阶段2使用）',
  `ai_analysis` JSON DEFAULT NULL COMMENT 'AI分析结果JSON',
  `from_llm` TINYINT(1) DEFAULT 0 COMMENT '是否使用LLM分析：0否 1是',
  `salesperson_id` BIGINT(20) DEFAULT NULL COMMENT '销售人员ID',
  `salesperson_name` VARCHAR(50) DEFAULT NULL COMMENT '销售人员姓名',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `create_by` VARCHAR(64) DEFAULT '' COMMENT '创建者',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` VARCHAR(64) DEFAULT '' COMMENT '更新者',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_customer_id` (`customer_id`),
  KEY `idx_call_time` (`call_time`),
  KEY `idx_salesperson_id` (`salesperson_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户通话记录表';

-- AI分析结果JSON结构示例
-- {
--   "intentScore": 85,
--   "stage": "报价阶段",
--   "keyInfo": {
--     "demand": "发动机缸体",
--     "quantity": "增加20%",
--     "budget": null,
--     "decisionMaker": "李建国经理",
--     "competitor": null,
--     "timeline": "Q2"
--   },
--   "sentiment": "积极",
--   "nextAction": {
--     "action": "准备新报价方案",
--     "deadline": "2026-01-25",
--     "priority": "高"
--   },
--   "suggestion": "客户明确表达增量需求，意向度高。建议3天内提供详细报价方案。"
-- }
