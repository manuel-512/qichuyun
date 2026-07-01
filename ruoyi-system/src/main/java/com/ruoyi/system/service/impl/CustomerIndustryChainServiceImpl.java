package com.ruoyi.system.service.impl;

import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.CustomerIndustryChain;
import com.ruoyi.system.mapper.CustomerIndustryChainMapper;
import com.ruoyi.system.service.ICustomerIndustryChainService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * Customer industry chain service implementation.
 */
@Service
public class CustomerIndustryChainServiceImpl implements ICustomerIndustryChainService
{
    @Autowired
    private CustomerIndustryChainMapper customerIndustryChainMapper;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Override
    public CustomerIndustryChain selectByCustomerId(Long customerId)
    {
        if (customerId == null) {
            return null;
        }
        if (!customerVisibilityHelper.canAccessCustomerId(customerId)) {
            return null;
        }
        return customerIndustryChainMapper.selectByCustomerId(customerId);
    }

    @Override
    @Transactional
    public int saveOrUpdate(CustomerIndustryChain chain)
    {
        if (chain == null || chain.getCustomerId() == null) {
            return 0;
        }
        if (!customerVisibilityHelper.canAccessCustomerId(chain.getCustomerId())) {
            throw new ServiceException("无权限操作该客户产业链信息");
        }

        boolean allEmpty = StringUtils.isBlank(chain.getChainText())
            && StringUtils.isBlank(chain.getUpstreamNode())
            && StringUtils.isBlank(chain.getDownstreamNode());

        CustomerIndustryChain existing = customerIndustryChainMapper.selectByCustomerId(chain.getCustomerId());
        if (allEmpty) {
            if (existing != null) {
                return customerIndustryChainMapper.deleteByCustomerId(chain.getCustomerId());
            }
            return 0;
        }

        Date now = new Date();
        String username = SecurityUtils.getUsername();
        chain.setUpdateBy(username);
        chain.setUpdateTime(now);

        if (existing == null) {
            chain.setCreateBy(username);
            chain.setCreateTime(now);
            return customerIndustryChainMapper.insert(chain);
        }
        return customerIndustryChainMapper.updateByCustomerId(chain);
    }
}
