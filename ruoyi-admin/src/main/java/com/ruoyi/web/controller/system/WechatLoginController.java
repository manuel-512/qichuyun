package com.ruoyi.web.controller.system;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.web.service.IWechatLoginService;

/**
 * 微信登录控制器
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/wechat")
public class WechatLoginController
{
    @Autowired
    private IWechatLoginService wechatLoginService;

    /**
     * 获取微信登录配置
     */
    @Anonymous
    @GetMapping("/config")
    public AjaxResult getConfig()
    {
        return AjaxResult.success(wechatLoginService.getWechatConfig());
    }

    /**
     * 生成微信登录二维码
     */
    @Anonymous
    @GetMapping("/qrcode")
    public AjaxResult generateQrCode()
    {
        Map<String, String> result = wechatLoginService.generateQrCode();
        return AjaxResult.success(result);
    }

    /**
     * 检查扫码状态
     */
    @Anonymous
    @GetMapping("/check")
    public AjaxResult checkScanStatus(@RequestParam("sceneCode") String sceneCode)
    {
        Map<String, Object> result = wechatLoginService.checkScanStatus(sceneCode);
        return AjaxResult.success(result);
    }

    /**
     * 处理微信扫码回调（扫描后）
     * 
     * 注意：此接口应由微信服务器调用或在微信内打开
     */
    @Anonymous
    @PostMapping("/scan")
    public AjaxResult handleScan(@RequestParam("sceneCode") String sceneCode,
                                  @RequestParam("openid") String openid)
    {
        boolean success = wechatLoginService.handleScan(sceneCode, openid);
        return success ? AjaxResult.success() : AjaxResult.error("处理失败");
    }

    /**
     * 处理微信确认登录（手机端确认）
     * 
     * 场景：用户在微信中扫描二维码后，点击确认登录
     */
    @Anonymous
    @PostMapping("/confirm")
    public AjaxResult handleConfirmLogin(@RequestParam("sceneCode") String sceneCode,
                                          @RequestParam("openid") String openid)
    {
        // 根据openid查询用户
        SysUser user = wechatLoginService.selectUserByOpenid(openid);
        
        if (user == null)
        {
            // 用户未绑定，返回特定状态码，前端引导用户绑定
            Map<String, Object> result = new HashMap<>();
            result.put("needBind", true);
            result.put("openid", openid);
            return AjaxResult.success("需要绑定账号", result);
        }
        
        // 用户已绑定，执行登录
        String token = wechatLoginService.handleConfirmLogin(sceneCode, user.getUserId());
        
        if (token == null)
        {
            return AjaxResult.error("登录失败");
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put(Constants.TOKEN, token);
        result.put("needBind", false);
        return AjaxResult.success("登录成功", result);
    }

    /**
     * 微信直接登录（已绑定用户）
     * 
     * 通过openid直接登录，适用于已绑定的用户
     */
    @Anonymous
    @PostMapping("/login")
    public AjaxResult wechatLogin(@RequestParam("openid") String openid)
    {
        String token = wechatLoginService.wechatLogin(openid);
        
        if (token == null)
        {
            return AjaxResult.error("登录失败，请使用账号密码登录");
        }
        
        AjaxResult ajax = AjaxResult.success();
        ajax.put(Constants.TOKEN, token);
        return ajax;
    }

    /**
     * 获取当前用户微信绑定状态
     */
    @GetMapping("/bind/status")
    public AjaxResult getBindStatus()
    {
        Long userId = SecurityUtils.getUserId();
        Map<String, Object> result = wechatLoginService.getBindStatus(userId);
        return AjaxResult.success(result);
    }

    /**
     * 绑定微信账号
     * 
     * @param openid 微信OpenID
     * @param unionid 微信UnionID（可选）
     * @param nickname 微信昵称
     * @param avatar 微信头像
     */
    @PostMapping("/bind")
    public AjaxResult bindWechat(@RequestParam("openid") String openid,
                                  @RequestParam(value = "unionid", required = false) String unionid,
                                  @RequestParam(value = "nickname", required = false) String nickname,
                                  @RequestParam(value = "avatar", required = false) String avatar)
    {
        Long userId = SecurityUtils.getUserId();
        
        // 检查openid是否已被其他用户绑定
        SysUser existUser = wechatLoginService.selectUserByOpenid(openid);
        if (existUser != null && !existUser.getUserId().equals(userId))
        {
            return AjaxResult.error("该微信账号已被其他用户绑定");
        }
        
        boolean success = wechatLoginService.bindWechat(userId, openid, unionid, nickname, avatar);
        return success ? AjaxResult.success("绑定成功") : AjaxResult.error("绑定失败");
    }

    /**
     * 解绑微信账号
     */
    @PostMapping("/unbind")
    public AjaxResult unbindWechat()
    {
        Long userId = SecurityUtils.getUserId();
        boolean success = wechatLoginService.unbindWechat(userId);
        return success ? AjaxResult.success("解绑成功") : AjaxResult.error("解绑失败");
    }

    /**
     * 模拟微信扫码登录（测试用）
     * 
     * 用于开发测试，模拟微信扫码后的回调
     */
    @Anonymous
    @PostMapping("/mock/scan")
    public AjaxResult mockScan(@RequestParam("sceneCode") String sceneCode,
                                @RequestParam(value = "openid", defaultValue = "test_openid_123") String openid)
    {
        // 生成测试用的openid
        String testOpenid = "test_" + System.currentTimeMillis();
        
        boolean success = wechatLoginService.handleScan(sceneCode, testOpenid);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("testOpenid", testOpenid);
        result.put("sceneCode", sceneCode);
        
        return AjaxResult.success("模拟扫描成功", result);
    }

    /**
     * 模拟微信确认登录（测试用）
     */
    @Anonymous
    @PostMapping("/mock/confirm")
    public AjaxResult mockConfirm(@RequestParam("sceneCode") String sceneCode,
                                   @RequestParam("userId") Long userId)
    {
        String token = wechatLoginService.handleConfirmLogin(sceneCode, userId);
        
        if (token == null)
        {
            return AjaxResult.error("确认登录失败");
        }
        
        AjaxResult ajax = AjaxResult.success();
        ajax.put(Constants.TOKEN, token);
        return ajax;
    }
}
