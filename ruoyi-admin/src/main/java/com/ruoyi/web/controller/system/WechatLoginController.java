package com.ruoyi.web.controller.system;

import java.io.IOException;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.web.service.IWechatLoginService;

/**
 * 微信开放平台登录控制器
 */
@RestController
@RequestMapping("/wechat")
public class WechatLoginController
{
    @Autowired
    private IWechatLoginService wechatLoginService;

    @Anonymous
    @GetMapping("/config")
    public AjaxResult getConfig()
    {
        return AjaxResult.success(wechatLoginService.getWechatConfig());
    }

    @Anonymous
    @GetMapping("/web/login-url")
    public AjaxResult webLoginUrl(@RequestParam(value = "mode", required = false) String mode,
                                  @RequestParam(value = "redirect", required = false) String redirect)
    {
        return AjaxResult.success("success", wechatLoginService.buildWebLoginUrl(mode, redirect));
    }

    @Anonymous
    @GetMapping("/web/callback")
    public void webCallback(@RequestParam(value = "code", required = false) String code,
                            @RequestParam(value = "state", required = false) String state,
                            HttpServletResponse response) throws IOException
    {
        response.sendRedirect(wechatLoginService.handleWebCallback(code, state));
    }

    @Anonymous
    @PostMapping("/login/consume")
    @RateLimiter(key = "wechatConsume", time = 60, count = 20, limitType = LimitType.IP)
    public AjaxResult consumeLoginTicket(@RequestBody WechatTicketBody body)
    {
        AjaxResult ajax = AjaxResult.success();
        ajax.putAll(wechatLoginService.consumeLoginTicket(body.getTicket(), body.getRememberMe()));
        return ajax;
    }

    @Anonymous
    @PostMapping("/app/login")
    @RateLimiter(key = "wechatAppLogin", time = 60, count = 20, limitType = LimitType.IP)
    public AjaxResult appLogin(@RequestBody WechatAppLoginBody body)
    {
        AjaxResult ajax = AjaxResult.success();
        ajax.putAll(wechatLoginService.appLogin(body.getCode(), body.getRememberMe(),
                body.getAppClient(), body.getTrustedDeviceId(), body.getTrustedDeviceCandidate()));
        return ajax;
    }

    @Anonymous
    @PostMapping("/bind-by-ticket")
    @RateLimiter(key = "wechatBind", time = 60, count = 10, limitType = LimitType.IP)
    public AjaxResult bindByTicket(@RequestBody WechatBindBody body)
    {
        AjaxResult ajax = AjaxResult.success("绑定成功");
        ajax.putAll(wechatLoginService.bindByTicket(body.getTicket(), body.getUsername(),
                body.getPassword(), body.getRememberMe(), body.getAppClient(), body.getTrustedDeviceId(),
                body.getTrustedDeviceCandidate()));
        return ajax;
    }

    @Anonymous
    @PostMapping("/bind-by-sms-ticket")
    @RateLimiter(key = "wechatSmsBind", time = 60, count = 10, limitType = LimitType.IP)
    public AjaxResult bindBySmsTicket(@RequestBody WechatSmsBindBody body)
    {
        AjaxResult ajax = AjaxResult.success("绑定成功");
        ajax.putAll(wechatLoginService.bindBySmsTicket(body.getTicket(), body.getPhonenumber(),
                body.getSmsCode(), body.getRememberMe(), body.getAppClient(), body.getTrustedDeviceId(),
                body.getTrustedDeviceCandidate()));
        return ajax;
    }

    @PostMapping("/bind/current")
    public AjaxResult bindCurrent(@RequestBody WechatTicketBody body)
    {
        wechatLoginService.bindCurrentUser(body.getTicket(), SecurityUtils.getUserId());
        return AjaxResult.success("绑定成功");
    }

    @PostMapping("/app/bind/current")
    public AjaxResult bindCurrentApp(@RequestBody WechatAppLoginBody body)
    {
        wechatLoginService.bindCurrentAppUser(body.getCode(), SecurityUtils.getUserId());
        return AjaxResult.success("绑定成功");
    }

    @GetMapping("/bind/status")
    public AjaxResult getBindStatus()
    {
        return AjaxResult.success(wechatLoginService.getBindStatus(SecurityUtils.getUserId()));
    }

    @PostMapping("/unbind")
    public AjaxResult unbindWechat(@RequestBody(required = false) Map<String, String> body)
    {
        String appType = body == null ? null : body.get("appType");
        boolean success = wechatLoginService.unbindWechat(SecurityUtils.getUserId(), appType);
        return success ? AjaxResult.success("解绑成功") : AjaxResult.error("当前账号未绑定微信");
    }

    public static class WechatTicketBody
    {
        private String ticket;

        private Boolean rememberMe;

        private Boolean appClient;

        private String trustedDeviceId;

        private TrustedDeviceCandidateBody trustedDeviceCandidate;

        public String getTicket()
        {
            return ticket;
        }

        public void setTicket(String ticket)
        {
            this.ticket = ticket;
        }

        public Boolean getRememberMe()
        {
            return rememberMe;
        }

        public void setRememberMe(Boolean rememberMe)
        {
            this.rememberMe = rememberMe;
        }

        public Boolean getAppClient()
        {
            return appClient;
        }

        public void setAppClient(Boolean appClient)
        {
            this.appClient = appClient;
        }

        public String getTrustedDeviceId()
        {
            return trustedDeviceId;
        }

        public void setTrustedDeviceId(String trustedDeviceId)
        {
            this.trustedDeviceId = trustedDeviceId;
        }

        public TrustedDeviceCandidateBody getTrustedDeviceCandidate()
        {
            return trustedDeviceCandidate;
        }

        public void setTrustedDeviceCandidate(TrustedDeviceCandidateBody trustedDeviceCandidate)
        {
            this.trustedDeviceCandidate = trustedDeviceCandidate;
        }
    }

    public static class WechatAppLoginBody extends WechatTicketBody
    {
        private String code;

        public String getCode()
        {
            return code;
        }

        public void setCode(String code)
        {
            this.code = code;
        }
    }

    public static class WechatSmsBindBody extends WechatTicketBody
    {
        private String phonenumber;

        private String smsCode;

        public String getPhonenumber()
        {
            return phonenumber;
        }

        public void setPhonenumber(String phonenumber)
        {
            this.phonenumber = phonenumber;
        }

        public String getSmsCode()
        {
            return smsCode;
        }

        public void setSmsCode(String smsCode)
        {
            this.smsCode = smsCode;
        }
    }

    public static class WechatBindBody extends WechatTicketBody
    {
        private String username;

        private String password;

        public String getUsername()
        {
            return username;
        }

        public void setUsername(String username)
        {
            this.username = username;
        }

        public String getPassword()
        {
            return password;
        }

        public void setPassword(String password)
        {
            this.password = password;
        }
    }
}
