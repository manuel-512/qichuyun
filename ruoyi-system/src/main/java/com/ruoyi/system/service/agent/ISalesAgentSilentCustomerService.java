package com.ruoyi.system.service.agent;

import java.util.List;
import com.ruoyi.system.domain.agent.SalesSilentCustomerRecommendation;

/**
 * 沉默客户唤醒服务。
 */
public interface ISalesAgentSilentCustomerService
{
    public List<SalesSilentCustomerRecommendation> recommendSilentCustomers(Integer days, Integer limit, Boolean refresh);
}
