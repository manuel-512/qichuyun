package com.ruoyi.system.service;

import com.ruoyi.system.domain.CustomerIndustryChain;

/**
 * Customer industry chain service.
 */
public interface ICustomerIndustryChainService
{
    CustomerIndustryChain selectByCustomerId(Long customerId);

    int saveOrUpdate(CustomerIndustryChain chain);
}
