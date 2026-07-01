package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.agent.AgentRun;
import java.util.Date;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * Agent run mapper.
 */
public interface AgentRunMapper
{
    public int insertAgentRun(AgentRun agentRun);

    public int updateAgentRun(AgentRun agentRun);

    public AgentRun selectById(Long id);

    public Map<String, Object> selectClosureMetricsByUser(@Param("userId") Long userId, @Param("beginTime") Date beginTime);
}
