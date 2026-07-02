package com.ruoyi.system.service.impl;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AgentConfig;
import com.ruoyi.system.mapper.AgentConfigMapper;
import com.ruoyi.system.service.IAgentConfigService;

/**
 * Agent配置Service实现
 */
@Service
public class AgentConfigServiceImpl implements IAgentConfigService
{
    private static final Logger log = LoggerFactory.getLogger(AgentConfigServiceImpl.class);

    private static final String SALES_FOLLOW_ENABLED = "agent.sales_follow.enabled";
    private static final String TODAY_PRIORITY_ENABLED = "agent.sales_follow.today_priority.enabled";
    private static final String SALES_FOLLOW_GRAY_USER_IDS = "agent.sales_follow.gray_user_ids";
    private static final String SALES_FOLLOW_GRAY_ROLE_KEYS = "agent.sales_follow.gray_role_keys";

    @Autowired
    private AgentConfigMapper agentConfigMapper;

    @Override
    public String getConfigValue(String configKey)
    {
        try
        {
            AgentConfig config = agentConfigMapper.selectAgentConfigByKey(configKey);
            if (config == null || config.getEnabled() == null || config.getEnabled() != 1)
            {
                return null;
            }
            return config.getConfigValue();
        }
        catch (Exception e)
        {
            log.warn("读取Agent配置失败: configKey={}", configKey, e);
            return null;
        }
    }

    @Override
    public boolean isSalesFollowAgentEnabled()
    {
        return "1".equals(getConfigValue(SALES_FOLLOW_ENABLED));
    }

    @Override
    public boolean isTodayPriorityEnabled()
    {
        return isSalesFollowAgentEnabled() && "1".equals(getConfigValue(TODAY_PRIORITY_ENABLED));
    }

    @Override
    public boolean isSalesFollowAgentAvailableForCurrentUser()
    {
        if (!isSalesFollowAgentEnabled())
        {
            return false;
        }
        return isCurrentUserInGrayScope();
    }

    @Override
    public boolean isTodayPriorityAvailableForCurrentUser()
    {
        return isTodayPriorityEnabled() && isCurrentUserInGrayScope();
    }

    @Override
    public Map<String, Object> getSalesFollowStatus()
    {
        Map<String, Object> status = new HashMap<>();
        boolean enabled = isSalesFollowAgentEnabled();
        boolean accessAllowed = enabled && isCurrentUserInGrayScope();
        boolean todayPriorityEnabled = isTodayPriorityEnabled();
        status.put("enabled", accessAllowed);
        status.put("configEnabled", enabled);
        status.put("accessAllowed", accessAllowed);
        status.put("todayPriorityEnabled", todayPriorityEnabled && accessAllowed);
        status.put("todayPriorityConfigEnabled", todayPriorityEnabled);
        status.put("grayUserIdsConfigured", !parseCsv(getConfigValue(SALES_FOLLOW_GRAY_USER_IDS)).isEmpty());
        status.put("grayRoleKeysConfigured", !parseCsv(getConfigValue(SALES_FOLLOW_GRAY_ROLE_KEYS)).isEmpty());
        status.put("agentType", "sales_follow");
        status.put("message", buildStatusMessage(enabled, accessAllowed));
        return status;
    }

    private boolean isCurrentUserInGrayScope()
    {
        Set<String> grayUserIds = parseCsv(getConfigValue(SALES_FOLLOW_GRAY_USER_IDS));
        Set<String> grayRoleKeys = parseCsv(getConfigValue(SALES_FOLLOW_GRAY_ROLE_KEYS));
        if (grayUserIds.isEmpty() && grayRoleKeys.isEmpty())
        {
            return true;
        }
        Long userId = getCurrentUserId();
        if (SecurityUtils.isAdmin(userId))
        {
            return true;
        }
        if (userId != null && grayUserIds.contains(String.valueOf(userId)))
        {
            return true;
        }
        for (String roleKey : getCurrentRoleKeys())
        {
            if (grayRoleKeys.contains(roleKey))
            {
                return true;
            }
        }
        return false;
    }

    private Set<String> parseCsv(String value)
    {
        if (value == null || value.trim().isEmpty())
        {
            return Collections.emptySet();
        }
        Set<String> result = new HashSet<>();
        Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .forEach(result::add);
        return result;
    }

    private Long getCurrentUserId()
    {
        try
        {
            return SecurityUtils.getUserId();
        }
        catch (Exception e)
        {
            return 0L;
        }
    }

    private Set<String> getCurrentRoleKeys()
    {
        try
        {
            List<SysRole> roles = SecurityUtils.getLoginUser().getUser().getRoles();
            if (roles == null || roles.isEmpty())
            {
                return Collections.emptySet();
            }
            Set<String> roleKeys = new HashSet<>();
            for (SysRole role : roles)
            {
                if (role != null && role.getRoleKey() != null)
                {
                    roleKeys.add(role.getRoleKey());
                }
            }
            return roleKeys;
        }
        catch (Exception e)
        {
            return Collections.emptySet();
        }
    }

    private String buildStatusMessage(boolean enabled, boolean accessAllowed)
    {
        if (!enabled)
        {
            return "销售跟进Agent暂未启用";
        }
        if (!accessAllowed)
        {
            return "销售跟进Agent当前仅对灰度用户开放";
        }
        return "销售跟进Agent已启用";
    }
}
