package com.ruoyi.system.service;

import java.util.List;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerAiLevelHistory;
import com.ruoyi.system.domain.CustomerAiProgress;

/**
 * 客户AI智能分析Service接口
 *
 * @author 伊甸
 * @date 2026-03-05
 */
public interface ICustomerAiService
{
    /**
     * 获取客户AI分析结果（有缓存直接返回，无缓存触发分析）
     *
     * @param customerId 客户ID
     * @return 分析结果
     */
    public CustomerAiAnalysis getAnalysis(Long customerId);

    /**
     * 强制重新分析客户（忽略缓存）
     *
     * @param customerId 客户ID
     * @return 分析结果
     */
    public CustomerAiAnalysis reAnalyze(Long customerId);

    public CustomerAiProgress getAnalysisProgress(Long customerId);

    /**
     * 获取每条跟进记录的独立AI分析（不依赖客户级分析）
     *
     * @param customerId 客户ID
     * @return 按followId索引的分析列表
     */
    public List<JSONObject> analyzeFollowRecords(Long customerId);

    /**
     * 获取客户等级变化历史
     *
     * @param customerId 客户ID
     * @return 等级历史列表（按时间正序）
     */
    public List<CustomerAiLevelHistory> getLevelHistory(Long customerId);

    /**
     * 定时任务兼容入口：每周刷新客户AI等级分析
     */
    public void updateAllLevelDays();

    /**
     * 定时任务兼容入口：实际执行每周客户AI等级刷新
     */
    public void refreshDailyAnalyses();

    /**
     * Scheduled task: refresh customer AI level analysis at most once every 7 days.
     */
    public void refreshWeeklyLevelAnalyses();

    /**
     * AI分析通话内容
     *
     * @param customerId 客户ID
     * @param callContent 通话内容
     * @return AI分析结果
     */
    public JSONObject analyzeCallContent(Long customerId, String callContent);
}
