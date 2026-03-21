package com.ruoyi.web.service;

import java.util.Map;
import com.ruoyi.common.core.domain.entity.SysUser;

/**
 * 微信登录服务接口
 * 
 * @author ruoyi
 */
public interface IWechatLoginService
{
    /**
     * 生成微信登录二维码
     * 
     * @return 包含场景码和二维码URL的Map
     */
    public Map<String, String> generateQrCode();

    /**
     * 检查扫码状态
     * 
     * @param sceneCode 场景码
     * @return 状态信息
     */
    public Map<String, Object> checkScanStatus(String sceneCode);

    /**
     * 处理微信扫码回调（扫描后）
     * 
     * @param sceneCode 场景码
     * @param openid 微信OpenID
     * @return 结果
     */
    public boolean handleScan(String sceneCode, String openid);

    /**
     * 处理微信确认登录
     * 
     * @param sceneCode 场景码
     * @param userId 用户ID（扫码后绑定的用户）
     * @return 登录token
     */
    public String handleConfirmLogin(String sceneCode, Long userId);

    /**
     * 通过微信OpenID查询用户
     * 
     * @param openid 微信OpenID
     * @return 用户信息
     */
    public SysUser selectUserByOpenid(String openid);

    /**
     * 绑定微信账号
     * 
     * @param userId 用户ID
     * @param openid 微信OpenID
     * @param unionid 微信UnionID
     * @param nickname 微信昵称
     * @param avatar 微信头像
     * @return 结果
     */
    public boolean bindWechat(Long userId, String openid, String unionid, String nickname, String avatar);

    /**
     * 解绑微信账号
     * 
     * @param userId 用户ID
     * @return 结果
     */
    public boolean unbindWechat(Long userId);

    /**
     * 获取用户微信绑定状态
     * 
     * @param userId 用户ID
     * @return 绑定状态信息
     */
    public Map<String, Object> getBindStatus(Long userId);

    /**
     * 微信登录（扫码后直接登录）
     * 
     * @param openid 微信OpenID
     * @return 登录token
     */
    public String wechatLogin(String openid);

    /**
     * 获取微信登录配置信息（前端用）
     * 
     * @return 配置信息
     */
    public Map<String, Object> getWechatConfig();
}
