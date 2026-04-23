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
     * 查询客户统计数据（params 中含数据范围条件）
     */
    public Map<String, Object> selectCustomerStatistics(CustomerInfo customerInfo);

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
     */
    public List<Map<String, Object>> selectRegionDistribution(CustomerInfo customerInfo);

    /**
     * 查询客户面积分布统计
     */
    public List<Map<String, Object>> selectAreaDistribution(CustomerInfo customerInfo);

    /**
     * 查询每日新增客户数量（params.days 为天数）
     */
    public List<Map<String, Object>> selectDailyNewCustomerCount(CustomerInfo customerInfo);

    /**
     * 查询客户意向分布
     */
    public List<Map<String, Object>> selectIntentionDistribution(CustomerInfo customerInfo);

    /**
     * 查询月度转化率趋势（params.months 为月数）
     */
    public List<Map<String, Object>> selectMonthlyConversionRate(CustomerInfo customerInfo);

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
     * 统计负责人季度成交面积（成交客户、按成交日期所在年季）
     */
    public BigDecimal sumQuarterlyDealArea(Long userId, Integer year, Integer quarter);

    /**
     * 统计负责人年度成交面积（成交客户、按成交日期所在年）
     */
    public BigDecimal sumAnnualDealArea(Long userId, Integer year);

    /**
     * 销售业绩用：按负责人、年、季度汇总成交客户；metric 为 area 或 amount（金额取产值/万 output_value）
     */
    public BigDecimal sumClosedCustomerMetricByOwnerYearQuarter(Long ownerId, Integer year, Integer quarter, String metric);

    /**
     * 统计用户当前负责的客户总数
     */
    public int countOwnedCustomers(Long userId);
}
