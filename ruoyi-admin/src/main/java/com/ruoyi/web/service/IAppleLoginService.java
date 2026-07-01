package com.ruoyi.web.service;

import java.util.Map;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;

public interface IAppleLoginService
{
    Map<String, Object> appLogin(String identityToken, String user, String email, String fullName, Boolean rememberMe,
                                 Boolean appClient, String trustedDeviceId, TrustedDeviceCandidateBody candidate);

    Map<String, Object> bindByTicket(String ticket, String username, String password, Boolean rememberMe,
                                     Boolean appClient, String trustedDeviceId, TrustedDeviceCandidateBody candidate);

    Map<String, Object> bindBySmsTicket(String ticket, String phonenumber, String smsCode, Boolean rememberMe,
                                        Boolean appClient, String trustedDeviceId, TrustedDeviceCandidateBody candidate);
}
