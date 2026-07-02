package com.ruoyi.web.service;

import java.util.Map;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;

/**
 * 微信开放平台登录服务接口
 */
public interface IWechatLoginService
{
    /** 网站应用登录 */
    String buildWebLoginUrl(String mode, String redirect);

    /** 网站应用回调，返回前端回调地址 */
    String handleWebCallback(String code, String state);

    /** App移动应用登录 */
    Map<String, Object> appLogin(String code, Boolean rememberMe, Boolean appClient, String trustedDeviceId,
                                 TrustedDeviceCandidateBody candidate);

    /** 登录用户通过App移动应用授权绑定当前账号 */
    void bindCurrentAppUser(String code, Long userId);

    /** 消费网站应用回调生成的一次性登录票据 */
    Map<String, Object> consumeLoginTicket(String ticket, Boolean rememberMe);

    /** 使用一次性绑定票据绑定已有账号并登录 */
    Map<String, Object> bindByTicket(String ticket, String username, String password, Boolean rememberMe,
                                     Boolean appClient, String trustedDeviceId, TrustedDeviceCandidateBody candidate);

    /** 使用短信验证码绑定已有账号并登录 */
    Map<String, Object> bindBySmsTicket(String ticket, String phonenumber, String smsCode, Boolean rememberMe,
                                        Boolean appClient, String trustedDeviceId, TrustedDeviceCandidateBody candidate);

    /** 登录用户绑定当前微信票据 */
    void bindCurrentUser(String ticket, Long userId);

    /** 登录用户解绑微信 */
    boolean unbindWechat(Long userId, String appType);

    /** 获取用户微信绑定状态 */
    Map<String, Object> getBindStatus(Long userId);

    /** 获取微信登录配置信息 */
    Map<String, Object> getWechatConfig();
}
