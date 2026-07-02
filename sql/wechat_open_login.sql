-- ========================================================
-- 微信开放平台 Web/App 登录升级脚本
-- 编码: UTF-8
-- 说明: 移动应用与网站应用的 openid 不同，使用独立绑定表保存 appid + openid，并用 unionid 做跨端识别。
-- ========================================================

CREATE TABLE IF NOT EXISTS sys_user_wechat (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '系统用户ID',
    app_type VARCHAR(16) NOT NULL COMMENT '应用类型：WEB/APP',
    appid VARCHAR(64) NOT NULL COMMENT '微信开放平台应用ID',
    openid VARCHAR(64) NOT NULL COMMENT '当前应用下的OpenID',
    unionid VARCHAR(64) DEFAULT NULL COMMENT '微信开放平台UnionID',
    nickname VARCHAR(100) DEFAULT NULL COMMENT '微信昵称',
    avatar VARCHAR(500) DEFAULT NULL COMMENT '微信头像URL',
    bind_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
    last_login_time DATETIME DEFAULT NULL COMMENT '最近微信登录时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_app_openid (appid, openid),
    UNIQUE KEY uk_user_app (user_id, app_type),
    KEY idx_unionid (unionid),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户微信开放平台绑定表';

-- 可选迁移：如果历史 sys_user.wechat_openid 已有数据，把它迁移为 WEB 端绑定。
-- 生产执行前请确认历史 openid 确实来自网站应用 wx24180ad15b3d4eaf。
INSERT INTO sys_user_wechat (
    user_id, app_type, appid, openid, unionid, nickname, avatar, bind_time, create_time
)
SELECT
    user_id,
    'WEB',
    'wx24180ad15b3d4eaf',
    wechat_openid,
    wechat_unionid,
    wechat_nickname,
    wechat_avatar,
    COALESCE(wechat_bind_time, NOW()),
    NOW()
FROM sys_user
WHERE wechat_openid IS NOT NULL
  AND wechat_openid <> ''
  AND NOT EXISTS (
      SELECT 1 FROM sys_user_wechat w
      WHERE w.appid = 'wx24180ad15b3d4eaf'
        AND w.openid = sys_user.wechat_openid
  );

-- 参数表仅保存非敏感配置。AppSecret 请通过环境变量 WECHAT_WEB_APPSECRET / WECHAT_APP_APPSECRET 注入。
INSERT INTO sys_config (config_name, config_key, config_value, config_type, create_by, create_time, remark)
SELECT '微信登录启用状态', 'wechat.login.enabled', 'true', 'Y', 'admin', NOW(), '是否启用微信开放平台登录'
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'wechat.login.enabled');
