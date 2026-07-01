package com.ruoyi.system.service.agent;

import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import com.ruoyi.system.domain.agent.SalesAgentClosureMetricsResponse;
import com.ruoyi.system.domain.agent.SalesAgentFollowPrefillResponse;
import com.ruoyi.system.domain.agent.AgentActionLog;
import java.util.List;

/**
 * Sales Agent adoption service.
 */
public interface ISalesAgentAdoptionService
{
    public SalesAgentAdoptResponse adopt(SalesAgentAdoptRequest request);

    public SalesAgentAdoptResponse recordFeedback(SalesAgentAdoptRequest request);

    public SalesAgentAdoptResponse restoreFeedback(SalesAgentAdoptRequest request);

    public List<AgentActionLog> listRecentIgnoredFeedback(Integer limit);

    public SalesAgentFollowPrefillResponse getFollowPrefill(Long customerId, Long todoId);

    public SalesAgentClosureMetricsResponse getClosureMetrics(Integer days);
}
