package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.CustomerAiLevelHistory;

/**
 * 客户AI等级变化历史Mapper接口
 *
 * @author 伊甸
 * @date 2026-03-05
 */
public interface CustomerAiLevelHistoryMapper
{
    /**
     * 查询客户的等级变化历史（按分析时间正序）
     */
    public List<CustomerAiLevelHistory> selectByCustomerId(Long customerId);

    /**
     * 查询客户最近一条历史记录
     */
    public CustomerAiLevelHistory selectLatestByCustomerId(Long customerId);

    /**
     * 查询客户今天的历史记录
     */
    public CustomerAiLevelHistory selectTodayByCustomerId(Long customerId);

    /**
     * 插入一条等级历史记录
     */
    public int insertHistory(CustomerAiLevelHistory history);

    /**
     * 更新历史记录
     */
    public int updateHistory(CustomerAiLevelHistory history);
}
