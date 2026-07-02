package com.ruoyi.web.controller.system;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.SmsLoginBody;
import com.ruoyi.common.core.domain.model.SmsSendBody;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.web.service.SmsCodeService;
import com.ruoyi.framework.web.service.SmsLoginService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 短信验证码与短信登录
 */
@RestController
public class SmsLoginController
{
    @Autowired
    private SmsLoginService smsLoginService;

    @Autowired
    private SmsCodeService smsCodeService;

    @Autowired
    private ISysUserService userService;

    @PostMapping("/sms/code/login")
    @RateLimiter(key = "smsLoginCode", time = 60, count = 5, limitType = LimitType.IP)
    public AjaxResult sendLoginCode(@RequestBody SmsSendBody smsSendBody)
    {
        smsLoginService.sendLoginCode(smsSendBody.getPhonenumber());
        return AjaxResult.success("短信验证码已发送");
    }

    @PostMapping("/sms/code/register")
    @RateLimiter(key = "smsRegisterCode", time = 60, count = 5, limitType = LimitType.IP)
    public AjaxResult sendRegisterCode(@RequestBody SmsSendBody smsSendBody)
    {
        String phonenumber = smsCodeService.normalizePhone(smsSendBody.getPhonenumber());
        smsCodeService.assertPhone(phonenumber);

        SysUser user = new SysUser();
        user.setPhonenumber(phonenumber);
        if (!userService.checkPhoneUnique(user))
        {
            throw new ServiceException("该手机号已注册，请直接登录");
        }
        smsCodeService.sendRegisterCode(phonenumber);
        return AjaxResult.success("短信验证码已发送");
    }

    @PostMapping("/sms/login")
    @RateLimiter(key = "smsLogin", time = 60, count = 10, limitType = LimitType.IP)
    public AjaxResult login(@RequestBody SmsLoginBody smsLoginBody)
    {
        AjaxResult ajax = AjaxResult.success();
        Map<String, Object> tokenResult = smsLoginService.login(smsLoginBody.getPhonenumber(),
                smsLoginBody.getSmsCode(), smsLoginBody.getRememberMe(),
                smsLoginBody.getAppClient(), smsLoginBody.getTrustedDeviceId(),
                smsLoginBody.getTrustedDeviceCandidate());
        ajax.putAll(tokenResult);
        return ajax;
    }

    @PostMapping("/sms/bind-first")
    @RateLimiter(key = "smsFirstBind", time = 60, count = 10, limitType = LimitType.IP)
    public AjaxResult bindFirst(@RequestBody SmsFirstBindBody body)
    {
        AjaxResult ajax = AjaxResult.success("绑定成功");
        ajax.putAll(smsLoginService.bindFirstLogin(body.getTicket(), body.getUsername(),
                body.getPassword(), body.getRememberMe(), body.getAppClient(),
                body.getTrustedDeviceId(), body.getTrustedDeviceCandidate()));
        return ajax;
    }

    public static class SmsFirstBindBody
    {
        private String ticket;

        private String username;

        private String password;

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
}
