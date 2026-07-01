package com.ruoyi.system.mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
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
     * 客情台账导入时的保守候选匹配：按标准化企业名或任一标准化电话召回候选，最终唯一性在服务层判定。
     */
    public List<CustomerInfo> selectLedgerImportCandidates(@Param("customerNameKey") String customerNameKey,
                                                           @Param("phones") List<String> phones);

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

    public List<Long> selectAllCustomerIds();

    public List<String> selectCustomerNamesByIds(Long[] ids);

    public int deleteCustomerFollowAiAnalysisByCustomerIds(Long[] ids);

    public int deleteAudioAnalysisByCustomerIds(Long[] ids);

    public int deleteCustomerCallRecordsByCustomerIds(Long[] ids);

    public int deleteCallRecordsByCustomerIds(Long[] ids);

    public int deleteCustomerFollowRecordsByCustomerIds(Long[] ids);

    public int deleteCustomerAiLevelHistoryByCustomerIds(Long[] ids);

    public int deleteCustomerAiAnalysisByCustomerIds(Long[] ids);

    public int deleteCustomerArchivesByCustomerIds(Long[] ids);

    public int deleteCustomerIndustryChainsByCustomerIds(Long[] ids);

    public int deleteAgentMessagesByCustomerIds(Long[] ids);

    public int deleteAgentConversationsByCustomerIds(Long[] ids);

    public int deleteAgentActionLogsByCustomerIds(Long[] ids);

    public int deleteAgentApprovalsByCustomerIds(Long[] ids);

    public int deleteTodoTasksByCustomerIds(Long[] ids);

    public int deleteSysNoticesByCustomerIds(Long[] ids);

    public int deleteParkEntryRemindsByCustomerIds(Long[] ids);

    public int deleteParkEntryLogsByCustomerIds(Long[] ids);

    public int deleteParkEntryMaterialsByCustomerIds(Long[] ids);

    public int deleteParkEntryStepsByCustomerIds(Long[] ids);

    public int deleteParkEntryOrdersByCustomerIds(Long[] ids);

    public int deleteCustomerFilesByCustomerNames(@Param("customerNames") List<String> customerNames, @Param("ids") Long[] ids);

    public int deleteCustomerFoldersByCustomerNames(@Param("customerNames") List<String> customerNames, @Param("ids") Long[] ids);

    /**
     * 查询客户导出数据列表（包含最新跟进记录）
     */
    public List<CustomerExportDTO> selectCustomerExportList(CustomerInfo customerInfo);

    /**
     * 查询客户统计数据（params 中含数据范围条件）
     */
    public Map<String, Object> selectCustomerStatistics(CustomerInfo customerInfo);

    /**
     * 查询客户画像汇总指标
     */
    public Map<String, Object> selectCustomerPortraitSummary(CustomerInfo customerInfo);

    /**
     * 查询客户状态分布
     */
    public List<Map<String, Object>> selectCustomerStatusDistribution(CustomerInfo customerInfo);

    /**
     * 查询客户来源渠道分布
     */
    public List<Map<String, Object>> selectVisitChannelDistribution(CustomerInfo customerInfo);

    /**
     * 查询客户行业分布
     */
    public List<Map<String, Object>> selectIndustryDistribution(CustomerInfo customerInfo);

    /**
     * 查询客户主营产品分布
     */
    public List<Map<String, Object>> selectMainProductDistribution(CustomerInfo customerInfo);

    /**
     * 查询客户招商专员筛选项
     */
    public List<Map<String, Object>> selectSalesAgentOptions(CustomerInfo customerInfo);

    /**
     * 查询客户月度新增趋势
     */
    public List<Map<String, Object>> selectCustomerMonthlyTrend(CustomerInfo customerInfo);

    /**
     * 查询来源渠道月度增长趋势
     */
    public List<Map<String, Object>> selectVisitChannelMonthlyTrend(CustomerInfo customerInfo);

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

    public List<CustomerInfo> selectDueNextFollowCustomers();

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
     * 查询客户分类分布
     */
    public List<Map<String, Object>> selectCustomerCategoryDistribution(CustomerInfo customerInfo);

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
