package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.dto.CustomerExportDTO;

/**
 * 客户信息Service接口
 * @author 阿然
 */
public interface ICustomerInfoService {
    public CustomerInfo selectCustomerInfoById(Long id);
    public List<CustomerInfo> selectCustomerInfoList(CustomerInfo customerInfo);
    public List<CustomerExportDTO> selectCustomerExportList(CustomerInfo customerInfo);
    public int insertCustomerInfo(CustomerInfo customerInfo);
    public int updateCustomerInfo(CustomerInfo customerInfo);
    public int deleteCustomerInfoByIds(Long[] ids);
    public int clearAllCustomersForTest();
    public String importCustomerData(List<CustomerExportDTO> customerList);
    public Map<String, Object> getCustomerStatistics(CustomerInfo customerInfo);
    public Map<String, Object> getCustomerPortraitStatistics(CustomerInfo customerInfo);
    public int claimCustomer(Long customerId, Long userId, String userName);
    public int releaseCustomerToPool(Long customerId);
    public int transferCustomer(Long customerId, Long targetUserId, String targetUserName);
    public int adminAssignCustomer(Long customerId, Long targetUserId, String targetUserName);

    /**
     * 查询每日新增客户数量
     */
    public List<Map<String, Object>> selectDailyNewCustomerCount(int days);

    /**
     * 查询客户意向分布
     */
    public List<Map<String, Object>> selectIntentionDistribution();

    /**
     * 查询月度转化率趋势
     */
    public List<Map<String, Object>> selectMonthlyConversionRate(int months);
}
