package com.ruoyi.system.service.agent;

import com.ruoyi.system.domain.agent.AgentRun;

/**
 * Agent run audit service.
 */
public interface IAgentRunService
{
    public AgentRun startRun(String agentType, String scenario, Object inputSnapshot, String remark);

    public AgentRun disabledRun(String agentType, String scenario, Object inputSnapshot, String message);

    public void completeRun(AgentRun run, Object outputSnapshot, String modelName, Long latencyMs);

    public void failRun(AgentRun run, String errorCode, String errorMessage, Object outputSnapshot);
}
