package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.OperationAiRuleWeight;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.domain.OperationIntentScoreResult;
import com.ruoyi.system.domain.OperationModelClassifyResult;
import com.ruoyi.system.domain.OperationModelRunSummary;
import com.ruoyi.system.domain.OperationPreprocessSummary;
import com.ruoyi.system.domain.OperationReviewSummary;
import com.ruoyi.system.domain.OperationScoreRunSummary;
import com.ruoyi.system.domain.OperationRuleRunSummary;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.mapper.OperationAiFeedbackSampleMapper;
import com.ruoyi.system.mapper.OperationAiRuleWeightMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IOperationLeadAiService;
import com.ruoyi.system.service.IAiLlmService;
import com.ruoyi.system.domain.AiLlmAnalysisResult;
import com.ruoyi.system.utils.AiIntentModelClassifierUtils;
import com.ruoyi.system.utils.AiIntentScoringUtils;
import com.ruoyi.system.utils.AiIntentRuleEngineUtils;
import com.ruoyi.system.utils.AiTextPreprocessUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AI意向线索一期（预处理）Service实现
 *
 * @author 阿然
 */
@Service
public class OperationLeadAiServiceImpl implements IOperationLeadAiService
{
    private static final Logger log = LoggerFactory.getLogger(OperationLeadAiServiceImpl.class);

    private static final String WARNING_FIRST_FOLLOW_TIMEOUT = "first_follow_timeout";
    private static final String WARNING_CONTINUOUS_UNPROCESSED = "continuous_unprocessed";

    private static final String PHONE_FOLLOW_SUCCESS = "success";
    private static final String PHONE_FOLLOW_FAIL = "fail";

    private static final List<String> PHONE_FAIL_REASON_TYPES = Arrays.asList(
        "unreachable", "no_demand", "budget_mismatch", "competitor", "other");

    private static final int DEFAULT_FIRST_FOLLOW_HOURS = 24;
    private static final int DEFAULT_CONTINUOUS_HOURS = 72;

    private static final String STATE_PENDING = "pending";
    private static final String STATE_FOLLOWING = "following";
    private static final String STATE_OPPORTUNITY = "opportunity";
    private static final String STATE_DEAL = "deal";
    private static final String STATE_INVALID = "invalid";

    private final OperationInteractionRawMapper operationInteractionRawMapper;
    private final OperationAiRuleWeightMapper operationAiRuleWeightMapper;
    private final OperationAiFeedbackSampleMapper operationAiFeedbackSampleMapper;
    private final CustomerInfoMapper customerInfoMapper;
    private final SysUserMapper sysUserMapper;
    private final IAiLlmService aiLlmService;

    public OperationLeadAiServiceImpl(OperationInteractionRawMapper operationInteractionRawMapper,
        OperationAiRuleWeightMapper operationAiRuleWeightMapper,
        OperationAiFeedbackSampleMapper operationAiFeedbackSampleMapper,
        CustomerInfoMapper customerInfoMapper,
        SysUserMapper sysUserMapper,
        IAiLlmService aiLlmService)
    {
        this.operationInteractionRawMapper = operationInteractionRawMapper;
        this.operationAiRuleWeightMapper = operationAiRuleWeightMapper;
        this.operationAiFeedbackSampleMapper = operationAiFeedbackSampleMapper;
        this.customerInfoMapper = customerInfoMapper;
        this.sysUserMapper = sysUserMapper;
        this.aiLlmService = aiLlmService;
    }

    @Override
    public Map<String, Object> runFullAnalysis(int limit)
    {
        Map<String, Object> result = new java.util.LinkedHashMap<>();

        // 第一步：预处理
        OperationPreprocessSummary preprocess = runPreprocess(limit);
        result.put("preprocess", preprocess);

        // 第二步：规则引擎
        OperationRuleRunSummary rule = runRuleEngine(limit);
        result.put("rule", rule);

        // 第三步：模型分类（AI）
        OperationModelRunSummary model = runModelClassify(limit);
        result.put("model", model);

        // 第四步：评分
        OperationScoreRunSummary score = runScoring(limit);
        result.put("score", score);

        // 汇总统计
        int totalProcessed = (preprocess != null ? preprocess.getTotalCount() : 0);
        result.put("totalProcessed", totalProcessed);
        result.put("message", "AI分析完成，共处理 " + totalProcessed + " 条数据");

        return result;
    }

    @Override
    public OperationPreprocessSummary runPreprocess(int limit)
    {
        int realLimit = limit <= 0 ? 100 : Math.min(limit, 500);
        List<OperationInteractionRaw> pendingList = operationInteractionRawMapper.selectPendingPreprocessList(realLimit);
        if (pendingList == null)
        {
            pendingList = new ArrayList<>();
        }

        int success = 0;
        int fail = 0;
        Date now = DateUtils.getNowDate();
        for (OperationInteractionRaw item : pendingList)
        {
            try
            {
                String cleanText = AiTextPreprocessUtils.cleanText(item.getInteractionContent());
                String entityTags = AiTextPreprocessUtils.extractEntityTags(cleanText);
                String industryTags = AiTextPreprocessUtils.extractIndustryTags(cleanText);
                String languageCode = AiTextPreprocessUtils.detectLanguage(cleanText);

                OperationInteractionRaw update = new OperationInteractionRaw();
                update.setId(item.getId());
                update.setCleanContent(cleanText);
                update.setEntityTags(entityTags);
                update.setIndustryTags(industryTags);
                update.setLanguageCode(languageCode);
                update.setPreprocessStatus("1");
                update.setPreprocessTime(now);
                update.setUpdateBy("ai_preprocess");
                update.setUpdateTime(now);
                operationInteractionRawMapper.updatePreprocessResult(update);
                success++;
            }
            catch (Exception ex)
            {
                OperationInteractionRaw failUpdate = new OperationInteractionRaw();
                failUpdate.setId(item.getId());
                failUpdate.setPreprocessStatus("2");
                failUpdate.setPreprocessTime(now);
                failUpdate.setUpdateBy("ai_preprocess");
                failUpdate.setUpdateTime(now);
                operationInteractionRawMapper.updatePreprocessResult(failUpdate);
                fail++;
            }
        }

        OperationPreprocessSummary summary = new OperationPreprocessSummary();
        summary.setTotalCount(pendingList.size());
        summary.setSuccessCount(success);
        summary.setFailCount(fail);
        return summary;
    }

    @Override
    public List<OperationInteractionRaw> listRecentPreprocessed(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentPreprocessedList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public OperationRuleRunSummary runRuleEngine(int limit)
    {
        int realLimit = limit <= 0 ? 100 : Math.min(limit, 500);
        List<OperationInteractionRaw> pendingList = operationInteractionRawMapper.selectPendingRuleList(realLimit);
        if (pendingList == null)
        {
            pendingList = new ArrayList<>();
        }

        int success = 0;
        int fail = 0;
        Date now = DateUtils.getNowDate();
        for (OperationInteractionRaw item : pendingList)
        {
            try
            {
                String text = item.getCleanContent();
                if (text == null || text.isEmpty())
                {
                    text = AiTextPreprocessUtils.cleanText(item.getInteractionContent());
                }
                String entityTags = item.getEntityTags() == null ? "" : item.getEntityTags();
                String ruleTags = AiIntentRuleEngineUtils.buildRuleTags(text);
                String contactFlag = AiIntentRuleEngineUtils.detectContactFlag(entityTags, text);
                String spamFlag = AiIntentRuleEngineUtils.detectSpamFlag(text);

                OperationInteractionRaw update = new OperationInteractionRaw();
                update.setId(item.getId());
                update.setRuleStatus("1");
                update.setRuleTags(ruleTags);
                update.setContactFlag(contactFlag);
                update.setSpamFlag(spamFlag);
                update.setUpdateBy("ai_rule");
                update.setUpdateTime(now);
                operationInteractionRawMapper.updateRuleResult(update);
                success++;
            }
            catch (Exception ex)
            {
                OperationInteractionRaw failUpdate = new OperationInteractionRaw();
                failUpdate.setId(item.getId());
                failUpdate.setRuleStatus("2");
                failUpdate.setUpdateBy("ai_rule");
                failUpdate.setUpdateTime(now);
                operationInteractionRawMapper.updateRuleResult(failUpdate);
                fail++;
            }
        }

        OperationRuleRunSummary summary = new OperationRuleRunSummary();
        summary.setTotalCount(pendingList.size());
        summary.setSuccessCount(success);
        summary.setFailCount(fail);
        return summary;
    }

    @Override
    public List<OperationInteractionRaw> listRecentRuleResults(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentRuleList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public OperationModelRunSummary runModelClassify(int limit)
    {
        int realLimit = limit <= 0 ? 100 : Math.min(limit, 500);
        List<OperationInteractionRaw> pendingList = operationInteractionRawMapper.selectPendingModelList(realLimit);
        if (pendingList == null)
        {
            pendingList = new ArrayList<>();
        }

        int success = 0;
        int fail = 0;
        Date now = DateUtils.getNowDate();
        boolean llmAvailable = aiLlmService != null && aiLlmService.isAvailable();
        for (OperationInteractionRaw item : pendingList)
        {
            try
            {
                String text = item.getCleanContent();
                if (text == null || text.isEmpty())
                {
                    text = AiTextPreprocessUtils.cleanText(item.getInteractionContent());
                }

                OperationInteractionRaw update = new OperationInteractionRaw();
                update.setId(item.getId());
                update.setUpdateBy("ai_model");
                update.setUpdateTime(now);

                // 优先使用LLM大模型分析
                boolean usedLlm = false;
                if (llmAvailable)
                {
                    try
                    {
                        AiLlmAnalysisResult llmResult = aiLlmService.analyzeComment(text, "unknown", item.getUserName());
                        if (llmResult != null)
                        {
                            update.setModelStatus("1");
                            update.setModelCategory(llmResult.getCategory());
                            update.setModelConfidence(llmResult.getConfidence() > 0 ? new BigDecimal(String.valueOf(llmResult.getConfidence())) : new BigDecimal("0.80"));
                            update.setIsValid(llmResult.isSpam() ? "0" : "1");
                            if (llmResult.isSpam())
                            {
                                update.setInvalidReason("llm_spam_detected");
                            }
                            // 将LLM提取的联系方式回写
                            if (llmResult.getContactPhone() != null && !llmResult.getContactPhone().isEmpty())
                            {
                                update.setContactFlag("1");
                            }
                            // LLM同时输出评分时，直接写入评分字段（跳过后续runScoring环节）
                            if (llmResult.getIntentScore() > 0)
                            {
                                update.setScoreStatus("1");
                                update.setIntentScore(llmResult.getIntentScore());
                                String level = llmResult.getIntentLevel();
                                update.setIntentLevel(level != null && !level.isEmpty() ? level : deriveLevelFromScore(llmResult.getIntentScore()));
                                List<String> reasons = llmResult.getReasonTags();
                                String reasonStr = (reasons != null && !reasons.isEmpty()) ? String.join(",", reasons) : "llm_analysis";
                                update.setReasonTags(reasonStr);
                            }
                            usedLlm = true;
                            log.info("LLM分析成功 interactionId={}, category={}, score={}",
                                item.getId(), llmResult.getCategory(), llmResult.getIntentScore());
                        }
                    }
                    catch (Exception llmEx)
                    {
                        log.warn("LLM分析失败，回退到规则引擎 interactionId={}: {}", item.getId(), llmEx.getMessage());
                    }
                }

                // 回退到关键词规则引擎
                if (!usedLlm)
                {
                    OperationModelClassifyResult result = AiIntentModelClassifierUtils.classify(text, item.getSpamFlag());
                    update.setModelStatus("1");
                    update.setModelCategory(result.getCategory());
                    update.setModelConfidence(result.getConfidence());
                    update.setInvalidReason(result.getInvalidReason());
                    update.setIsValid("1".equals(result.getInvalidFlag()) ? "0" : "1");
                }

                operationInteractionRawMapper.updateModelResult(update);
                success++;
            }
            catch (Exception ex)
            {
                OperationInteractionRaw failUpdate = new OperationInteractionRaw();
                failUpdate.setId(item.getId());
                failUpdate.setModelStatus("2");
                failUpdate.setUpdateBy("ai_model");
                failUpdate.setUpdateTime(now);
                operationInteractionRawMapper.updateModelResult(failUpdate);
                fail++;
            }
        }

        OperationModelRunSummary summary = new OperationModelRunSummary();
        summary.setTotalCount(pendingList.size());
        summary.setSuccessCount(success);
        summary.setFailCount(fail);
        return summary;
    }

    @Override
    public List<OperationInteractionRaw> listRecentModelResults(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentModelList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public OperationScoreRunSummary runScoring(int limit)
    {
        int realLimit = limit <= 0 ? 100 : Math.min(limit, 500);
        List<OperationInteractionRaw> pendingList = operationInteractionRawMapper.selectPendingScoreList(realLimit);
        if (pendingList == null)
        {
            pendingList = new ArrayList<>();
        }

        int success = 0;
        int fail = 0;
        Date now = DateUtils.getNowDate();
        Map<String, Integer> weights = loadWeightMap();
        for (OperationInteractionRaw item : pendingList)
        {
            try
            {
                OperationInteractionRaw update = new OperationInteractionRaw();
                update.setId(item.getId());
                update.setScoreStatus("1");
                update.setUpdateBy("ai_score");
                update.setUpdateTime(now);

                // 如果 runModelClassify 阶段 LLM 已直接写入了评分，则此处已被
                // selectPendingScoreList 排除 (score_status='1')，不会重复处理。
                // 此处仅处理规则引擎分类后的记录。
                OperationIntentScoreResult scoreResult = AiIntentScoringUtils.score(
                    item.getModelCategory(), item.getRuleTags(), item.getContactFlag(), item.getSpamFlag(), weights);
                update.setIntentScore(scoreResult.getIntentScore());
                update.setIntentLevel(scoreResult.getIntentLevel());
                update.setReasonTags(scoreResult.getReasonTags());

                operationInteractionRawMapper.updateScoreResult(update);
                success++;
            }
            catch (Exception ex)
            {
                OperationInteractionRaw failUpdate = new OperationInteractionRaw();
                failUpdate.setId(item.getId());
                failUpdate.setScoreStatus("2");
                failUpdate.setUpdateBy("ai_score");
                failUpdate.setUpdateTime(now);
                operationInteractionRawMapper.updateScoreResult(failUpdate);
                fail++;
            }
        }

        OperationScoreRunSummary summary = new OperationScoreRunSummary();
        summary.setTotalCount(pendingList.size());
        summary.setSuccessCount(success);
        summary.setFailCount(fail);
        return summary;
    }

    @Override
    public List<OperationInteractionRaw> listRecentScores(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentScoreList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public List<OperationInteractionRaw> listReviewQueue(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectReviewQueueList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public int reviewOne(Long id, String reviewResult, String reviewNote, String operator)
    {
        if (id == null)
        {
            return 0;
        }
        Date now = DateUtils.getNowDate();
        OperationInteractionRaw update = new OperationInteractionRaw();
        update.setId(id);
        update.setReviewStatus("1");
        update.setReviewResult(reviewResult);
        update.setReviewNote(reviewNote);
        update.setReviewBy(operator);
        update.setReviewTime(now);
        if ("pass".equals(reviewResult))
        {
            update.setIsValid("1");
        }
        else if ("reject".equals(reviewResult))
        {
            update.setIsValid("0");
            if (reviewNote == null || reviewNote.isEmpty())
            {
                update.setInvalidReason("manual_reject");
            }
        }
        update.setUpdateBy(operator);
        update.setUpdateTime(now);
        int rows = operationInteractionRawMapper.updateReviewResult(update);
        if (rows > 0)
        {
            operationAiFeedbackSampleMapper.insertSampleByInteractionId(id);
        }
        return rows;
    }

    @Override
    public OperationReviewSummary batchReview(List<Long> ids, String reviewResult, String reviewNote, String operator)
    {
        OperationReviewSummary summary = new OperationReviewSummary();
        if (ids == null || ids.isEmpty())
        {
            summary.setTotalCount(0);
            summary.setSuccessCount(0);
            summary.setFailCount(0);
            return summary;
        }

        int success = 0;
        int fail = 0;
        for (Long id : ids)
        {
            int rows = reviewOne(id, reviewResult, reviewNote, operator);
            if (rows > 0)
            {
                success++;
            }
            else
            {
                fail++;
            }
        }

        summary.setTotalCount(ids.size());
        summary.setSuccessCount(success);
        summary.setFailCount(fail);
        return summary;
    }

    @Override
    public List<OperationInteractionRaw> listRecentReviewed(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentReviewedList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public List<OperationAiRuleWeight> listRuleWeights()
    {
        return operationAiRuleWeightMapper.selectRuleWeightList();
    }

    @Override
    public int saveRuleWeight(OperationAiRuleWeight weight)
    {
        if (weight == null || weight.getRuleKey() == null || weight.getRuleKey().isEmpty())
        {
            return 0;
        }
        OperationAiRuleWeight existed = operationAiRuleWeightMapper.selectByRuleKey(weight.getRuleKey());
        if (existed == null)
        {
            if (weight.getStatus() == null)
            {
                weight.setStatus("1");
            }
            return operationAiRuleWeightMapper.insertRuleWeight(weight);
        }
        if (weight.getRuleName() == null)
        {
            weight.setRuleName(existed.getRuleName());
        }
        if (weight.getStatus() == null)
        {
            weight.setStatus(existed.getStatus());
        }
        return operationAiRuleWeightMapper.updateRuleWeight(weight);
    }

    @Override
    public int backfillFeedbackSamples(int limit)
    {
        int realLimit = limit <= 0 ? 200 : Math.min(limit, 2000);
        return operationAiFeedbackSampleMapper.batchBackfillSamples(realLimit);
    }

    @Override
    public Long countFeedbackSamples()
    {
        Long count = operationAiFeedbackSampleMapper.countSamples();
        return count == null ? 0L : count;
    }

    @Override
    public Map<String, Object> getAiEffectOverview()
    {
        Map<String, Object> data = operationInteractionRawMapper.selectAiEffectOverview();
        return data == null ? new HashMap<>() : data;
    }

    @Override
    public List<Map<String, Object>> listAiEffectTrend(int months)
    {
        int realMonths = months <= 0 ? 6 : Math.min(months, 24);
        List<Map<String, Object>> list = operationInteractionRawMapper.selectAiEffectMonthlyTrend(realMonths);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public List<OperationInteractionRaw> listRecentLeadStates(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentLeadStateList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public int changeLeadState(Long id, String targetState, String reason, String evidence, String operator)
    {
        if (id == null || StringUtils.isBlank(targetState) || StringUtils.isBlank(reason) || StringUtils.isBlank(evidence))
        {
            return 0;
        }
        String normalizedTargetState = normalizeState(targetState);
        if (normalizedTargetState == null)
        {
            return 0;
        }

        OperationInteractionRaw current = operationInteractionRawMapper.selectOperationInteractionRawById(id);
        if (current == null)
        {
            return 0;
        }

        String currentState = normalizeState(current.getLeadState());
        if (currentState == null)
        {
            currentState = STATE_PENDING;
        }
        if (!canTransit(currentState, normalizedTargetState))
        {
            return 0;
        }

        Date now = DateUtils.getNowDate();
        OperationInteractionRaw update = new OperationInteractionRaw();
        update.setId(id);
        update.setLeadState(normalizedTargetState);
        update.setLeadStateReason(reason);
        update.setLeadStateEvidence(evidence);
        update.setLeadStateTime(now);
        update.setUpdateBy(operator);
        update.setUpdateTime(now);
        return operationInteractionRawMapper.updateLeadState(update);
    }

    @Override
    public Map<String, Object> getLeadSlaOverview(Integer firstFollowHours, Integer continuousHours)
    {
        int realFirstFollowHours = normalizeFirstFollowHours(firstFollowHours);
        int realContinuousHours = normalizeContinuousHours(continuousHours);

        List<OperationInteractionRaw> warnings = listLeadSlaWarnings(realFirstFollowHours, realContinuousHours, 500);
        int firstFollowTimeoutCount = 0;
        int continuousUnprocessedCount = 0;
        for (OperationInteractionRaw item : warnings)
        {
            if (WARNING_FIRST_FOLLOW_TIMEOUT.equals(item.getSlaWarningType()))
            {
                firstFollowTimeoutCount++;
            }
            else if (WARNING_CONTINUOUS_UNPROCESSED.equals(item.getSlaWarningType()))
            {
                continuousUnprocessedCount++;
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("firstFollowHours", realFirstFollowHours);
        data.put("continuousHours", realContinuousHours);
        data.put("firstFollowTimeoutCount", firstFollowTimeoutCount);
        data.put("continuousUnprocessedCount", continuousUnprocessedCount);
        data.put("totalWarningCount", warnings.size());
        return data;
    }

    @Override
    public List<OperationInteractionRaw> listLeadSlaWarnings(Integer firstFollowHours, Integer continuousHours, Integer limit)
    {
        int realFirstFollowHours = normalizeFirstFollowHours(firstFollowHours);
        int realContinuousHours = normalizeContinuousHours(continuousHours);
        int realLimit = (limit == null || limit <= 0) ? 100 : Math.min(limit, 500);

        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentLeadStateList(realLimit);
        if (list == null || list.isEmpty())
        {
            return new ArrayList<>();
        }

        List<OperationInteractionRaw> warnings = new ArrayList<>();
        Date now = DateUtils.getNowDate();
        for (OperationInteractionRaw item : list)
        {
            String state = normalizeStateOrDefault(item.getLeadState());
            long overdueHours = calculateOverdueHours(item, state, now);
            String warningType = resolveSlaWarningType(state, overdueHours, realFirstFollowHours, realContinuousHours);
            if (warningType != null)
            {
                item.setSlaWarningType(warningType);
                item.setOverdueHours((int) overdueHours);
                item.setRemindTargets(buildRemindTargets(item.getUpdateBy()));
                warnings.add(item);
            }
        }
        return warnings;
    }

    @Override
    public int submitPhoneFollow(Long id, String phoneFollowResult, String phoneFailReason, Date nextFollowTime, String operator)
    {
        String normalizedResult = normalizePhoneFollowResult(phoneFollowResult);
        if (id == null || normalizedResult == null)
        {
            return 0;
        }

        if (PHONE_FOLLOW_FAIL.equals(normalizedResult) && !isValidPhoneFailReason(phoneFailReason))
        {
            return 0;
        }

        OperationInteractionRaw current = operationInteractionRawMapper.selectOperationInteractionRawById(id);
        if (current == null)
        {
            return 0;
        }

        Date now = DateUtils.getNowDate();
        OperationInteractionRaw update = new OperationInteractionRaw();
        update.setId(id);
        update.setPhoneFollowResult(normalizedResult);
        update.setPhoneFailReason(PHONE_FOLLOW_FAIL.equals(normalizedResult) ? phoneFailReason : null);
        update.setNextFollowTime(nextFollowTime);
        update.setPhoneFollowBy(operator);
        update.setPhoneFollowTime(now);
        update.setUpdateBy(operator);
        update.setUpdateTime(now);
        return operationInteractionRawMapper.updatePhoneFollowClosure(update);
    }

    @Override
    public List<OperationInteractionRaw> listRecentPhoneFollow(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentPhoneFollowList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public int submitDealFeedback(Long id, Long customerId, Date dealTime, BigDecimal dealAmount, String dealRemark,
        String operator)
    {
        if (id == null)
        {
            return 0;
        }

        OperationInteractionRaw current = operationInteractionRawMapper.selectOperationInteractionRawById(id);
        if (current == null)
        {
            return 0;
        }

        CustomerInfo customer = null;
        if (customerId != null)
        {
            customer = customerInfoMapper.selectCustomerInfoById(customerId);
            if (customer == null)
            {
                return 0;
            }
        }

        Date now = DateUtils.getNowDate();
        Date realDealTime = dealTime == null ? now : dealTime;
        String defaultEvidence = customerId == null ? "成交回流提交" : "成交客户ID:" + customerId;
        OperationInteractionRaw update = new OperationInteractionRaw();
        update.setId(id);
        update.setLeadState(STATE_DEAL);
        update.setLeadStateReason(StringUtils.isBlank(current.getLeadStateReason())
            ? "成交回流" : current.getLeadStateReason());
        update.setLeadStateEvidence(StringUtils.isBlank(current.getLeadStateEvidence())
            ? defaultEvidence
            : current.getLeadStateEvidence());
        update.setLeadStateTime(now);
        update.setDealCustomerId(customerId);
        update.setDealCustomerName(customer == null ? null : customer.getCustomerName());
        update.setDealTime(realDealTime);
        update.setDealAmount(dealAmount);
        update.setDealRemark(dealRemark);
        update.setDealFeedbackBy(operator);
        update.setDealFeedbackTime(now);
        update.setUpdateBy(operator);
        update.setUpdateTime(now);

        int rows = operationInteractionRawMapper.updateDealFeedback(update);
        if (rows <= 0)
        {
            return rows;
        }

        if (customer != null)
        {
            CustomerInfo customerUpdate = new CustomerInfo();
            customerUpdate.setId(customerId);
            customerUpdate.setCustomerStatus(2);
            customerInfoMapper.updateCustomerInfo(customerUpdate);
        }
        return rows;
    }

    @Override
    public List<OperationInteractionRaw> listRecentDealFeedback(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 200);
        List<OperationInteractionRaw> list = operationInteractionRawMapper.selectRecentDealFeedbackList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    private String normalizeStateOrDefault(String state)
    {
        String normalized = normalizeState(state);
        return normalized == null ? STATE_PENDING : normalized;
    }

    private long calculateOverdueHours(OperationInteractionRaw item, String state, Date now)
    {
        Date baselineTime = resolveSlaBaselineTime(item, state);
        if (baselineTime == null)
        {
            return -1L;
        }
        return TimeUnit.MILLISECONDS.toHours(now.getTime() - baselineTime.getTime());
    }

    private String resolveSlaWarningType(String state, long overdueHours, int firstFollowHours, int continuousHours)
    {
        if (overdueHours < 0)
        {
            return null;
        }
        if (STATE_PENDING.equals(state) && overdueHours > firstFollowHours)
        {
            return WARNING_FIRST_FOLLOW_TIMEOUT;
        }
        if (Arrays.asList(STATE_FOLLOWING, STATE_OPPORTUNITY).contains(state) && overdueHours > continuousHours)
        {
            return WARNING_CONTINUOUS_UNPROCESSED;
        }
        return null;
    }

    private String normalizePhoneFollowResult(String phoneFollowResult)
    {
        if (StringUtils.isBlank(phoneFollowResult))
        {
            return null;
        }
        String normalized = phoneFollowResult.trim().toLowerCase();
        if (PHONE_FOLLOW_SUCCESS.equals(normalized) || PHONE_FOLLOW_FAIL.equals(normalized))
        {
            return normalized;
        }
        return null;
    }

    private boolean isValidPhoneFailReason(String phoneFailReason)
    {
        if (StringUtils.isBlank(phoneFailReason))
        {
            return false;
        }
        return PHONE_FAIL_REASON_TYPES.contains(phoneFailReason.trim().toLowerCase());
    }

    private String normalizeState(String state)
    {
        if (StringUtils.isEmpty(state))
        {
            return null;
        }
        String normalized = state.trim().toLowerCase();
        if (STATE_PENDING.equals(normalized) || STATE_FOLLOWING.equals(normalized)
            || STATE_OPPORTUNITY.equals(normalized) || STATE_DEAL.equals(normalized)
            || STATE_INVALID.equals(normalized))
        {
            return normalized;
        }
        return null;
    }

    private boolean canTransit(String fromState, String toState)
    {
        if (fromState.equals(toState))
        {
            return true;
        }
        if (STATE_PENDING.equals(fromState))
        {
            return STATE_FOLLOWING.equals(toState);
        }
        if (STATE_FOLLOWING.equals(fromState))
        {
            return Arrays.asList(STATE_OPPORTUNITY, STATE_INVALID).contains(toState);
        }
        if (STATE_OPPORTUNITY.equals(fromState))
        {
            return Arrays.asList(STATE_DEAL, STATE_INVALID).contains(toState);
        }
        return false;
    }

    private int normalizeFirstFollowHours(Integer firstFollowHours)
    {
        if (firstFollowHours == null || firstFollowHours <= 0)
        {
            return DEFAULT_FIRST_FOLLOW_HOURS;
        }
        return Math.min(firstFollowHours, 24 * 30);
    }

    private int normalizeContinuousHours(Integer continuousHours)
    {
        if (continuousHours == null || continuousHours <= 0)
        {
            return DEFAULT_CONTINUOUS_HOURS;
        }
        return Math.min(continuousHours, 24 * 60);
    }

    private Date resolveSlaBaselineTime(OperationInteractionRaw item, String state)
    {
        if (item == null)
        {
            return null;
        }
        if (STATE_PENDING.equals(state))
        {
            if (item.getInteractionTime() != null)
            {
                return item.getInteractionTime();
            }
            return item.getCreateTime();
        }
        if (item.getLeadStateTime() != null)
        {
            return item.getLeadStateTime();
        }
        if (item.getUpdateTime() != null)
        {
            return item.getUpdateTime();
        }
        if (item.getInteractionTime() != null)
        {
            return item.getInteractionTime();
        }
        return item.getCreateTime();
    }

    private String buildRemindTargets(String owner)
    {
        String ownerName = StringUtils.isBlank(owner) ? "未分配" : owner;
        String leaderName = "部门主管";
        if (StringUtils.isNotBlank(owner))
        {
            try
            {
                SysUser user = sysUserMapper.selectUserByUserName(owner);
                if (user != null && user.getDept() != null && StringUtils.isNotBlank(user.getDept().getLeader()))
                {
                    leaderName = user.getDept().getLeader();
                }
            }
            catch (Exception ex)
            {
                leaderName = "部门主管";
            }
        }
        return "责任人：" + ownerName + "；主管：" + leaderName;
    }

    private Map<String, Integer> loadWeightMap()
    {
        List<OperationAiRuleWeight> list = operationAiRuleWeightMapper.selectRuleWeightList();
        Map<String, Integer> map = new HashMap<>();
        if (list == null)
        {
            return map;
        }
        for (OperationAiRuleWeight item : list)
        {
            if (item != null && "1".equals(item.getStatus()) && item.getRuleKey() != null && item.getWeightValue() != null)
            {
                map.put(item.getRuleKey(), item.getWeightValue());
            }
        }
        return map;
    }

    /**
     * 根据分数推导意向等级
     */
    private String deriveLevelFromScore(int score)
    {
        if (score >= 80) return "high";
        if (score >= 50) return "medium";
        if (score >= 20) return "low";
        return "none";
    }
}
