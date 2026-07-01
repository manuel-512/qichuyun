package com.ruoyi.system.service.agent;

import java.util.List;
import com.ruoyi.system.domain.agent.SalesPriorityRecommendation;

/**
 * Sales follow Agent recommendation service.
 */
public interface ISalesAgentRecommendationService
{
    public List<SalesPriorityRecommendation> recommendTodayPriority(int limit);

    public List<SalesPriorityRecommendation> recommendTodayPriority(int limit, boolean refresh);
}
