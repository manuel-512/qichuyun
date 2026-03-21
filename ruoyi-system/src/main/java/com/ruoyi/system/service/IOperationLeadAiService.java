package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.OperationAiRuleWeight;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.domain.OperationReviewSummary;
import com.ruoyi.system.domain.OperationScoreRunSummary;
import com.ruoyi.system.domain.OperationModelRunSummary;
import com.ruoyi.system.domain.OperationPreprocessSummary;
import com.ruoyi.system.domain.OperationRuleRunSummary;

/**
 * AI意向线索一期（预处理）Service
 *
 * @author 阿然
 */
public interface IOperationLeadAiService
{
    /**
     * 一键AI全流程分析（预处理→规则→模型→评分）
     */
    public Map<String, Object> runFullAnalysis(int limit);

    /**
     * 执行评论/私信预处理
     */
    public OperationPreprocessSummary runPreprocess(int limit);

    /**
     * 查询最近预处理结果
     */
    public List<OperationInteractionRaw> listRecentPreprocessed(int limit);

    /**
     * 执行规则引擎
     */
    public OperationRuleRunSummary runRuleEngine(int limit);

    /**
     * 查询最近规则处理结果
     */
    public List<OperationInteractionRaw> listRecentRuleResults(int limit);

    /**
     * 执行模型分类
     */
    public OperationModelRunSummary runModelClassify(int limit);

    /**
     * 查询最近模型分类结果
     */
    public List<OperationInteractionRaw> listRecentModelResults(int limit);

    /**
     * 执行评分与解释输出
     */
    public OperationScoreRunSummary runScoring(int limit);

    /**
     * 查询最近评分结果
     */
    public List<OperationInteractionRaw> listRecentScores(int limit);

    /**
     * 查询待复核队列
     */
    public List<OperationInteractionRaw> listReviewQueue(int limit);

    /**
     * 单条复核
     */
    public int reviewOne(Long id, String reviewResult, String reviewNote, String operator);

    /**
     * 批量复核
     */
    public OperationReviewSummary batchReview(List<Long> ids, String reviewResult, String reviewNote, String operator);

    /**
     * 查询最近复核结果
     */
    public List<OperationInteractionRaw> listRecentReviewed(int limit);

    /**
     * 查询规则权重配置
     */
    public List<OperationAiRuleWeight> listRuleWeights();

    /**
     * 保存规则权重
     */
    public int saveRuleWeight(OperationAiRuleWeight weight);

    /**
     * 回填训练样本
     */
    public int backfillFeedbackSamples(int limit);

    /**
     * 训练样本总数
     */
    public Long countFeedbackSamples();

    /**
     * AI效果评估概览
     */
    public Map<String, Object> getAiEffectOverview();

    /**
     * AI效果月度趋势
     */
    public List<Map<String, Object>> listAiEffectTrend(int months);

    /**
     * 查询最近线索状态
     */
    public List<OperationInteractionRaw> listRecentLeadStates(int limit);

    /**
     * 线索状态流转
     */
    public int changeLeadState(Long id, String targetState, String reason, String evidence, String operator);

    /**
     * 线索SLA预警概览
     */
    public Map<String, Object> getLeadSlaOverview(Integer firstFollowHours, Integer continuousHours);

    /**
     * 线索SLA预警列表
     */
    public List<OperationInteractionRaw> listLeadSlaWarnings(Integer firstFollowHours, Integer continuousHours, Integer limit);

    /**
     * 电话跟进闭环提交
     */
    public int submitPhoneFollow(Long id, String phoneFollowResult, String phoneFailReason, java.util.Date nextFollowTime,
        String operator);

    /**
     * 最近电话跟进记录
     */
    public List<OperationInteractionRaw> listRecentPhoneFollow(int limit);

    /**
     * 成交回流提交
     */
    public int submitDealFeedback(Long id, Long customerId, java.util.Date dealTime,
        java.math.BigDecimal dealAmount, String dealRemark, String operator);

    /**
     * 最近成交回流记录
     */
    public List<OperationInteractionRaw> listRecentDealFeedback(int limit);
}
