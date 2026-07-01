package com.ruoyi.system.service.agent;

import java.util.List;
import com.ruoyi.system.domain.agent.AgentRun;
import com.ruoyi.system.domain.agent.AgentRunStep;

/**
 * Agent run step audit service.
 */
public interface IAgentRunStepService
{
    public void recordStep(AgentRun run, Integer stepNo, String eventName, Object payload);

    public List<AgentRunStep> listByRunId(Long runId, Integer limit);
}
