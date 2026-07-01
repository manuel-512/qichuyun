package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.CustomerAiAnalysis;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * 客户AI分析Mapper接口
 *
 * @author 伊甸
 * @date 2026-03-05
 */
public interface CustomerAiAnalysisMapper
{
    /**
     * 根据客户ID查询分析结果
     */
    public CustomerAiAnalysis selectByCustomerId(Long customerId);

    /**
     * 新增分析结果
     */
    public int insertAnalysis(CustomerAiAnalysis analysis);

    /**
     * 根据客户ID更新分析结果
     */
    public int updateByCustomerId(CustomerAiAnalysis analysis);

    /**
     * 根据客户ID删除分析结果
     */
    public int deleteByCustomerId(Long customerId);

    /**
     * 查询所有有分析记录的客户ID
     */
    public List<Long> selectAllCustomerIds();

    /**
     * Select customer ids that are worth refreshing in the scheduled AI level job.
     */
    public List<Long> selectScheduledRefreshCustomerIds(@Param("limit") int limit,
                                                        @Param("highPriorityDays") int highPriorityDays,
                                                        @Param("activeDays") int activeDays,
                                                        @Param("normalDays") int normalDays,
                                                        @Param("silentDays") int silentDays);
}
