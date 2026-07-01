package com.ruoyi.system.service.agent;

import java.util.List;
import java.util.Map;

/**
 * Read-only tool layer for sales follow Agent.
 */
public interface ISalesAgentToolService
{
    public Map<String, Object> queryCustomer(Long customerId);

    public List<Map<String, Object>> searchCustomers(String keyword, int limit);

    public List<Map<String, Object>> queryRecentFollows(Long customerId, int limit);

    public Map<String, Object> queryCustomerAi(Long customerId);

    public List<Map<String, Object>> queryRecentAudioSummaries(Long customerId, int limit);

    public Map<String, Object> queryExistingTodo(Long userId, String businessType, Long businessId);
}
