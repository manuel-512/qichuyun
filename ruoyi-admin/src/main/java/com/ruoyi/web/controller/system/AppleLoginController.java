package com.ruoyi.web.controller.system;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.web.service.IAppleLoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sign in with Apple login controller.
 */
@RestController
@RequestMapping("/apple")
public class AppleLoginController
{
    @Autowired
    private IAppleLoginService appleLoginService;

    @Anonymous
    @PostMapping("/app/login")
    @RateLimiter(key = "appleAppLogin", time = 60, count = 20, limitType = LimitType.IP)
    public AjaxResult appLogin(@RequestBody AppleAppLoginBody body)
    {
        AjaxResult ajax = AjaxResult.success();
        ajax.putAll(appleLoginService.appLogin(body.getIdentityToken(), body.getUser(),
                body.getEmail(), body.getFullName(), body.getRememberMe(),
                body.getAppClient(), body.getTrustedDeviceId(), body.getTrustedDeviceCandidate()));
        return ajax;
    }

    @Anonymous
    @PostMapping("/bind-by-ticket")
    @RateLimiter(key = "appleBind", time = 60, count = 10, limitType = LimitType.IP)
    public AjaxResult bindByTicket(@RequestBody AppleBindBody body)
    {
        AjaxResult ajax = AjaxResult.success("Bind success");
        ajax.putAll(appleLoginService.bindByTicket(body.getTicket(), body.getUsername(),
                body.getPassword(), body.getRememberMe(), body.getAppClient(), body.getTrustedDeviceId(),
                body.getTrustedDeviceCandidate()));
        return ajax;
    }

    @Anonymous
    @PostMapping("/bind-by-sms-ticket")
    @RateLimiter(key = "appleSmsBind", time = 60, count = 10, limitType = LimitType.IP)
    public AjaxResult bindBySmsTicket(@RequestBody AppleSmsBindBody body)
    {
        AjaxResult ajax = AjaxResult.success("Bind success");
        ajax.putAll(appleLoginService.bindBySmsTicket(body.getTicket(), body.getPhonenumber(),
                body.getSmsCode(), body.getRememberMe(), body.getAppClient(), body.getTrustedDeviceId(),
                body.getTrustedDeviceCandidate()));
        return ajax;
    }

    public static class AppleAppLoginBody
    {
        private String identityToken;

        private String user;

        private String email;

        private String fullName;

        private Boolean rememberMe;

        private Boolean appClient;

        private String trustedDeviceId;

        private TrustedDeviceCandidateBody trustedDeviceCandidate;

        public String getIdentityToken()
        {
            return identityToken;
        }

        public void setIdentityToken(String identityToken)
        {
            this.identityToken = identityToken;
        }

        public String getUser()
        {
            return user;
        }

        public void setUser(String user)
        {
            this.user = user;
        }

        public String getEmail()
        {
            return email;
        }

        public void setEmail(String email)
        {
            this.email = email;
        }

        public String getFullName()
        {
            return fullName;
        }

        public void setFullName(String fullName)
        {
            this.fullName = fullName;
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

    public static class AppleTicketBody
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

    public static class AppleSmsBindBody extends AppleTicketBody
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

    public static class AppleBindBody extends AppleTicketBody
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
