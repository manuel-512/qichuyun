package com.ruoyi.system.mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.dto.CustomerExportDTO;

/**
 * 客户信息Mapper接口
 * @author 阿然
 */
public interface CustomerInfoMapper {
    /**
     * 查询客户信息
     */
    public CustomerInfo selectCustomerInfoById(Long id);

    /**
     * 查询客户信息列表
     */
    public List<CustomerInfo> selectCustomerInfoList(CustomerInfo customerInfo);

    /**
     * 新增客户信息
     */
    public int insertCustomerInfo(CustomerInfo customerInfo);

    /**
     * 修改客户信息
     */
    public int updateCustomerInfo(CustomerInfo customerInfo);

    /**
     * 删除客户信息
     */
    public int deleteCustomerInfoById(Long id);

    /**
     * 批量删除客户信息
     */
    public int deleteCustomerInfoByIds(Long[] ids);

    /**
     * 查询客户导出数据列表（包含最新跟进记录）
     */
    public List<CustomerExportDTO> selectCustomerExportList(CustomerInfo customerInfo);

    /**
     * 查询客户统计数据
     * @param createBy 创建人（为null时查询所有客户）
     */
    public Map<String, Object> selectCustomerStatistics(String createBy);

    /**
     * 认领客户
     */
    public int claimCustomer(Long customerId, Long userId, String userName);

    /**
     * 释放客户到公海池
     */
    public int releaseCustomerToPool(Long customerId);

    /**
     * 统计用户本月已领取的客户数量
     */
    public int countMonthlyClaimedCustomers(Long userId);

    /**
     * 转移客户给其他用户
     */
    public int transferCustomer(Long customerId, Long targetUserId, String targetUserName);

    /**
     * 管理员强制分配客户（不受月度领取限制）
     */
    public int adminAssignCustomer(Long customerId, Long targetUserId, String targetUserName);

    /**
     * 查询超过指定天数未跟进的客户列表（不含公海池客户）
     * @param days 超期天数
     */
    public List<CustomerInfo> selectOverdueCustomers(int days);

    /**
     * 查询客户区域分布统计
     * @param createBy 创建人（为null时查询所有客户）
     */
    public List<Map<String, Object>> selectRegionDistribution(String createBy);

    /**
     * 查询客户面积分布统计
     * @param createBy 创建人（为null时查询所有客户）
     */
    public List<Map<String, Object>> selectAreaDistribution(String createBy);
    /**
     * 查询每日新增客户数量
     * @param days 最近天数
     */
    public List<Map<String, Object>> selectDailyNewCustomerCount(int days);

    /**
     * 查询客户意向分布
     */
    public List<Map<String, Object>> selectIntentionDistribution();

    /**
     * 查询月度转化率趋势
     * @param months 最近月数
     */
    public List<Map<String, Object>> selectMonthlyConversionRate(int months);

    /**
     * 查询同区域历史负责人（命中最多）
     */
    public Long selectTopOwnerIdByRegion(String region);

    /**
     * 查询同行业历史负责人（命中最多）
     */
    public Long selectTopOwnerIdByIndustry(String industryType);

    /**
     * 查询当前负载最低负责人
     */
    public Long selectLeastLoadedOwnerId();

    /**
     * 按负责人ID查询负责人名称
     */
    public String selectOwnerNameByOwnerId(Long ownerId);

    /**
     * 统计用户季度成交面积
     */
    public BigDecimal sumQuarterlyDealArea(String userName, Integer year, Integer quarter);

    /**
     * 统计用户年度成交面积
     */
    public BigDecimal sumAnnualDealArea(String userName, Integer year);

    /**
     * 统计用户当前负责的客户总数
     */
    public int countOwnedCustomers(Long userId);
}
