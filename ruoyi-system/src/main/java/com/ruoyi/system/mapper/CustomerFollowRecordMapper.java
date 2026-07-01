package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.dto.FollowRecordListDTO;

/**
 * 客户跟进记录Mapper接口
 *
 * @author 伊甸
 * @date 2026-02-20
 */
public interface CustomerFollowRecordMapper
{
    /**
     * 查询客户跟进记录
     *
     * @param id 客户跟进记录主键
     * @return 客户跟进记录
     */
    public CustomerFollowRecord selectCustomerFollowRecordById(Long id);

    /**
     * 查询客户跟进记录列表
     *
     * @param customerFollowRecord 客户跟进记录
     * @return 客户跟进记录集合
     */
    public List<CustomerFollowRecord> selectCustomerFollowRecordList(CustomerFollowRecord customerFollowRecord);

    /**
     * 新增客户跟进记录
     *
     * @param customerFollowRecord 客户跟进记录
     * @return 结果
     */
    public int insertCustomerFollowRecord(CustomerFollowRecord customerFollowRecord);

    /**
     * 修改客户跟进记录
     *
     * @param customerFollowRecord 客户跟进记录
     * @return 结果
     */
    public int updateCustomerFollowRecord(CustomerFollowRecord customerFollowRecord);

    /**
     * 删除客户跟进记录
     *
     * @param id 客户跟进记录主键
     * @return 结果
     */
    public int deleteCustomerFollowRecordById(Long id);

    /**
     * 批量删除客户跟进记录
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteCustomerFollowRecordByIds(Long[] ids);

    /**
     * 查询最新跟进记录列表（每个客户的最新一条记录）
     *
     * @param customerFollowRecord 客户跟进记录
     * @return 跟进记录列表DTO集合
     */
    public List<FollowRecordListDTO> selectLatestFollowRecordList(CustomerFollowRecord customerFollowRecord);

    /**
     * 根据客户ID查询所有跟进记录
     *
     * @param customerId 客户ID
     * @return 跟进记录列表DTO集合
     */
    public List<FollowRecordListDTO> selectFollowRecordListByCustomerId(CustomerFollowRecord query);

    /**
     * 统计跟进记录总数
     */
    public int selectFollowRecordCount(CustomerFollowRecord scope);

    /**
     * 按跟进方式统计数量
     */
    public List<Map<String, Object>> selectFollowCountByType(CustomerFollowRecord scope);

    /**
     * 统计今日跟进数量
     */
    public int selectTodayFollowCount(CustomerFollowRecord scope);

    /**
     * 查询每日客户维护更新率（params.days 为天数）
     */
    public List<Map<String, Object>> selectDailyMaintenanceRate(CustomerFollowRecord scope);

    /**
     * 统计用户当年有电话沟通的客户数
     */
    public int countPhoneFollowedCustomers(Long userId, Integer year);

    /**
     * 统计用户当年有上门拜访的客户数
     */
    public int countVisitFollowedCustomers(Long userId, Integer year);
}
