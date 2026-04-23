-- =============================================
-- 企宣部智能运营管理：AI分析相关表
-- 执行库：ry-vue
-- 创建时间：2026-03-26
-- =============================================

-- 1. 抖音评论表
CREATE TABLE IF NOT EXISTS publicity_douyin_comment (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  comment_id VARCHAR(100) NOT NULL COMMENT '评论ID',
  video_id VARCHAR(100) NOT NULL COMMENT '视频ID',
  account_id VARCHAR(100) DEFAULT NULL COMMENT '关联账号ID',
  user_id VARCHAR(100) NOT NULL COMMENT '评论用户ID',
  user_name VARCHAR(100) DEFAULT NULL COMMENT '评论用户昵称',
  user_avatar VARCHAR(500) DEFAULT NULL COMMENT '用户头像',
  comment_content TEXT NOT NULL COMMENT '评论内容',
  parent_comment_id VARCHAR(100) DEFAULT NULL COMMENT '父评论ID（回复）',
  like_count INT(11) DEFAULT 0 COMMENT '点赞数',
  reply_count INT(11) DEFAULT 0 COMMENT '回复数',
  comment_time DATETIME DEFAULT NULL COMMENT '评论时间',
  is_analyzed CHAR(1) DEFAULT '0' COMMENT '是否已分析（0未分析 1已分析）',
  collect_time DATETIME DEFAULT NULL COMMENT '采集时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_comment_id (comment_id),
  KEY idx_video_id (video_id),
  KEY idx_user_id (user_id),
  KEY idx_is_analyzed (is_analyzed),
  KEY idx_comment_time (comment_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='抖音评论表';

-- 2. AI评论分析结果表
CREATE TABLE IF NOT EXISTS publicity_comment_analysis (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  comment_id VARCHAR(100) NOT NULL COMMENT '评论ID',
  intention_score INT(3) DEFAULT 0 COMMENT '意向度评分（0-100）',
  intention_level VARCHAR(20) DEFAULT 'low' COMMENT '意向等级：low低/medium中/high高',
  sentiment VARCHAR(20) DEFAULT 'neutral' COMMENT '情感倾向：positive正面/neutral中性/negative负面',
  keywords VARCHAR(500) DEFAULT NULL COMMENT '提取的关键词（JSON数组）',
  intention_type VARCHAR(50) DEFAULT NULL COMMENT '意向类型：consult咨询/price询价/location问地址/other其他',
  ai_summary VARCHAR(500) DEFAULT NULL COMMENT 'AI分析摘要',
  is_lead CHAR(1) DEFAULT '0' COMMENT '是否转为线索（0否 1是）',
  analysis_time DATETIME DEFAULT NULL COMMENT '分析时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_comment_id (comment_id),
  KEY idx_intention_score (intention_score DESC),
  KEY idx_intention_level (intention_level),
  KEY idx_is_lead (is_lead)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI评论分析结果表';

-- 3. AI智能线索表
CREATE TABLE IF NOT EXISTS publicity_intelligent_lead (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  lead_no VARCHAR(50) NOT NULL COMMENT '线索编号',
  comment_id VARCHAR(100) NOT NULL COMMENT '来源评论ID',
  video_id VARCHAR(100) NOT NULL COMMENT '来源视频ID',
  user_id VARCHAR(100) NOT NULL COMMENT '用户ID',
  user_name VARCHAR(100) DEFAULT NULL COMMENT '用户昵称',
  user_avatar VARCHAR(500) DEFAULT NULL COMMENT '用户头像',
  intention_score INT(3) DEFAULT 0 COMMENT '意向度评分',
  intention_type VARCHAR(50) DEFAULT NULL COMMENT '意向类型',
  comment_content TEXT COMMENT '评论内容',
  ai_analysis VARCHAR(500) DEFAULT NULL COMMENT 'AI分析结果',
  lead_status VARCHAR(20) DEFAULT 'pending' COMMENT '线索状态：pending待跟进/following跟进中/converted已转化/invalid无效',
  assign_to VARCHAR(64) DEFAULT NULL COMMENT '分配给（用户ID）',
  assign_time DATETIME DEFAULT NULL COMMENT '分配时间',
  follow_count INT(11) DEFAULT 0 COMMENT '跟进次数',
  last_follow_time DATETIME DEFAULT NULL COMMENT '最后跟进时间',
  converted_time DATETIME DEFAULT NULL COMMENT '转化时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_lead_no (lead_no),
  KEY idx_comment_id (comment_id),
  KEY idx_user_id (user_id),
  KEY idx_lead_status (lead_status),
  KEY idx_intention_score (intention_score DESC),
  KEY idx_assign_to (assign_to)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI智能线索表';

-- 4. 转化漏斗数据表
CREATE TABLE IF NOT EXISTS publicity_conversion_funnel (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  account_id VARCHAR(100) NOT NULL COMMENT '账号ID',
  stat_date DATE NOT NULL COMMENT '统计日期',
  view_count BIGINT(20) DEFAULT 0 COMMENT '浏览量',
  interaction_count BIGINT(20) DEFAULT 0 COMMENT '互动量（点赞+评论+转发）',
  comment_count INT(11) DEFAULT 0 COMMENT '评论数',
  high_intention_count INT(11) DEFAULT 0 COMMENT '高意向评论数',
  lead_count INT(11) DEFAULT 0 COMMENT '线索数',
  converted_count INT(11) DEFAULT 0 COMMENT '转化数',
  view_to_interaction_rate DECIMAL(10,2) DEFAULT 0.00 COMMENT '浏览到互动转化率（%）',
  interaction_to_comment_rate DECIMAL(10,2) DEFAULT 0.00 COMMENT '互动到评论转化率（%）',
  comment_to_lead_rate DECIMAL(10,2) DEFAULT 0.00 COMMENT '评论到线索转化率（%）',
  lead_to_converted_rate DECIMAL(10,2) DEFAULT 0.00 COMMENT '线索到成交转化率（%）',
  overall_conversion_rate DECIMAL(10,2) DEFAULT 0.00 COMMENT '整体转化率（%）',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_account_date (account_id, stat_date),
  KEY idx_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='转化漏斗数据表';
