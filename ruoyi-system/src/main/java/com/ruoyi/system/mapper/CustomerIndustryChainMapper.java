package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.CustomerIndustryChain;

/**
 * Customer industry chain mapper.
 */
public interface CustomerIndustryChainMapper
{
    CustomerIndustryChain selectByCustomerId(Long customerId);

    int insert(CustomerIndustryChain chain);

    int updateByCustomerId(CustomerIndustryChain chain);

    int deleteByCustomerId(Long customerId);
}
