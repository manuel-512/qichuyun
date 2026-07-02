package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.agent.AgentRunStep;

/**
 * Agent run step mapper.
 */
public interface AgentRunStepMapper
{
    public int insertAgentRunStep(AgentRunStep step);

    public List<AgentRunStep> selectByRunId(@Param("runId") Long runId, @Param("limit") Integer limit);
}
