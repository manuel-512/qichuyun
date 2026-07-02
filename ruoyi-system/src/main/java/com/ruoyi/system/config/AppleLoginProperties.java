package com.ruoyi.system.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Sign in with Apple config.
 */
@Component
public class AppleLoginProperties
{
    @Value("${apple.login.enabled:true}")
    private Boolean loginEnabled;

    @Value("${apple.bundle-id:}")
    private String bundleId;

    public Boolean getLoginEnabled()
    {
        return loginEnabled;
    }

    public String getBundleId()
    {
        return bundleId;
    }
}
