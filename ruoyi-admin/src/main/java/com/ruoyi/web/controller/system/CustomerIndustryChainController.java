package com.ruoyi.web.controller.system;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CustomerIndustryChain;
import com.ruoyi.system.service.ICustomerIndustryChainService;

/**
 * Customer industry chain controller.
 */
@RestController
@RequestMapping("/system/customer/industry-chain")
public class CustomerIndustryChainController extends BaseController
{
    @Autowired
    private ICustomerIndustryChainService customerIndustryChainService;

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/{customerId}")
    public AjaxResult getByCustomerId(@PathVariable Long customerId)
    {
        return success(customerIndustryChainService.selectByCustomerId(customerId));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "客户产业链位置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult save(@RequestBody CustomerIndustryChain chain)
    {
        customerIndustryChainService.saveOrUpdate(chain);
        return success();
    }
}
