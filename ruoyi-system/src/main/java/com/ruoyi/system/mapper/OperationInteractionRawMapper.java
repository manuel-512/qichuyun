package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.OperationInteractionRaw;

/**
 * 互动原始数据Mapper
 *
 * @author 阿然
 */
public interface OperationInteractionRawMapper
{
    /**
     * 查询互动列表（支持条件筛选，前端展示用）
     */
    public List<OperationInteractionRaw> selectOperationInteractionRawList(OperationInteractionRaw query);

    /**
     * 查询互动总数
     */
    public int countOperationInteractionRaw(OperationInteractionRaw query);

    /**
     * 按主键查询互动数据
     */
    public OperationInteractionRaw selectOperationInteractionRawById(Long id);

    /**
     * 按渠道账号+平台互动ID查询
     */
    public OperationInteractionRaw selectByAccountAndInteractionId(Long channelAccountId, String platformInteractionId);

    /**
     * 新增互动数据
     */
    public int insertOperationInteractionRaw(OperationInteractionRaw interactionRaw);

    /**
     * 更新互动数据
     */
    public int updateOperationInteractionRaw(OperationInteractionRaw interactionRaw);

    /**
     * 查询最近互动数据（用于跨渠道归并）
     */
    public List<OperationInteractionRaw> selectRecentInteractions(Date fromTime);

    /**
     * 按拉取批次号查询账号ID列表
     */
    public List<Long> selectAccountIdsByBatchNo(String pullBatchNo);

    /**
     * 查询待预处理互动记录
     */
    public List<OperationInteractionRaw> selectPendingPreprocessList(int limit);

    /**
     * 按ID回写预处理结果
     */
    public int updatePreprocessResult(OperationInteractionRaw interactionRaw);

    /**
     * 查询最近已预处理记录
     */
    public List<OperationInteractionRaw> selectRecentPreprocessedList(int limit);

    /**
     * 查询待规则引擎处理记录
     */
    public List<OperationInteractionRaw> selectPendingRuleList(int limit);

    /**
     * 回写规则引擎结果
     */
    public int updateRuleResult(OperationInteractionRaw interactionRaw);

    /**
     * 查询最近规则处理结果
     */
    public List<OperationInteractionRaw> selectRecentRuleList(int limit);

    /**
     * 查询待模型分类记录
     */
    public List<OperationInteractionRaw> selectPendingModelList(int limit);

    /**
     * 回写模型分类结果
     */
    public int updateModelResult(OperationInteractionRaw interactionRaw);

    /**
     * 查询最近模型分类结果
     */
    public List<OperationInteractionRaw> selectRecentModelList(int limit);

    /**
     * 查询待评分记录
     */
    public List<OperationInteractionRaw> selectPendingScoreList(int limit);

    /**
     * 回写评分结果
     */
    public int updateScoreResult(OperationInteractionRaw interactionRaw);

    /**
     * 查询最近评分结果
     */
    public List<OperationInteractionRaw> selectRecentScoreList(int limit);

    /**
     * 查询待复核队列
     */
    public List<OperationInteractionRaw> selectReviewQueueList(int limit);

    /**
     * 回写复核结果
     */
    public int updateReviewResult(OperationInteractionRaw interactionRaw);

    /**
     * 查询最近复核结果
     */
    public List<OperationInteractionRaw> selectRecentReviewedList(int limit);

    /**
     * AI效果评估概览（精准率/召回率/复核通过率）
     */
    public Map<String, Object> selectAiEffectOverview();

    /**
     * AI效果月度趋势
     */
    public List<Map<String, Object>> selectAiEffectMonthlyTrend(int months);

    /**
     * 查询最近线索状态
     */
    public List<OperationInteractionRaw> selectRecentLeadStateList(int limit);

    /**
     * 更新线索状态
     */
    public int updateLeadState(OperationInteractionRaw interactionRaw);

    /**
     * 回写电话跟进闭环
     */
    public int updatePhoneFollowClosure(OperationInteractionRaw interactionRaw);

    /**
     * 查询最近电话跟进记录
     */
    public List<OperationInteractionRaw> selectRecentPhoneFollowList(int limit);

    /**
     * 回写成交回流信息
     */
    public int updateDealFeedback(OperationInteractionRaw interactionRaw);

    /**
     * 查询最近成交回流记录
     */
    public List<OperationInteractionRaw> selectRecentDealFeedbackList(int limit);
}
