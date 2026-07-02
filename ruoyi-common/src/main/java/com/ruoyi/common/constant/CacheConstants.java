package com.ruoyi.common.constant;

/**
 * 缓存的key 常量
 * 
 * @author ruoyi
 */
public class CacheConstants
{
    /**
     * 登录用户 redis key
     */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";

    /**
     * 刷新令牌 redis key
     */
    public static final String REFRESH_TOKEN_KEY = "refresh_tokens:";

    /**
     * 验证码 redis key
     */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";

    /**
     * 短信验证码 redis key
     */
    public static final String SMS_CODE_KEY = "sms_codes:";

    /**
     * 短信发送冷却 redis key
     */
    public static final String SMS_SEND_LOCK_KEY = "sms_send_lock:";

    /**
     * 短信发送次数 redis key
     */
    public static final String SMS_SEND_COUNT_KEY = "sms_send_count:";

    /**
     * 参数管理 cache key
     */
    public static final String SYS_CONFIG_KEY = "sys_config:";

    /**
     * 字典管理 cache key
     */
    public static final String SYS_DICT_KEY = "sys_dict:";

    /**
     * 防重提交 redis key
     */
    public static final String REPEAT_SUBMIT_KEY = "repeat_submit:";

    /**
     * 限流 redis key
     */
    public static final String RATE_LIMIT_KEY = "rate_limit:";

    /**
     * 登录账户密码错误次数 redis key
     */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";

    /**
     * 微信扫码登录 redis key
     */
    public static final String WECHAT_LOGIN_KEY = "wechat_login:";

    /**
     * 微信绑定状态 redis key
     */
    public static final String WECHAT_BIND_KEY = "wechat_bind:";

    /**
     * 微信OAuth state redis key
     */
    public static final String WECHAT_OAUTH_STATE_KEY = "wechat_oauth_state:";

    /**
     * 微信登录一次性票据 redis key
     */
    public static final String WECHAT_LOGIN_TICKET_KEY = "wechat_login_ticket:";

    /**
     * 微信绑定一次性票据 redis key
     */
    public static final String WECHAT_BIND_TICKET_KEY = "wechat_bind_ticket:";

    /**
     * Apple login bind ticket redis key
     */
    public static final String APPLE_BIND_TICKET_KEY = "apple_bind_ticket:";

    /**
     * SMS first-bind ticket redis key
     */
    public static final String SMS_BIND_TICKET_KEY = "sms_bind_ticket:";
}
