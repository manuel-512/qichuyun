-- ========================================================
-- 微信登录功能数据库脚本
-- 执行方式: 在MySQL中执行以下SQL语句
-- ========================================================

-- 1. 在 sys_user 表中添加微信相关字段
ALTER TABLE sys_user 
ADD COLUMN wechat_openid VARCHAR(64) DEFAULT NULL COMMENT '微信OpenID',
ADD COLUMN wechat_unionid VARCHAR(64) DEFAULT NULL COMMENT '微信UnionID',
ADD COLUMN wechat_bind_status CHAR(1) DEFAULT '0' COMMENT '微信绑定状态（0-未绑定 1-已绑定）',
ADD COLUMN wechat_bind_time DATETIME DEFAULT NULL COMMENT '微信绑定时间',
ADD COLUMN wechat_nickname VARCHAR(64) DEFAULT NULL COMMENT '微信昵称',
ADD COLUMN wechat_avatar VARCHAR(255) DEFAULT NULL COMMENT '微信头像URL';

-- 2. 创建微信登录OpenID唯一索引（防止重复绑定）
CREATE UNIQUE INDEX idx_wechat_openid ON sys_user(wechat_openid);

-- 3. 创建微信扫码登录临时状态表（用于存储扫码登录的临时状态）
CREATE TABLE sys_wechat_login_qrcode (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    scene_code VARCHAR(64) NOT NULL COMMENT '场景码（二维码标识）',
    qr_code_url VARCHAR(255) DEFAULT NULL COMMENT '二维码图片URL',
    status CHAR(1) DEFAULT '0' COMMENT '状态（0-待扫描 1-已扫描 2-已确认 3-已过期）',
    openid VARCHAR(64) DEFAULT NULL COMMENT '微信OpenID',
    user_id BIGINT DEFAULT NULL COMMENT '绑定的用户ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_scene_code (scene_code),
    INDEX idx_status (status),
    INDEX idx_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='微信扫码登录二维码临时状态表';

-- 4. 添加微信登录相关配置
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, update_by, update_time, remark) 
VALUES 
('微信小程序/公众号AppID', 'wechat.appid', 'your_appid_here', 'Y', 'admin', NOW(), 'admin', NOW(), '微信开放平台申请的AppID'),
('微信小程序/公众号AppSecret', 'wechat.appsecret', 'your_appsecret_here', 'Y', 'admin', NOW(), 'admin', NOW(), '微信开放平台申请的AppSecret'),
('微信登录二维码有效期(秒)', 'wechat.qrcode.expire', '300', 'Y', 'admin', NOW(), 'admin', NOW(), '微信扫码登录二维码有效期，默认5分钟'),
('微信登录启用状态', 'wechat.login.enabled', 'true', 'Y', 'admin', NOW(), 'admin', NOW(), '是否启用微信登录功能');

-- 5. 修改 sys_user 表，支持通过OpenID查询用户
-- 注意: 以下查询用于验证字段添加成功
SELECT column_name, column_comment 
FROM information_schema.columns 
WHERE table_name = 'sys_user' 
AND column_name LIKE 'wechat%';
