package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.AgentConfig;
import com.ruoyi.system.mapper.AgentConfigMapper;

/**
 * Agent config service tests.
 */
public class AgentConfigServiceImplTest
{
    @InjectMocks
    private AgentConfigServiceImpl agentConfigService;

    @Mock
    private AgentConfigMapper agentConfigMapper;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void isSalesFollowAgentAvailableForCurrentUser_noGrayConfig_shouldAllowWhenEnabled()
    {
        mockConfig("agent.sales_follow.enabled", "1");
        mockConfig("agent.sales_follow.gray_user_ids", "");
        mockConfig("agent.sales_follow.gray_role_keys", "");

        assertTrue(agentConfigService.isSalesFollowAgentAvailableForCurrentUser());
    }

    @Test
    public void isSalesFollowAgentAvailableForCurrentUser_grayConfigured_shouldDenyWhenCurrentUserNotMatched()
    {
        mockConfig("agent.sales_follow.enabled", "1");
        mockConfig("agent.sales_follow.gray_user_ids", "99");
        mockConfig("agent.sales_follow.gray_role_keys", "sales_manager");

        assertFalse(agentConfigService.isSalesFollowAgentAvailableForCurrentUser());
    }

    @Test
    public void getSalesFollowStatus_grayDenied_shouldReturnDisabledMessageForCurrentUser()
    {
        mockConfig("agent.sales_follow.enabled", "1");
        mockConfig("agent.sales_follow.today_priority.enabled", "1");
        mockConfig("agent.sales_follow.gray_user_ids", "99");
        mockConfig("agent.sales_follow.gray_role_keys", "");

        Map<String, Object> status = agentConfigService.getSalesFollowStatus();

        assertEquals(false, status.get("enabled"));
        assertEquals(true, status.get("configEnabled"));
        assertEquals(false, status.get("accessAllowed"));
        assertEquals(false, status.get("todayPriorityEnabled"));
        assertEquals(true, status.get("todayPriorityConfigEnabled"));
        assertEquals("销售跟进Agent当前仅对灰度用户开放", status.get("message"));
    }

    private void mockConfig(String key, String value)
    {
        AgentConfig config = new AgentConfig();
        config.setConfigKey(key);
        config.setConfigValue(value);
        config.setEnabled(1);
        when(agentConfigMapper.selectAgentConfigByKey(key)).thenReturn(config);
    }
}
