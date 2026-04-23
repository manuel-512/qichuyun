-- =============================================
-- 企宣部抖音模块升级：账号授权字段 + 视频数据表
-- 执行库：ry-vue
-- =============================================

-- 1) 账号授权字段补充
ALTER TABLE publicity_douyin_account
  ADD COLUMN access_token VARCHAR(255) DEFAULT NULL COMMENT '访问Token',
  ADD COLUMN refresh_token VARCHAR(255) DEFAULT NULL COMMENT '刷新Token',
  ADD COLUMN token_expire_time DATETIME DEFAULT NULL COMMENT 'Token过期时间',
  ADD COLUMN union_id VARCHAR(100) DEFAULT NULL COMMENT 'UnionID',
  ADD COLUMN auth_scope VARCHAR(255) DEFAULT NULL COMMENT '授权Scope',
  ADD COLUMN authorize_time DATETIME DEFAULT NULL COMMENT '授权时间';

-- 2) 抖音视频数据表
CREATE TABLE IF NOT EXISTS publicity_douyin_video (
  id BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  video_id VARCHAR(100) NOT NULL COMMENT '视频ID',
  account_id VARCHAR(100) NOT NULL COMMENT '账号ID',
  title VARCHAR(500) DEFAULT NULL COMMENT '视频标题',
  cover_url VARCHAR(500) DEFAULT NULL COMMENT '封面URL',
  video_url VARCHAR(500) DEFAULT NULL COMMENT '视频URL',
  play_count BIGINT(20) DEFAULT 0 COMMENT '播放量',
  like_count BIGINT(20) DEFAULT 0 COMMENT '点赞量',
  comment_count INT(11) DEFAULT 0 COMMENT '评论量',
  share_count INT(11) DEFAULT 0 COMMENT '分享量',
  collect_count INT(11) DEFAULT 0 COMMENT '收藏量',
  publish_time DATETIME DEFAULT NULL COMMENT '发布时间',
  collect_time DATETIME DEFAULT NULL COMMENT '采集时间',
  create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  remark VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_video_id (video_id),
  KEY idx_account_id (account_id),
  KEY idx_publish_time (publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='企宣部-抖音视频数据表';
