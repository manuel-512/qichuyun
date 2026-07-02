package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AgentConfig;

/**
 * Agent配置Mapper接口
 */
public interface AgentConfigMapper
{
    public AgentConfig selectAgentConfigByKey(String configKey);

    public List<AgentConfig> selectAgentConfigList(AgentConfig agentConfig);
}
