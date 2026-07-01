-- =============================================
-- 用户精准位置表 user_location
-- 用于存储App端获取的精准GPS位置，供Web端共享使用
-- =============================================

DROP TABLE IF EXISTS user_location;
CREATE TABLE user_location (
  id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  user_id       BIGINT NOT NULL COMMENT '用户ID',
  latitude      DECIMAL(10,6) NOT NULL COMMENT '纬度',
  longitude     DECIMAL(10,6) NOT NULL COMMENT '经度',
  accuracy      INT COMMENT '精度（米）',
  upload_time   DATETIME NOT NULL COMMENT '上传时间',
  create_time   DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户精准位置表';

-- =============================================
-- 说明：
-- 1. App端在 onShow 时自动获取原生GPS并上传到本表
-- 2. Web端在定位时先查询本表，如果有有效位置则使用
-- 3. 有效时间：建议10分钟内
-- =============================================
