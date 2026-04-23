-- =============================================
-- 企宣部智能运营管理：抖音核心数据表
-- 执行库：ry-vue
-- 创建时间：2026-03-26
-- =============================================

-- 1. 热门话题表
CREATE TABLE IF NOT EXISTS publicity_douyin_hot_topic (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  topic_id VARCHAR(100) NOT NULL COMMENT '话题ID',
  topic_name VARCHAR(200) NOT NULL COMMENT '话题名称',
  topic_tag VARCHAR(100) DEFAULT NULL COMMENT '话题标签',
  view_count BIGINT(20) DEFAULT 0 COMMENT '浏览量',
  video_count INT(11) DEFAULT 0 COMMENT '视频数量',
  heat_score DECIMAL(10,2) DEFAULT 0.00 COMMENT '热度分数',
  trend_type VARCHAR(20) DEFAULT 'stable' COMMENT '趋势类型：rising上升/falling下降/stable平稳',
  trend_rate DECIMAL(10,2) DEFAULT 0.00 COMMENT '趋势变化率（%）',
  collect_time DATETIME DEFAULT NULL COMMENT '采集时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_topic_id (topic_id),
  KEY idx_heat_score (heat_score DESC),
  KEY idx_collect_time (collect_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='抖音热门话题表';

-- 2. 话题视频表
CREATE TABLE IF NOT EXISTS publicity_douyin_topic_video (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  video_id VARCHAR(100) NOT NULL COMMENT '视频ID',
  topic_id VARCHAR(100) DEFAULT NULL COMMENT '关联话题ID',
  title VARCHAR(500) NOT NULL COMMENT '视频标题',
  author_id VARCHAR(100) DEFAULT NULL COMMENT '作者ID',
  author_name VARCHAR(100) DEFAULT NULL COMMENT '作者昵称',
  cover_url VARCHAR(500) DEFAULT NULL COMMENT '封面图URL',
  video_url VARCHAR(500) DEFAULT NULL COMMENT '视频URL',
  play_count BIGINT(20) DEFAULT 0 COMMENT '播放量',
  like_count BIGINT(20) DEFAULT 0 COMMENT '点赞数',
  comment_count INT(11) DEFAULT 0 COMMENT '评论数',
  share_count INT(11) DEFAULT 0 COMMENT '转发数',
  collect_count INT(11) DEFAULT 0 COMMENT '收藏数',
  publish_time DATETIME DEFAULT NULL COMMENT '发布时间',
  collect_time DATETIME DEFAULT NULL COMMENT '采集时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_video_id (video_id),
  KEY idx_topic_id (topic_id),
  KEY idx_play_count (play_count DESC),
  KEY idx_publish_time (publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='抖音话题视频表';

-- 3. 抖音账号表
CREATE TABLE IF NOT EXISTS publicity_douyin_account (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  account_id VARCHAR(100) NOT NULL COMMENT '抖音账号ID',
  account_name VARCHAR(100) NOT NULL COMMENT '账号名称',
  account_avatar VARCHAR(500) DEFAULT NULL COMMENT '账号头像URL',
  fans_count BIGINT(20) DEFAULT 0 COMMENT '粉丝数',
  follow_count INT(11) DEFAULT 0 COMMENT '关注数',
  video_count INT(11) DEFAULT 0 COMMENT '作品数',
  like_count BIGINT(20) DEFAULT 0 COMMENT '获赞总数',
  is_company CHAR(1) DEFAULT '1' COMMENT '是否公司账号（0否 1是）',
  status CHAR(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  last_sync_time DATETIME DEFAULT NULL COMMENT '最后同步时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_account_id (account_id),
  KEY idx_is_company (is_company),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='抖音账号表';

-- 4. 账号数据快照表
CREATE TABLE IF NOT EXISTS publicity_douyin_account_snapshot (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  account_id VARCHAR(100) NOT NULL COMMENT '抖音账号ID',
  fans_count BIGINT(20) DEFAULT 0 COMMENT '粉丝数',
  video_count INT(11) DEFAULT 0 COMMENT '作品数',
  like_count BIGINT(20) DEFAULT 0 COMMENT '获赞数',
  fans_increase INT(11) DEFAULT 0 COMMENT '粉丝增量',
  snapshot_date DATE NOT NULL COMMENT '快照日期',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_account_date (account_id, snapshot_date),
  KEY idx_snapshot_date (snapshot_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账号数据快照表';
