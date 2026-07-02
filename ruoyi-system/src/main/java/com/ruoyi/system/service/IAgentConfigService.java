package com.ruoyi.system.service;

import java.util.Map;

/**
 * Agent配置Service接口
 */
public interface IAgentConfigService
{
    public String getConfigValue(String configKey);

    public boolean isSalesFollowAgentEnabled();

    public boolean isTodayPriorityEnabled();

    public boolean isSalesFollowAgentAvailableForCurrentUser();

    public boolean isTodayPriorityAvailableForCurrentUser();

    public Map<String, Object> getSalesFollowStatus();
}
