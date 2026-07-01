package com.ruoyi.system.service.impl;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.config.AiLlmConfig;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerAiLevelHistory;
import com.ruoyi.system.domain.CustomerAiProgress;
import com.ruoyi.system.domain.CustomerFollowAiAnalysis;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.mapper.AudioAnalysisMapper;
import com.ruoyi.system.mapper.CustomerAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerAiLevelHistoryMapper;
import com.ruoyi.system.mapper.CustomerFollowAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.ICustomerAiService;
import com.ruoyi.system.service.helper.CustomerAiProgressTracker;
import com.ruoyi.system.utils.FollowAiAnalysisCopyUtils;

/**
 * 客户AI智能分析Service实现
 * 优先使用LLM大模型分析，不可用时回退到规则引擎评分
 *
 * @author 伊甸
 * @date 2026-03-05
 */
@Service
public class CustomerAiServiceImpl implements ICustomerAiService
{
    private static final Logger log = LoggerFactory.getLogger(CustomerAiServiceImpl.class);
    private static final int SCHEDULED_LEVEL_ANALYSIS_LIMIT = 200;
    private static final int HIGH_PRIORITY_ANALYSIS_INTERVAL_DAYS = 7;
    private static final int ACTIVE_ANALYSIS_INTERVAL_DAYS = 14;
    private static final int NORMAL_ANALYSIS_INTERVAL_DAYS = 30;
    private static final int SILENT_ANALYSIS_INTERVAL_DAYS = 90;

    private final ConcurrentHashMap<Long, Object> analysisLocks = new ConcurrentHashMap<>();

    /**
     * LLM错误类型分类
     */
    private enum LlmErrorType
    {
        CONFIG_ERROR,      // 配置错误（不可重试）
        AUTH_ERROR,        // 认证错误（不可重试）
        RATE_LIMIT,        // 限流错误（可重试，需退避）
        TIMEOUT,           // 超时错误（可重试）
        SERVER_ERROR,      // 服务器错误（可重试）
        PARSE_ERROR,       // 解析错误（不可重试）
        NETWORK_ERROR      // 网络错误（可重试）
    }

    /**
     * LLM异常包装类
     */
    private static class LlmException extends Exception
    {
        private final LlmErrorType errorType;
        private final int httpStatus;
        private final String rawResponse;

        public LlmException(LlmErrorType errorType, String message, Throwable cause)
        {
            super(message, cause);
            this.errorType = errorType;
            this.httpStatus = 0;
            this.rawResponse = null;
        }

        public LlmException(LlmErrorType errorType, int httpStatus, String rawResponse)
        {
            super("HTTP " + httpStatus + ": " + truncate(rawResponse, 200));
            this.errorType = errorType;
            this.httpStatus = httpStatus;
            this.rawResponse = rawResponse;
        }

        public boolean isRetryable()
        {
            return errorType == LlmErrorType.RATE_LIMIT
                || errorType == LlmErrorType.TIMEOUT
                || errorType == LlmErrorType.SERVER_ERROR
                || errorType == LlmErrorType.NETWORK_ERROR;
        }

        public boolean needsBackoff()
        {
            return errorType == LlmErrorType.RATE_LIMIT;
        }

        private static String truncate(String text, int maxLen)
        {
            if (text == null) return "";
            return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
        }
    }

    /** 客户分析专属系统提示词 */
    private static final String SYSTEM_PROMPT = """
            你是一位资深的汽车制造业产业园招商分析师，拥有20年B2B客户评估经验。
            你的核心任务是：根据客户档案和历史跟进记录，给出专业、客观的客户价值评估。

            评分标准（0-100分）：
            - 90-100分(A级): 高价值客户，意向明确，有具体需求和预算，近期可成交
            - 70-89分(B级): 中高价值客户，有一定意向，需持续跟进培育
            - 50-69分(C级): 一般客户，意向不明确，需要更多信息和接触
            - 0-49分(D级): 低价值客户，暂无明确需求，长期培育或建议释放

            风险评估标准：
            - high: 超过30天未跟进，或客户明确表达不感兴趣，或成交客户超60天无维护
            - medium: 14-30天未跟进，或跟进频率明显下降，或存在成交阻力
            - low: 近期有积极互动，跟进节奏正常

            请基于数据客观分析，不要虚构不存在的信息。
            """;

    /** 用户提示词模板 */
    private static final String USER_PROMPT_TEMPLATE = """
            请分析以下客户资料和跟进记录，返回严格的JSON格式结果。

            === 客户档案 ===
            企业名称: %s
            联系人: %s    电话: %s
            行业类型: %s    主营产品: %s
            客户状态: %s    意向等级(人工标注): %s
            上年产值: %s万    上年税收: %s万
            需求面积: %s㎡    场地性质: %s
            所在地区: %s    企业地址: %s
            痛点: %s
            成交阻力: %s
            客情概览: %s

            === 跟进记录（按时间倒序，共%d条） ===
            %s

            请严格按以下JSON格式返回（不要包含markdown代码块）：
            {
              "ai_score": 0到100的意向评分,
              "ai_level": "推荐等级A或B或C或D",
              "level_reason": "等级判断依据，一句话说明",
              "risk_level": "high或medium或low",
              "risk_reason": "风险原因，一句话说明",
              "tags": ["标签1", "标签2", "标签3"],
              "suggestion": "综合建议，2-3句话，包含具体行动建议和时间建议",
              "industry_chain": "该企业在汽车产业链中的位置描述"
            }
            """;

    @Autowired
    private CustomerAiAnalysisMapper aiAnalysisMapper;

    @Autowired
    private CustomerAiLevelHistoryMapper levelHistoryMapper;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerFollowRecordMapper followRecordMapper;

    @Autowired
    private CustomerFollowAiAnalysisMapper followAiAnalysisMapper;

    @Autowired
    private AudioAnalysisMapper audioAnalysisMapper;

    @Autowired
    private AiLlmConfig aiLlmConfig;

    @Autowired
    private CustomerAiProgressTracker customerAiProgressTracker;

    private final HttpClient httpClient;

    public CustomerAiServiceImpl()
    {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public CustomerAiAnalysis getAnalysis(Long customerId)
    {
        // 1. 查缓存
        CustomerAiAnalysis cached = aiAnalysisMapper.selectByCustomerId(customerId);
        if (cached != null)
        {
            // 检查是否过期（有新跟进未分析）
            markStaleIfNeeded(cached, customerId);
            normalizeCurrentLevelDays(cached, customerId);
            return cached;
        }
        // 2. 无缓存，触发分析
        return analyzeWithCustomerLock(customerId, false);
    }

    @Override
    public CustomerAiAnalysis reAnalyze(Long customerId)
    {
        return analyzeWithCustomerLock(customerId, true);
    }

    @Override
    public CustomerAiProgress getAnalysisProgress(Long customerId)
    {
        return customerAiProgressTracker.get(customerId);
    }

    private CustomerAiAnalysis analyzeWithCustomerLock(Long customerId, boolean force)
    {
        Object lock = analysisLocks.computeIfAbsent(customerId, key -> new Object());
        long requestedAt = System.currentTimeMillis();
        boolean waitForCurrentRun = isAnalysisRunning(customerAiProgressTracker.get(customerId));
        synchronized (lock)
        {
            CustomerAiAnalysis latest = aiAnalysisMapper.selectByCustomerId(customerId);
            if (latest != null && (!force || waitForCurrentRun || isAnalysisUpdatedAfter(latest, requestedAt)))
            {
                markStaleIfNeeded(latest, customerId);
                normalizeCurrentLevelDays(latest, customerId);
                return latest;
            }
            if (waitForCurrentRun)
            {
                CustomerAiProgress progress = customerAiProgressTracker.get(customerId);
                if ("failed".equals(progress.getStatus()))
                {
                    throw new ServiceException(progress.getMessage() != null ? progress.getMessage() : "AI等级分析失败，请稍后重试");
                }
            }

            try
            {
                return doAnalyze(customerId);
            }
            catch (Exception e)
            {
                customerAiProgressTracker.fail(customerId, "AI等级分析失败，请稍后重试");
                log.error("AI等级分析执行失败: customerId={}, force={}", customerId, force, e);
                if (e instanceof ServiceException)
                {
                    throw (ServiceException) e;
                }
                throw new ServiceException("AI等级分析失败，请稍后重试");
            }
        }
    }

    private boolean isAnalysisRunning(CustomerAiProgress progress)
    {
        return progress != null && "running".equals(progress.getStatus());
    }

    private boolean isAnalysisUpdatedAfter(CustomerAiAnalysis analysis, long timestamp)
    {
        return analysis != null
            && analysis.getAnalyzedAt() != null
            && analysis.getAnalyzedAt().getTime() >= timestamp;
    }

    /**
     * 执行分析核心逻辑
     */
    private CustomerAiAnalysis doAnalyze(Long customerId)
    {
        customerAiProgressTracker.start(customerId, "profile", 6, "正在载入客户档案与基础画像...");

        // 1. 加载客户信息
        CustomerInfo customer = customerInfoMapper.selectCustomerInfoById(customerId);
        if (customer == null)
        {
            throw new ServiceException("客户不存在");
        }

        // 2. 加载全部跟进记录
        customerAiProgressTracker.update(customerId, "follow", 24, "正在整理跟进记录、客户状态与行为特征...");
        CustomerFollowRecord query = new CustomerFollowRecord();
        query.setCustomerId(customerId);
        List<CustomerFollowRecord> follows = followRecordMapper.selectCustomerFollowRecordList(query);

        // 3. 优先尝试LLM分析
        CustomerAiAnalysis result = null;
        if (aiLlmConfig != null && aiLlmConfig.isAvailable())
        {
            customerAiProgressTracker.update(customerId, "llm", 48, "正在准备大模型分析上下文...");
            try
            {
                log.info("即将调用LLM分析: customerId={}", customerId);
                result = analyzByLlm(customer, follows);
                log.info("LLM分析调用完成: customerId={}", customerId);
            }
            catch (Exception e)
            {
                customerAiProgressTracker.update(customerId, "llm", 72, "大模型调用异常，正在切换规则引擎继续分析...");
                log.error("LLM分析客户[{}]失败，回退到规则引擎: {}", customerId, e.getMessage(), e);
            }
        }
        else
        {
            customerAiProgressTracker.update(customerId, "llm", 72, "大模型当前不可用，正在切换规则引擎继续分析...");
        }

        // 4. LLM不可用或失败，使用规则引擎
        if (result == null)
        {
            result = analyzeByRules(customer, follows);
        }

        // 5. 存入/更新数据库
        customerAiProgressTracker.update(customerId, "result", 88, "正在生成综合评分、建议并写入分析结果...");
        result.setCustomerId(customerId);
        result.setAnalyzedAt(new Date());

        // 6. 计算当前等级持续天数
        CustomerAiAnalysis existing = aiAnalysisMapper.selectByCustomerId(customerId);
        result.setCurrentLevelDays(calculateCurrentLevelDays(customerId, result.getAiLevel(), result.getAnalyzedAt()));

        // 7. 计算等级变化因子（对比上一次历史记录）
        computeLevelFactors(result, customerId);

        if (existing != null)
        {
            aiAnalysisMapper.updateByCustomerId(result);
            result.setId(existing.getId());
        }
        else
        {
            aiAnalysisMapper.insertAnalysis(result);
        }

        // 8. 写入等级历史记录
        customerAiProgressTracker.update(customerId, "result", 96, "正在保存等级历史与变化原因...");
        saveLevelHistory(result);

        result.setStale(false);
        customerAiProgressTracker.complete(customerId, "completed", 100, buildProgressCompleteMessage(result), result.getFromLlm());
        return result;
    }

    // ==================== LLM 分析 ====================

    /**
     * 使用LLM大模型分析客户（增强版：配置验证+指数退避）
     */
    private CustomerAiAnalysis analyzByLlm(CustomerInfo customer, List<CustomerFollowRecord> follows)
    {
        log.info("=== analyzByLlm开始 === customerId={}", customer.getId());

        // 1. 配置验证
        String configError = aiLlmConfig.getValidationError();
        if (configError != null)
        {
            customerAiProgressTracker.update(customer.getId(), "llm", 58, "大模型配置校验未通过，准备切换规则引擎...");
            log.error("LLM配置验证失败: {}", configError);
            return null;
        }

        customerAiProgressTracker.update(customer.getId(), "llm", 56, "正在构建客户画像与跟进记录提示词...");
        log.info("准备构建提示词: customerId={}", customer.getId());
        String userPrompt = buildPrompt(customer, follows);
        log.info("提示词构建完成: customerId={}, 长度={}", customer.getId(), userPrompt.length());

        log.info("开始LLM分析: customerId={}, 模型={}, URL={}, 提示词长度={}字符",
                customer.getId(), aiLlmConfig.getModel(), aiLlmConfig.getApiUrl(), userPrompt.length());

        int maxRetries = aiLlmConfig.getMaxRetries();
        int baseDelayMs = 1000;

        for (int attempt = 1; attempt <= maxRetries; attempt++)
        {
            try
            {
                String response = callLlmApi(userPrompt, "level_analysis");
                customerAiProgressTracker.update(customer.getId(), "result", 82, "大模型已返回结果，正在解析评分与建议...");
                log.info("LLM响应成功(第{}次): 响应长度={}字符", attempt, response != null ? response.length() : 0);

                CustomerAiAnalysis result = parseLlmResponse(response);
                if (result != null)
                {
                    result.setFromLlm(true);
                    customerAiProgressTracker.update(customer.getId(), "result", 86, "大模型分析完成，正在整理综合结论...");
                    log.info("LLM客户分析成功: customerId={}, score={}, level={}",
                            customer.getId(), result.getAiScore(), result.getAiLevel());
                    return result;
                }

                log.error("LLM返回解析失败(第{}次), 原始响应: {}", attempt,
                        response != null && response.length() > 500 ? response.substring(0, 500) + "..." : response);
                break;
            }
            catch (LlmException e)
            {
                log.error("LLM调用失败(第{}/{}次) [{}]: {}", attempt, maxRetries, e.errorType, e.getMessage());

                if (!e.isRetryable())
                {
                    log.error("遇到不可重试错误，终止LLM分析: errorType={}, httpStatus={}",
                            e.errorType, e.httpStatus);
                    if (e.rawResponse != null && e.rawResponse.length() < 1000)
                    {
                        log.error("完整响应: {}", e.rawResponse);
                    }
                    break;
                }

                if (attempt < maxRetries)
                {
                    int delayMs = e.needsBackoff()
                        ? baseDelayMs * (1 << (attempt - 1))
                        : baseDelayMs;

                    customerAiProgressTracker.update(customer.getId(), "llm", 68,
                            String.format("大模型响应波动，正在进行第%d次重试...", attempt + 1));
                    log.warn("将在{}ms后重试第{}次", delayMs, attempt + 1);

                    try
                    {
                        Thread.sleep(delayMs);
                    }
                    catch (InterruptedException ie)
                    {
                        Thread.currentThread().interrupt();
                        log.error("重试等待被中断");
                        break;
                    }
                }
            }
            catch (Exception e)
            {
                log.error("LLM调用发生未预期异常(第{}次): {}", attempt, e.getMessage(), e);
                break;
            }
        }

        customerAiProgressTracker.update(customer.getId(), "llm", 72, "大模型分析未成功，正在切换规则引擎继续分析...");
        log.error("LLM分析最终失败: customerId={}, 已尝试{}次，将回退到规则引擎",
                customer.getId(), maxRetries);
        return null;
    }

    /**
     * 构建用户提示词
     */
    private String buildPrompt(CustomerInfo customer, List<CustomerFollowRecord> follows)
    {
        log.info("=== buildPrompt开始 === customerId={}, followsCount={}", customer.getId(), follows.size());

        // 构建跟进记录文本
        StringBuilder followText = new StringBuilder();
        if (follows.isEmpty())
        {
            followText.append("（暂无跟进记录）");
        }
        else
        {
            for (int i = 0; i < follows.size(); i++)
            {
                CustomerFollowRecord f = follows.get(i);
                String typeText = resolveFollowType(f.getFollowType());
                String time = f.getFollowTime() != null ? DateUtils.parseDateToStr("yyyy-MM-dd", f.getFollowTime()) : "未知";
                followText.append(String.format("[%d] %s | %s | %s\n",
                        i, time, typeText, safe(f.getFollowContent())));
                // 如果有客情概览也拼上
                if (f.getCustomerSituation() != null && !f.getCustomerSituation().trim().isEmpty())
                {
                    followText.append("    客情: ").append(f.getCustomerSituation().trim()).append("\n");
                }
            }
        }

        String statusText;
        try {
            statusText = resolveStatus(customer.getCustomerStatus());
        } catch (Exception e) {
            log.warn("解析客户状态失败: customerId={}, error={}", customer.getId(), e.getMessage());
            statusText = "未知";
        }

        return String.format(USER_PROMPT_TEMPLATE,
                safe(customer.getCustomerName()),
                safe(customer.getContactPerson()), safe(customer.getContactPhone()),
                safe(customer.getIndustryType()), safe(customer.getMainProducts()),
                statusText, safe(customer.getIntention()),
                customer.getOutputValue() != null ? customer.getOutputValue().toString() : "未知",
                customer.getTaxRevenue() != null ? customer.getTaxRevenue().toString() : "未知",
                customer.getRequiredArea() != null ? customer.getRequiredArea().toString() : "未知",
                safe(customer.getSiteNature()),
                safe(customer.getRegion()), safe(customer.getCompanyAddress()),
                safe(customer.getPainPoints()),
                "暂无", // 成交阻力字段暂未使用
                safe(customer.getCustomerSituation()),
                follows.size(),
                followText.toString()
        );
    }

    /**
     * 调用LLM API（增强版：详细错误分类）
     */
    private String callLlmApi(String userPrompt, String scenario) throws LlmException
    {
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", aiLlmConfig.getModel());
        requestBody.put("temperature", aiLlmConfig.getTemperature());
        requestBody.put("max_tokens", aiLlmConfig.getMaxTokens());

        JSONArray messages = new JSONArray();

        JSONObject systemMsg = new JSONObject();
        systemMsg.put("role", "system");
        systemMsg.put("content", SYSTEM_PROMPT);
        messages.add(systemMsg);

        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", userPrompt);
        messages.add(userMsg);

        requestBody.put("messages", messages);
        applyThinkingOptions(requestBody, scenario, userPrompt);

        // 支持JSON模式的供应商
        if ("tongyi".equals(aiLlmConfig.getProvider()) || "openai".equals(aiLlmConfig.getProvider())
                || "deepseek".equals(aiLlmConfig.getProvider()))
        {
            JSONObject responseFormat = new JSONObject();
            responseFormat.put("type", "json_object");
            requestBody.put("response_format", responseFormat);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(aiLlmConfig.getApiUrl()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + aiLlmConfig.getApiKey())
                .timeout(Duration.ofSeconds(aiLlmConfig.getTimeout()))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody.toJSONString()))
                .build();

        HttpResponse<String> response;
        try
        {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        }
        catch (java.net.http.HttpTimeoutException e)
        {
            throw new LlmException(LlmErrorType.TIMEOUT, "请求超时: " + e.getMessage(), e);
        }
        catch (java.net.ConnectException | java.net.UnknownHostException e)
        {
            throw new LlmException(LlmErrorType.NETWORK_ERROR, "网络连接失败: " + e.getMessage(), e);
        }
        catch (Exception e)
        {
            throw new LlmException(LlmErrorType.NETWORK_ERROR, "HTTP请求失败: " + e.getMessage(), e);
        }

        int statusCode = response.statusCode();
        String responseBody = response.body();

        if (statusCode == 200)
        {
            log.debug("LLM API响应成功: {}",
                    responseBody != null && responseBody.length() > 1000
                    ? responseBody.substring(0, 1000) + "..." : responseBody);
        }
        else if (statusCode == 401 || statusCode == 403)
        {
            throw new LlmException(LlmErrorType.AUTH_ERROR, statusCode, responseBody);
        }
        else if (statusCode == 429)
        {
            throw new LlmException(LlmErrorType.RATE_LIMIT, statusCode, responseBody);
        }
        else if (statusCode >= 500)
        {
            throw new LlmException(LlmErrorType.SERVER_ERROR, statusCode, responseBody);
        }
        else
        {
            throw new LlmException(LlmErrorType.CONFIG_ERROR, statusCode, responseBody);
        }

        JSONObject respJson;
        try
        {
            respJson = JSON.parseObject(responseBody);
        }
        catch (Exception e)
        {
            log.error("JSON解析失败，原始响应: {}",
                    responseBody != null && responseBody.length() > 500
                    ? responseBody.substring(0, 500) + "..." : responseBody);
            throw new LlmException(LlmErrorType.PARSE_ERROR, "响应JSON解析失败: " + e.getMessage(), e);
        }

        if (respJson == null)
        {
            throw new LlmException(LlmErrorType.PARSE_ERROR, "JSON.parseObject返回null", null);
        }

        JSONArray choices = respJson.getJSONArray("choices");
        if (choices == null || choices.isEmpty())
        {
            log.error("LLM响应中无choices字段, 完整响应: {}", responseBody);
            throw new LlmException(LlmErrorType.PARSE_ERROR, "响应中无choices字段", null);
        }

        JSONObject firstChoice = choices.getJSONObject(0);
        if (firstChoice == null)
        {
            throw new LlmException(LlmErrorType.PARSE_ERROR, "choices[0]为空", null);
        }

        JSONObject message = firstChoice.getJSONObject("message");
        if (message == null)
        {
            throw new LlmException(LlmErrorType.PARSE_ERROR, "message字段为空", null);
        }

        String content = message.getString("content");
        if (content == null || content.trim().isEmpty())
        {
            throw new LlmException(LlmErrorType.PARSE_ERROR, "content字段为空", null);
        }

        return content;
    }

    private void applyThinkingOptions(JSONObject requestBody, String scenario, String sourceText)
    {
        if (requestBody == null || aiLlmConfig == null || !aiLlmConfig.supportsThinking())
        {
            return;
        }
        boolean enabled = aiLlmConfig.shouldUseThinking(scenario, null, sourceText);
        JSONObject thinking = new JSONObject();
        thinking.put("type", enabled ? "enabled" : "disabled");
        requestBody.put("thinking", thinking);
        if (enabled)
        {
            requestBody.remove("temperature");
            requestBody.put("reasoning_effort", aiLlmConfig.resolveReasoningEffort(scenario, null, null, sourceText));
        }
    }

    /**
     * 解析LLM返回的JSON文本（增强版：详细错误日志）
     */
    private CustomerAiAnalysis parseLlmResponse(String responseText)
    {
        if (responseText == null || responseText.trim().isEmpty())
        {
            log.error("LLM响应文本为空");
            return null;
        }

        try
        {
            String cleaned = responseText.trim();

            // 去除markdown代码块标记
            if (cleaned.startsWith("```json")) cleaned = cleaned.substring(7);
            else if (cleaned.startsWith("```")) cleaned = cleaned.substring(3);
            if (cleaned.endsWith("```")) cleaned = cleaned.substring(0, cleaned.length() - 3);
            cleaned = cleaned.trim();

            // 提取JSON对象
            int start = cleaned.indexOf('{');
            int end = cleaned.lastIndexOf('}');
            if (start < 0 || end <= start)
            {
                log.error("响应中未找到有效JSON对象, 原始文本: {}",
                        responseText.length() > 300 ? responseText.substring(0, 300) + "..." : responseText);
                return null;
            }

            cleaned = cleaned.substring(start, end + 1);

            JSONObject json = JSON.parseObject(cleaned);
            if (json == null)
            {
                log.error("JSON.parseObject返回null, 清理后文本: {}",
                        cleaned.length() > 300 ? cleaned.substring(0, 300) + "..." : cleaned);
                return null;
            }

            CustomerAiAnalysis result = new CustomerAiAnalysis();

            // 评分和等级（必填字段）
            if (!json.containsKey("ai_score"))
            {
                log.error("响应JSON缺少ai_score字段: {}", json.toJSONString());
                return null;
            }

            int score = json.getIntValue("ai_score");
            result.setAiScore(Math.max(0, Math.min(100, score)));
            result.setAiLevel(normalizeLevel(json.getString("ai_level"), result.getAiScore()));
            result.setLevelReason(json.getString("level_reason"));

            // 风险
            result.setRiskLevel(normalizeRisk(json.getString("risk_level")));
            result.setRiskReason(json.getString("risk_reason"));

            // 标签
            JSONArray tagsArr = json.getJSONArray("tags");
            result.setTags(tagsArr != null ? tagsArr.toJSONString() : "[]");

            // 建议
            result.setSuggestion(json.getString("suggestion"));

            // 产业链
            result.setIndustryChain(json.getString("industry_chain"));

            // 跟进分析
            JSONArray followArr = json.getJSONArray("follow_analyses");
            result.setFollowAnalyses(followArr != null ? followArr.toJSONString() : "[]");

            log.debug("LLM响应解析成功: score={}, level={}, followAnalyses数量={}",
                    result.getAiScore(), result.getAiLevel(),
                    followArr != null ? followArr.size() : 0);

            return result;
        }
        catch (Exception e)
        {
            log.error("解析LLM客户分析响应失败: {}, 原始响应: {}",
                    e.getMessage(),
                    responseText.length() > 500 ? responseText.substring(0, 500) + "..." : responseText,
                    e);
            return null;
        }
    }

    // ==================== 跟进记录LLM分析 ====================

    /** 跟进记录分析专属提示词 */
    private static final String FOLLOW_ANALYSIS_PROMPT = """
            你是资深B2B销售分析师，请分析以下客户跟进记录，返回JSON格式结果。

            === 客户背景 ===
            企业名称: %s
            客户状态: %s
            意向等级: %s

            === 跟进记录 ===
            时间: %s
            方式: %s
            内容: %s
            客情: %s

            请严格按以下JSON格式返回（不要包含markdown代码块）：
            {
              "score": 0到100的意向评分,
              "stage": "当前阶段(初次接触/需求确认/方案报价/商务谈判/签约成交/售后维护)",
              "emotion": "客户情绪(积极/中性/消极)",
              "key_info": [{"label": "标签", "value": "值"}],
              "next_action": {"action": "具体下一步行动", "deadline": "建议截止日期YYYY-MM-DD", "priority": "high或medium或low"},
              "suggestion": "针对该次跟进的建议，1-2句话"
            }
            """;

    /**
     * 使用LLM分析单条跟进记录
     */
    private JSONObject analyzeFollowByLlmForCustomer(CustomerFollowRecord follow, CustomerInfo customer)
    {
        if (aiLlmConfig == null || !aiLlmConfig.isAvailable())
        {
            return null;
        }

        String statusText = resolveStatus(customer.getCustomerStatus());
        String typeText = resolveFollowType(follow.getFollowType());
        String timeText = follow.getFollowTime() != null
            ? DateUtils.parseDateToStr("yyyy-MM-dd", follow.getFollowTime()) : "未知";

        String prompt = String.format(FOLLOW_ANALYSIS_PROMPT,
                safe(customer.getCustomerName()),
                statusText,
                safe(customer.getIntention()),
                timeText,
                typeText,
                safe(follow.getFollowContent()),
                safe(follow.getCustomerSituation())
        );

        try
        {
            String response = callLlmApi(prompt, "follow_analysis");

            String cleaned = response.trim();
            if (cleaned.startsWith("```json")) cleaned = cleaned.substring(7);
            else if (cleaned.startsWith("```")) cleaned = cleaned.substring(3);
            if (cleaned.endsWith("```")) cleaned = cleaned.substring(0, cleaned.length() - 3);
            cleaned = cleaned.trim();

            int start = cleaned.indexOf('{');
            int end = cleaned.lastIndexOf('}');
            if (start >= 0 && end > start)
            {
                cleaned = cleaned.substring(start, end + 1);
            }

            JSONObject json = JSON.parseObject(cleaned);
            if (json != null && json.containsKey("score"))
            {
                log.debug("LLM跟进分析成功: followId={}, score={}", follow.getId(), json.getIntValue("score"));
                return json;
            }

            log.warn("LLM跟进分析响应格式错误: {}", cleaned.length() > 200 ? cleaned.substring(0, 200) + "..." : cleaned);
        }
        catch (Exception e)
        {
            log.warn("LLM跟进分析失败: followId={}, error={}", follow.getId(), e.getMessage());
        }

        return null;
    }

    // ==================== 规则引擎分析 ====================

    /**
     * 基于规则引擎的客户评分分析（LLM不可用时回退方案）
     */
    private CustomerAiAnalysis analyzeByRules(CustomerInfo customer, List<CustomerFollowRecord> follows)
    {
        customerAiProgressTracker.update(customer.getId(), "llm", 74, "正在使用规则引擎补充等级分析...");
        log.info("使用规则引擎分析客户[{}]: {}", customer.getId(), customer.getCustomerName());

        CustomerAiAnalysis result = new CustomerAiAnalysis();
        result.setFromLlm(false);

        int totalScore = 0;
        List<String> tags = new ArrayList<>();
        List<String> riskReasons = new ArrayList<>();

        // ===== 维度1: 跟进频率 (30分) =====
        long recentFollows = countRecentFollows(follows, 30);
        int freqScore;
        if (recentFollows >= 3) { freqScore = 30; tags.add("跟进积极"); }
        else if (recentFollows >= 2) { freqScore = 24; }
        else if (recentFollows >= 1) { freqScore = 12; }
        else { freqScore = 0; tags.add("跟进不足"); riskReasons.add("近30天无跟进记录"); }
        totalScore += freqScore;

        // ===== 维度2: 跟进方式多样性 (10分) =====
        Set<Integer> followTypes = new HashSet<>();
        for (CustomerFollowRecord f : follows)
        {
            if (f.getFollowType() != null) followTypes.add(f.getFollowType());
        }
        int diversityScore;
        if (followTypes.size() >= 3) { diversityScore = 10; tags.add("多渠道触达"); }
        else if (followTypes.size() >= 2) { diversityScore = 7; }
        else if (followTypes.size() >= 1) { diversityScore = 3; }
        else { diversityScore = 0; }
        totalScore += diversityScore;

        // ===== 维度3: 数据完整度 (20分) =====
        int completeness = 0;
        if (notEmpty(customer.getIndustryType())) completeness++;
        if (notEmpty(customer.getMainProducts())) completeness++;
        if (customer.getOutputValue() != null) completeness++;
        if (customer.getTaxRevenue() != null) completeness++;
        if (customer.getRequiredArea() != null) completeness++;
        if (notEmpty(customer.getSiteNature())) completeness++;
        if (notEmpty(customer.getPainPoints())) completeness++;
        int dataScore = Math.min(20, completeness * 3); // 最多20分（~7个字段满分）
        if (dataScore >= 15) tags.add("资料完善");
        totalScore += dataScore;

        // ===== 维度4: 时效性 (20分) =====
        int recencyScore = 0;
        long daysSinceLastFollow = getDaysSinceLastFollow(customer, follows);
        if (daysSinceLastFollow <= 3) { recencyScore = 20; }
        else if (daysSinceLastFollow <= 7) { recencyScore = 16; }
        else if (daysSinceLastFollow <= 14) { recencyScore = 10; }
        else if (daysSinceLastFollow <= 30) { recencyScore = 5; riskReasons.add("超过14天未跟进"); }
        else { recencyScore = 0; riskReasons.add("超过30天未跟进"); }
        totalScore += recencyScore;

        // ===== 维度5: 客户状态 (10分) =====
        int statusScore = 0;
        Integer status = customer.getCustomerStatus();
        if (status != null)
        {
            if (status == 2) { statusScore = 10; tags.add("已成交客户"); }
            else if (status == 1)
            {
                // 意向客户：超30天无跟进则衰减为0
                if (daysSinceLastFollow <= 30)
                {
                    statusScore = 7;
                    tags.add("意向客户");
                }
                else
                {
                    statusScore = 0;
                    tags.add("意向衰减");
                    riskReasons.add("意向客户超30天未跟进");
                }
            }
            else { statusScore = 3; }
        }
        totalScore += statusScore;

        // ===== 维度6: 产值指标 (5分) =====
        int outputScore = 0;
        if (customer.getOutputValue() != null)
        {
            double output = customer.getOutputValue().doubleValue();
            if (output >= 5000) { outputScore = 5; tags.add("大型企业"); }
            else if (output >= 1000) { outputScore = 4; tags.add("中型企业"); }
            else if (output >= 500) { outputScore = 3; }
            else { outputScore = 1; }
        }
        totalScore += outputScore;

        // ===== 汇总 =====
        totalScore = Math.max(0, Math.min(100, totalScore));
        result.setAiScore(totalScore);

        // 等级映射
        String level;
        if (totalScore >= 80) level = "A";
        else if (totalScore >= 60) level = "B";
        else if (totalScore >= 40) level = "C";
        else level = "D";
        result.setAiLevel(level);
        result.setLevelReason(buildLevelReason(level, freqScore, dataScore, statusScore, outputScore));

        // 风险评估
        String riskLevel;
        if (daysSinceLastFollow > 30 || (status != null && status == 2 && daysSinceLastFollow > 60))
        {
            riskLevel = "high";
        }
        else if (daysSinceLastFollow > 14)
        {
            riskLevel = "medium";
        }
        else
        {
            riskLevel = "low";
        }
        result.setRiskLevel(riskLevel);
        result.setRiskReason(riskReasons.isEmpty() ? "跟进节奏正常，暂无明显风险" : String.join("；", riskReasons));

        // 标签（最多5个）
        if (tags.size() > 5) tags = tags.subList(0, 5);
        result.setTags(JSON.toJSONString(tags));

        // 建议
        result.setSuggestion(buildSuggestion(customer, daysSinceLastFollow, level, riskLevel));

        // 产业链
        result.setIndustryChain(buildIndustryChain(customer));

        // 跟进分析（优先LLM，失败回退到规则引擎）
        JSONArray followAnalyses = new JSONArray();
        for (int i = 0; i < Math.min(follows.size(), 10); i++)
        {
            CustomerFollowRecord f = follows.get(i);
            JSONObject fa = analyzeFollowByLlmForCustomer(f, customer);

            if (fa == null)
            {
                fa = buildRuleFollowAnalysis(f, i, customer);
            }
            else
            {
                fa.put("follow_index", i);
            }

            followAnalyses.add(fa);
        }
        result.setFollowAnalyses(followAnalyses.toJSONString());

        // 暂存各维度得分，供 doAnalyze 写入历史记录用
        Map<String, Integer> scores = new HashMap<>();
        scores.put("freq", freqScore);
        scores.put("diversity", diversityScore);
        scores.put("data", dataScore);
        scores.put("recency", recencyScore);
        scores.put("status", statusScore);
        scores.put("output", outputScore);
        result.getParams().put("dimensionScores", scores);

        customerAiProgressTracker.update(customer.getId(), "result", 84, "规则分析完成，正在整理综合结论...");
        return result;
    }

    // ==================== 独立跟进记录分析 ====================

    @Override
    public List<JSONObject> analyzeFollowRecords(Long customerId)
    {
        return analyzeFollowRecords(customerId, false);
    }

    private List<JSONObject> analyzeFollowRecords(Long customerId, boolean force)
    {
        CustomerInfo customer = customerInfoMapper.selectCustomerInfoById(customerId);
        if (customer == null) throw new ServiceException("客户不存在");

        CustomerFollowRecord query = new CustomerFollowRecord();
        query.setCustomerId(customerId);
        List<CustomerFollowRecord> follows = followRecordMapper.selectCustomerFollowRecordList(query);
        if (follows == null || follows.isEmpty())
        {
            return new ArrayList<>();
        }

        List<Long> followIds = new ArrayList<>();
        for (CustomerFollowRecord f : follows) followIds.add(f.getId());

        // 批量查询已有的分析结果
        List<CustomerFollowAiAnalysis> existingAnalyses = followAiAnalysisMapper.selectByFollowIds(followIds);
        Map<Long, CustomerFollowAiAnalysis> analysisMap = new HashMap<>();
        for (CustomerFollowAiAnalysis a : existingAnalyses) analysisMap.put(a.getFollowId(), a);

        List<JSONObject> results = new ArrayList<>();
        for (CustomerFollowRecord f : follows)
        {
            CustomerFollowAiAnalysis analysis = copyAudioAnalysisIfSyncedFromCall(f.getId());
            if (analysis == null)
            {
                analysis = analysisMap.get(f.getId());
            }

            // 日常刷新时强制重算普通跟进记录；同步自通话的记录优先复用通话AI分析。
            if (analysis == null || (force && audioAnalysisMapper.selectAudioAnalysisRecordByFollowId(f.getId()) == null)
                    || !Boolean.TRUE.equals(analysis.getFromLlm()))
            {
                analysis = analyzeFollowByLlm(f, customer);
            }

            JSONObject result = new JSONObject();
            result.put("followId", f.getId());
            result.put("score", analysis.getScore());
            result.put("stage", analysis.getStage());
            result.put("emotion", analysis.getEmotion());
            result.put("key_info", analysis.getKeyInfo());
            result.put("next_action", analysis.getNextAction());
            result.put("suggestion", analysis.getSuggestion());
            results.add(result);
        }
        return results;
    }

    private CustomerFollowAiAnalysis copyAudioAnalysisIfSyncedFromCall(Long followId)
    {
        AudioAnalysisRecord audioRecord = audioAnalysisMapper.selectAudioAnalysisRecordByFollowId(followId);
        if (audioRecord == null)
        {
            return null;
        }
        CustomerFollowAiAnalysis analysis = FollowAiAnalysisCopyUtils.fromAudioAnalysis(followId, audioRecord.getAiAnalysis());
        if (analysis == null)
        {
            return null;
        }
        CustomerFollowAiAnalysis existing = followAiAnalysisMapper.selectByFollowId(followId);
        if (existing != null)
        {
            followAiAnalysisMapper.updateByFollowId(analysis);
        }
        else
        {
            followAiAnalysisMapper.insertAnalysis(analysis);
        }
        return analysis;
    }

    private CustomerFollowAiAnalysis analyzeFollowByLlm(CustomerFollowRecord follow, CustomerInfo customer)
    {
        if (aiLlmConfig == null || !aiLlmConfig.isAvailable())
        {
            return saveFollowAnalysis(analyzeFollowByRules(follow, customer));
        }

        try
        {
            String prompt = buildFollowPrompt(follow, customer);
            String response = callLlmApi(prompt, "follow_analysis");
            return parseFollowLlmResponse(response, follow.getId());
        }
        catch (Exception e)
        {
            log.error("LLM分析跟进记录失败: followId={}, {}", follow.getId(), e.getMessage());
            return saveFollowAnalysis(analyzeFollowByRules(follow, customer));
        }
    }

    private String buildFollowPrompt(CustomerFollowRecord follow, CustomerInfo customer)
    {
        return String.format("""
            分析以下跟进记录，返回JSON格式：

            客户信息：
            - 公司：%s
            - 状态：%s

            跟进记录：
            - 时间：%s
            - 方式：%s
            - 内容：%s

            返回格式：
            {
              "score": 评分(0-100),
              "stage": "客户阶段",
              "emotion": "情绪",
              "key_info": "关键信息",
              "next_action": "下一步行动",
              "suggestion": "建议"
            }
            """,
            safe(customer.getCustomerName()),
            customer.getCustomerStatus(),
            follow.getFollowTime(),
            getFollowTypeName(follow.getFollowType()),
            safe(follow.getFollowContent())
        );
    }

    private CustomerFollowAiAnalysis parseFollowLlmResponse(String response, Long followId)
    {
        JSONObject json = JSON.parseObject(response);
        CustomerFollowAiAnalysis analysis = new CustomerFollowAiAnalysis();
        analysis.setFollowId(followId);
        analysis.setScore(json.getInteger("score"));
        analysis.setStage(json.getString("stage"));
        analysis.setEmotion(json.getString("emotion"));
        analysis.setKeyInfo(json.getString("key_info"));
        analysis.setNextAction(json.getString("next_action"));
        analysis.setSuggestion(json.getString("suggestion"));
        analysis.setFromLlm(true);
        analysis.setAnalyzedAt(new Date());

        // 保存到数据库
        CustomerFollowAiAnalysis existing = followAiAnalysisMapper.selectByFollowId(followId);
        if (existing != null) followAiAnalysisMapper.updateByFollowId(analysis);
        else followAiAnalysisMapper.insertAnalysis(analysis);

        return analysis;
    }

    private CustomerFollowAiAnalysis analyzeFollowByRules(CustomerFollowRecord follow, CustomerInfo customer)
    {
        CustomerFollowAiAnalysis analysis = new CustomerFollowAiAnalysis();
        analysis.setFollowId(follow.getId());
        analysis.setScore(computeFollowScore(follow, customer));
        analysis.setStage(inferStage(customer, follow));
        analysis.setEmotion(inferEmotion(follow));
        analysis.setKeyInfo(extractKeyInfo(follow, customer).toJSONString());
        analysis.setNextAction(buildNextAction(follow, customer).toJSONString());
        analysis.setSuggestion(buildFollowSuggestion(follow, customer));
        analysis.setFromLlm(false);
        analysis.setAnalyzedAt(new Date());
        return analysis;
    }

    private CustomerFollowAiAnalysis saveFollowAnalysis(CustomerFollowAiAnalysis analysis)
    {
        if (analysis == null || analysis.getFollowId() == null)
        {
            return analysis;
        }
        CustomerFollowAiAnalysis existing = followAiAnalysisMapper.selectByFollowId(analysis.getFollowId());
        if (existing != null)
        {
            followAiAnalysisMapper.updateByFollowId(analysis);
        }
        else
        {
            followAiAnalysisMapper.insertAnalysis(analysis);
        }
        return analysis;
    }

    private String getFollowTypeName(Integer type)
    {
        if (type == null) return "未知";
        switch (type) {
            case 1: return "电话";
            case 2: return "微信";
            case 3: return "邮件";
            case 4: return "上门";
            default: return "其他";
        }
    }

    /**
     * 为单条跟进记录独立计算意向评分
     */
    private int computeFollowScore(CustomerFollowRecord follow, CustomerInfo customer)
    {
        int score = 35; // 基准分（从50降至35）
        String content = safe(follow.getFollowContent());
        String emotion = inferEmotion(follow);

        // 情绪维度
        if ("积极".equals(emotion)) score += 20;
        else if ("消极".equals(emotion)) score -= 15;
        else if ("弱消极".equals(emotion)) score -= 8;

        // 跟进方式维度（上门 > 电话 > 微信/邮件）
        if (follow.getFollowType() != null)
        {
            switch (follow.getFollowType())
            {
                case 4: score += 15; break;
                case 1: score += 10; break;
                case 2: case 3: score += 5; break;
            }
        }

        // 阶段维度
        String stage = inferStage(customer, follow);
        if ("签约成交".equals(stage)) score += 15;
        else if ("商务谈判".equals(stage)) score += 10;
        else if ("方案报价".equals(stage)) score += 8;
        else if ("需求确认".equals(stage)) score += 5;

        // 内容丰富度
        if (content.length() > 100) score += 5;
        if (content.length() > 200) score += 5;

        return Math.max(10, Math.min(100, score));
    }

    // ==================== 等级历史与变化因子 ====================

    @Override
    public List<CustomerAiLevelHistory> getLevelHistory(Long customerId)
    {
        return levelHistoryMapper.selectByCustomerId(customerId);
    }

    @Override
    public void updateAllLevelDays()
    {
        refreshWeeklyLevelAnalyses();
    }

    @Override
    public void refreshDailyAnalyses()
    {
        refreshWeeklyLevelAnalyses();
    }

    @Override
    public void refreshWeeklyLevelAnalyses()
    {
        List<Long> customerIds = aiAnalysisMapper.selectScheduledRefreshCustomerIds(
                SCHEDULED_LEVEL_ANALYSIS_LIMIT,
                HIGH_PRIORITY_ANALYSIS_INTERVAL_DAYS,
                ACTIVE_ANALYSIS_INTERVAL_DAYS,
                NORMAL_ANALYSIS_INTERVAL_DAYS,
                SILENT_ANALYSIS_INTERVAL_DAYS);
        if (customerIds == null || customerIds.isEmpty())
        {
            log.info("Scheduled customer AI level refresh completed: no due customers");
            return;
        }
        log.info("Starting scheduled customer AI level refresh: dueCustomers={}, batchLimit={}, intervals={}/{}/{}/{} days",
                customerIds.size(), SCHEDULED_LEVEL_ANALYSIS_LIMIT,
                HIGH_PRIORITY_ANALYSIS_INTERVAL_DAYS, ACTIVE_ANALYSIS_INTERVAL_DAYS,
                NORMAL_ANALYSIS_INTERVAL_DAYS, SILENT_ANALYSIS_INTERVAL_DAYS);

        int customerUpdated = 0;
        int failed = 0;
        for (Long customerId : customerIds)
        {
            if (customerId == null)
            {
                continue;
            }
            try
            {
                reAnalyze(customerId);
                customerUpdated++;
            }
            catch (Exception e)
            {
                failed++;
                log.error("Scheduled customer AI level refresh failed: customerId={}, error={}", customerId, e.getMessage(), e);
            }
        }

        log.info("Scheduled customer AI level refresh completed: analyzed={}, failed={}, dueCustomers={}, batchLimit={}",
                customerUpdated, failed, customerIds.size(), SCHEDULED_LEVEL_ANALYSIS_LIMIT);
    }

    private int refreshAudioAnalyses(Long customerId)
    {
        AudioAnalysisRecord query = new AudioAnalysisRecord();
        query.setCustomerId(customerId);
        List<AudioAnalysisRecord> records = audioAnalysisMapper.selectAudioAnalysisRecordList(query);
        if (records == null || records.isEmpty())
        {
            return 0;
        }

        int updated = 0;
        for (AudioAnalysisRecord record : records)
        {
            if (record == null || record.getId() == null)
            {
                continue;
            }
            String content = firstNotBlank(record.getTranscriptText(), record.getSummary());
            if (isBlank(content))
            {
                continue;
            }
            try
            {
                JSONObject analysis = analyzeCallContent(customerId, content);
                if (analysis == null || analysis.isEmpty())
                {
                    continue;
                }
                AudioAnalysisRecord update = new AudioAnalysisRecord();
                update.setId(record.getId());
                update.setAiAnalysis(analysis.toJSONString());
                update.setStatus("completed");
                update.setProgress(100);
                audioAnalysisMapper.updateAudioAnalysisRecord(update);
                if (Boolean.TRUE.equals(record.getSyncedToFollow()) && record.getSyncedFollowId() != null)
                {
                    AudioAnalysisRecord refreshed = audioAnalysisMapper.selectAudioAnalysisRecordById(record.getId());
                    copyAudioAiAnalysisToFollow(refreshed != null ? refreshed : update, record.getSyncedFollowId());
                }
                updated++;
            }
            catch (Exception e)
            {
                log.warn("每日通话AI分析刷新失败: audioId={}, customerId={}, error={}",
                        record.getId(), customerId, e.getMessage());
            }
        }
        return updated;
    }

    private void copyAudioAiAnalysisToFollow(AudioAnalysisRecord record, Long followId)
    {
        if (record == null || followId == null)
        {
            return;
        }
        CustomerFollowAiAnalysis analysis = FollowAiAnalysisCopyUtils.fromAudioAnalysis(followId, record.getAiAnalysis());
        if (analysis == null)
        {
            return;
        }
        CustomerFollowAiAnalysis existing = followAiAnalysisMapper.selectByFollowId(followId);
        if (existing != null)
        {
            followAiAnalysisMapper.updateByFollowId(analysis);
        }
        else
        {
            followAiAnalysisMapper.insertAnalysis(analysis);
        }
    }


    /**
     * 保存等级历史快照（每天一条记录，等级变化时更新）
     */
    private String buildProgressCompleteMessage(CustomerAiAnalysis result)
    {
        if (result == null)
        {
            return "AI等级分析已完成";
        }
        return Boolean.TRUE.equals(result.getFromLlm())
                ? "AI等级分析已完成（大模型）"
                : "AI等级分析已完成（规则引擎）";
    }

    @SuppressWarnings("unchecked")
    private void saveLevelHistory(CustomerAiAnalysis result)
    {
        // 1. 查询今天是否已有记录
        CustomerAiLevelHistory todayRecord = levelHistoryMapper.selectTodayByCustomerId(result.getCustomerId());

        if (todayRecord != null)
        {
            todayRecord.setAiLevel(result.getAiLevel());
            todayRecord.setDaysInLevel(result.getCurrentLevelDays());
            todayRecord.setAiScore(result.getAiScore());
            todayRecord.setFromLlm(result.getFromLlm());
            todayRecord.setAnalyzedAt(result.getAnalyzedAt() != null ? result.getAnalyzedAt() : new Date());

            // 更新维度分数
            updateDimensionScores(todayRecord, result);

            levelHistoryMapper.updateHistory(todayRecord);
            log.info("更新今日等级记录: customerId={}, 等级={}, daysInLevel={}, 数据源={}",
                    result.getCustomerId(), result.getAiLevel(), result.getCurrentLevelDays(),
                    Boolean.TRUE.equals(result.getFromLlm()) ? "LLM" : "规则引擎");
            return;
        }

        // 2. 今天无记录，检查最新记录
        CustomerAiLevelHistory prevHistory = levelHistoryMapper.selectLatestByCustomerId(result.getCustomerId());

        // 3. 今天无快照时插入本次分析快照；即使等级未变，也要刷新当前等级天数与轨迹日期
        if (prevHistory == null || !isSameDay(prevHistory.getAnalyzedAt(), result.getAnalyzedAt()))
        {
            CustomerAiLevelHistory history = new CustomerAiLevelHistory();
            history.setCustomerId(result.getCustomerId());
            history.setAiLevel(result.getAiLevel());
            history.setDaysInLevel(result.getCurrentLevelDays());
            history.setAiScore(result.getAiScore());
            history.setFromLlm(result.getFromLlm());
            history.setAnalyzedAt(result.getAnalyzedAt() != null ? result.getAnalyzedAt() : new Date());

            // 设置维度分数
            updateDimensionScores(history, result);

            levelHistoryMapper.insertHistory(history);
            log.info("插入新等级记录: customerId={}, level={}, daysInLevel={}",
                    result.getCustomerId(), result.getAiLevel(), result.getCurrentLevelDays());
        }
        else
        {
            log.debug("今日等级记录已存在，跳过插入: customerId={}, level={}",
                    result.getCustomerId(), result.getAiLevel());
        }
    }

    /**
     * 按等级变化轨迹的同一口径计算当前等级持续天数。
     * 本次分析会作为今天的最新快照参与计算，避免重复分析时与轨迹分段显示不一致。
     */
    private int calculateCurrentLevelDays(Long customerId, String aiLevel, Date analyzedAt)
    {
        if (aiLevel == null)
        {
            return 0;
        }

        Date currentDate = analyzedAt != null ? analyzedAt : new Date();
        Date startDate = currentDate;
        List<CustomerAiLevelHistory> histories = levelHistoryMapper.selectByCustomerId(customerId);
        if (histories != null)
        {
            for (CustomerAiLevelHistory history : histories)
            {
                if (history == null || history.getAnalyzedAt() == null || isSameDay(history.getAnalyzedAt(), currentDate))
                {
                    continue;
                }
                if (!aiLevel.equals(history.getAiLevel()))
                {
                    break;
                }
                startDate = history.getAnalyzedAt();
            }
        }

        return daysBetweenInclusive(startDate, currentDate);
    }

    /**
     * 读取缓存时按等级变化轨迹的最新分段修正当前等级天数，避免缓存字段与轨迹展示不一致。
     */
    private void normalizeCurrentLevelDays(CustomerAiAnalysis analysis, Long customerId)
    {
        if (analysis == null || analysis.getAiLevel() == null || customerId == null)
        {
            return;
        }
        CustomerAiLevelHistory latest = levelHistoryMapper.selectLatestByCustomerId(customerId);
        if (latest == null || latest.getAnalyzedAt() == null || !analysis.getAiLevel().equals(latest.getAiLevel()))
        {
            return;
        }
        analysis.setCurrentLevelDays(calculateCurrentLevelDays(customerId, analysis.getAiLevel(), latest.getAnalyzedAt()));
    }

    private int daysBetweenInclusive(Date startDate, Date endDate)
    {
        if (startDate == null || endDate == null)
        {
            return 0;
        }
        long startDay = DateUtils.truncate(startDate, Calendar.DATE).getTime() / (1000 * 60 * 60 * 24);
        long endDay = DateUtils.truncate(endDate, Calendar.DATE).getTime() / (1000 * 60 * 60 * 24);
        return (int) Math.max(1, endDay - startDay + 1);
    }

    private boolean isSameDay(Date first, Date second)
    {
        if (first == null || second == null)
        {
            return false;
        }
        return DateUtils.isSameDay(first, second);
    }

    /**
     * 更新维度分数
     */
    @SuppressWarnings("unchecked")
    private void updateDimensionScores(CustomerAiLevelHistory history, CustomerAiAnalysis result)
    {
        Object dimObj = result.getParams().get("dimensionScores");
        if (dimObj instanceof Map)
        {
            Map<String, Integer> dim = (Map<String, Integer>) dimObj;
            history.setFreqScore(dim.getOrDefault("freq", 0));
            history.setDiversityScore(dim.getOrDefault("diversity", 0));
            history.setDataScore(dim.getOrDefault("data", 0));
            history.setRecencyScore(dim.getOrDefault("recency", 0));
            history.setStatusScore(dim.getOrDefault("status", 0));
            history.setOutputScore(dim.getOrDefault("output", 0));
        }
        else
        {
            // LLM路径：按总分近似拆分
            int total = result.getAiScore() != null ? result.getAiScore() : 0;
            history.setFreqScore((int)(total * 0.25));
            history.setDiversityScore((int)(total * 0.10));
            history.setDataScore((int)(total * 0.20));
            history.setRecencyScore((int)(total * 0.15));
            history.setStatusScore((int)(total * 0.15));
            history.setOutputScore((int)(total * 0.15));
        }
    }

    /**
     * 计算等级变化因子：对比本次与上次各维度分数的变化
     */
    @SuppressWarnings("unchecked")
    private void computeLevelFactors(CustomerAiAnalysis result, Long customerId)
    {
        CustomerAiLevelHistory prev = levelHistoryMapper.selectLatestByCustomerId(customerId);
        if (prev == null)
        {
            // 首次分析，无对比基准
            result.setLevelFactors("[]");
            return;
        }

        // 获取本次维度分数
        int curFreq = 0, curDiv = 0, curData = 0, curRec = 0, curStat = 0, curOut = 0;
        Object dimObj = result.getParams().get("dimensionScores");
        if (dimObj instanceof Map)
        {
            Map<String, Integer> dim = (Map<String, Integer>) dimObj;
            curFreq = dim.getOrDefault("freq", 0);
            curDiv = dim.getOrDefault("diversity", 0);
            curData = dim.getOrDefault("data", 0);
            curRec = dim.getOrDefault("recency", 0);
            curStat = dim.getOrDefault("status", 0);
            curOut = dim.getOrDefault("output", 0);
        }
        else
        {
            // LLM路径近似
            int total = result.getAiScore() != null ? result.getAiScore() : 0;
            curFreq = (int)(total * 0.25);
            curDiv = (int)(total * 0.10);
            curData = (int)(total * 0.20);
            curRec = (int)(total * 0.15);
            curStat = (int)(total * 0.15);
            curOut = (int)(total * 0.15);
        }

        JSONArray factors = new JSONArray();
        addFactor(factors, "跟进频率", curFreq, prev.getFreqScore(), 25, 25);
        addFactor(factors, "跟进多样性", curDiv, prev.getDiversityScore(), 10, 10);
        addFactor(factors, "数据完整度", curData, prev.getDataScore(), 20, 20);
        addFactor(factors, "跟进时效", curRec, prev.getRecencyScore(), 15, 15);
        addFactor(factors, "客户状态", curStat, prev.getStatusScore(), 15, 15);
        addFactor(factors, "产值规模", curOut, prev.getOutputScore(), 15, 15);

        result.setLevelFactors(factors.toJSONString());
    }

    /**
     * 构建单个变化因子
     */
    private void addFactor(JSONArray factors, String name, int current, Integer previous, int maxScore, int weightPct)
    {
        if (previous == null) previous = 0;
        int diff = current - previous;
        if (diff == 0) return; // 无变化不展示

        JSONObject factor = new JSONObject();
        factor.put("name", name);
        factor.put("current", current);
        factor.put("previous", previous);
        factor.put("maxScore", maxScore);

        // 计算影响百分比：变化量/满分
        int impactPct = maxScore > 0 ? (int)Math.round(diff * 100.0 / maxScore) : 0;
        factor.put("impact", (impactPct >= 0 ? "+" : "") + impactPct + "%");
        factor.put("weight", weightPct + "%");
        factor.put("direction", diff > 0 ? "up" : "down");

        factors.add(factor);
    }

    // ==================== 辅助方法 ====================

    private void markStaleIfNeeded(CustomerAiAnalysis cached, Long customerId)
    {
        if (cached.getAnalyzedAt() == null)
        {
            cached.setStale(true);
            return;
        }
        // 查最新跟进时间
        CustomerFollowRecord query = new CustomerFollowRecord();
        query.setCustomerId(customerId);
        List<CustomerFollowRecord> follows = followRecordMapper.selectCustomerFollowRecordList(query);
        if (!follows.isEmpty())
        {
            Date latestFollow = follows.get(0).getFollowTime();
            if (latestFollow != null && latestFollow.after(cached.getAnalyzedAt()))
            {
                cached.setStale(true);
                return;
            }
        }
        cached.setStale(false);
    }

    private long countRecentFollows(List<CustomerFollowRecord> follows, int days)
    {
        Date threshold = DateUtils.addDays(new Date(), -days);
        return follows.stream()
                .filter(f -> f.getFollowTime() != null && f.getFollowTime().after(threshold))
                .count();
    }

    private long getDaysSinceLastFollow(CustomerInfo customer, List<CustomerFollowRecord> follows)
    {
        Date lastFollow = customer.getLastFollowTime();
        if (lastFollow == null && !follows.isEmpty())
        {
            lastFollow = follows.get(0).getFollowTime();
        }
        if (lastFollow == null) return 999;
        long diffMs = new Date().getTime() - lastFollow.getTime();
        return diffMs / (1000 * 60 * 60 * 24);
    }

    private String buildLevelReason(String level, int freqScore, int dataScore, int statusScore, int outputScore)
    {
        List<String> reasons = new ArrayList<>();
        if (freqScore >= 20) reasons.add("跟进频率高");
        else if (freqScore <= 5) reasons.add("跟进频率低");
        if (dataScore >= 15) reasons.add("客户资料完善");
        if (statusScore >= 10) reasons.add("客户状态积极");
        if (outputScore >= 12) reasons.add("企业规模较大");
        if (reasons.isEmpty()) reasons.add("综合评估");
        return level + "级客户，" + String.join("、", reasons);
    }

    private String buildSuggestion(CustomerInfo customer, long daysSinceFollow, String level, String riskLevel)
    {
        StringBuilder sb = new StringBuilder();
        if ("high".equals(riskLevel))
        {
            sb.append("⚠️ 该客户已超过").append(daysSinceFollow).append("天未跟进，建议立即联系确认意向状态。");
        }
        else if ("medium".equals(riskLevel))
        {
            sb.append("建议近一周内安排一次跟进，保持沟通节奏。");
        }

        if ("A".equals(level) || "B".equals(level))
        {
            sb.append("客户价值较高，建议安排现场拜访深入了解需求。");
            if (notEmpty(customer.getPainPoints()))
            {
                sb.append("重点关注客户痛点：").append(customer.getPainPoints()).append("。");
            }
        }
        else if ("C".equals(level))
        {
            sb.append("建议通过电话或微信保持轻度联系，逐步了解客户需求。");
        }
        else
        {
            sb.append("客户意向较低，建议降低跟进频率，有新动态时再重点关注。");
        }
        return sb.toString();
    }

    private String buildIndustryChain(CustomerInfo customer)
    {
        String industry = safe(customer.getIndustryType());
        String products = safe(customer.getMainProducts());
        if (industry.isEmpty() && products.isEmpty())
        {
            return "上游原材料 → 当前企业 → 下游客户";
        }
        return String.format("上游供应商 → %s（%s） → 下游客户/整车厂",
                industry.isEmpty() ? "制造加工" : industry,
                products.isEmpty() ? customer.getCustomerName() : products);
    }

    /**
     * 为单条跟进记录构建完整的规则引擎分析
     */
    private JSONObject buildRuleFollowAnalysis(CustomerFollowRecord follow, int index, CustomerInfo customer)
    {
        JSONObject fa = new JSONObject();
        fa.put("follow_index", index);

        // 评分：基于跟进内容真实评分
        int score = computeFollowScore(follow, customer);
        fa.put("score", score);

        // 阶段推断
        fa.put("stage", inferStage(customer, follow));

        // 客户情绪推断
        fa.put("emotion", inferEmotion(follow));

        // 关键信息提取
        fa.put("key_info", extractKeyInfo(follow, customer));

        // 下一步行动
        fa.put("next_action", buildNextAction(follow, customer));

        // 建议
        fa.put("suggestion", buildFollowSuggestion(follow, customer));

        return fa;
    }

    /**
     * 根据客户状态和跟进内容推断当前阶段
     */
    private String inferStage(CustomerInfo customer, CustomerFollowRecord follow)
    {
        Integer status = customer.getCustomerStatus();
        String content = safe(follow.getFollowContent()).toLowerCase();

        if (status != null && status == 2) return "售后维护";

        // 基于内容关键词推断
        if (content.contains("签约") || content.contains("合同") || content.contains("框架协议")) return "签约成交";
        if (content.contains("报价") || content.contains("方案") || content.contains("报价方案") || content.contains("技术方案")) return "方案报价";
        if (content.contains("谈判") || content.contains("议价") || content.contains("商务条件") || content.contains("价格")) return "商务谈判";
        if (content.contains("需求") || content.contains("考察") || content.contains("参观") || content.contains("了解")) return "需求确认";

        // 基于跟进次序推断
        String intention = safe(customer.getIntention());
        if ("A".equalsIgnoreCase(intention)) return "商务谈判";
        if ("B".equalsIgnoreCase(intention)) return "方案报价";
        if ("C".equalsIgnoreCase(intention)) return "需求确认";

        return "初次接触";
    }

    /**
     * 根据跟进内容推断客户情绪
     */
    private String inferEmotion(CustomerFollowRecord follow)
    {
        String content = safe(follow.getFollowContent());
        // 积极关键词
        if (content.contains("认可") || content.contains("满意") || content.contains("积极") || content.contains("意向")
                || content.contains("合作") || content.contains("增加") || content.contains("希望") || content.contains("感兴趣"))
        {
            return "积极";
        }
        // 消极关键词
        if (content.contains("拒绝") || content.contains("不满") || content.contains("取消") || content.contains("暂缓")
                || content.contains("没兴趣") || content.contains("不考虑") || content.contains("投诉"))
        {
            return "消极";
        }
        // 弱消极关键词（模糊意向）
        if (content.contains("暂时") || content.contains("考虑中") || content.contains("再看看")
                || content.contains("了解一下") || content.contains("再说") || content.contains("不着急"))
        {
            return "弱消极";
        }
        return "中性";
    }

    /**
     * 从跟进内容中提取关键信息标签
     */
    private JSONArray extractKeyInfo(CustomerFollowRecord follow, CustomerInfo customer)
    {
        JSONArray keyInfo = new JSONArray();
        String content = safe(follow.getFollowContent());

        // 提取跟进方式
        String typeText = resolveFollowType(follow.getFollowType());
        addKeyInfo(keyInfo, "跟进方式", typeText);

        // 从客户信息提取需求
        if (notEmpty(customer.getMainProducts())) addKeyInfo(keyInfo, "需求", customer.getMainProducts());

        // 基于内容关键词提取
        if (content.contains("采购") || content.contains("订单")) addKeyInfo(keyInfo, "采购意向", "有");
        if (content.contains("面积") || customer.getRequiredArea() != null)
        {
            String area = customer.getRequiredArea() != null ? customer.getRequiredArea() + "㎡" : "待确认";
            addKeyInfo(keyInfo, "需求面积", area);
        }

        // 提取联系人/决策人
        if (notEmpty(customer.getContactPerson())) addKeyInfo(keyInfo, "联系人", customer.getContactPerson());

        // 跟进时间
        if (follow.getFollowTime() != null)
        {
            addKeyInfo(keyInfo, "跟进时间", DateUtils.parseDateToStr("MM-dd", follow.getFollowTime()));
        }

        return keyInfo;
    }

    private void addKeyInfo(JSONArray arr, String label, String value)
    {
        JSONObject item = new JSONObject();
        item.put("label", label);
        item.put("value", value);
        arr.add(item);
    }

    /**
     * 构建下一步行动建议
     */
    private JSONObject buildNextAction(CustomerFollowRecord follow, CustomerInfo customer)
    {
        JSONObject action = new JSONObject();
        String content = safe(follow.getFollowContent());
        Integer status = customer.getCustomerStatus();

        // 如果跟进记录中有下次跟进时间
        if (follow.getNextFollowTime() != null)
        {
            action.put("deadline", DateUtils.parseDateToStr("yyyy-MM-dd", follow.getNextFollowTime()));
        }
        else
        {
            // 默认7天后
            Date deadline = DateUtils.addDays(follow.getFollowTime() != null ? follow.getFollowTime() : new Date(), 7);
            action.put("deadline", DateUtils.parseDateToStr("yyyy-MM-dd", deadline));
        }

        // 根据阶段推断行动
        if (content.contains("报价") || content.contains("方案"))
        {
            action.put("action", "准备报价方案并跟进反馈");
            action.put("priority", "high");
        }
        else if (content.contains("考察") || content.contains("参观") || content.contains("拜访"))
        {
            action.put("action", "整理考察纪要，跟进客户反馈");
            action.put("priority", "high");
        }
        else if (content.contains("签约") || content.contains("合同"))
        {
            action.put("action", "推进合同签署流程");
            action.put("priority", "high");
        }
        else if (status != null && status == 2)
        {
            action.put("action", "定期回访维护客情关系");
            action.put("priority", "low");
        }
        else
        {
            action.put("action", "安排下次跟进沟通");
            action.put("priority", "medium");
        }

        return action;
    }

    /**
     * 构建单条跟进的AI建议
     */
    private String buildFollowSuggestion(CustomerFollowRecord follow, CustomerInfo customer)
    {
        String content = safe(follow.getFollowContent());
        Integer followType = follow.getFollowType();

        if (content.contains("报价") || content.contains("方案"))
        {
            return "客户已进入报价阶段，建议尽快提供详细方案，同时了解竞争对手报价情况。";
        }
        if (content.contains("考察") || content.contains("参观"))
        {
            return "客户已实地考察，表现出较强意向。建议趁热打铁，及时输出针对性方案。";
        }
        if (content.contains("签约") || content.contains("合同"))
        {
            return "客户接近签约阶段，注意把控合同细节和交付节点。";
        }
        if (followType != null && followType == 4)
        {
            return "现场拜访效果最佳，建议整理会谈要点，及时跟进承诺事项。";
        }
        if (followType != null && followType == 1)
        {
            return "电话沟通已完成，建议通过微信或邮件发送沟通纪要，巩固沟通成果。";
        }
        return "建议保持跟进节奏，持续了解客户需求变化。";
    }

    private String resolveFollowType(Integer type)
    {
        if (type == null) return "其他";
        switch (type)
        {
            case 1: return "电话";
            case 2: return "微信";
            case 3: return "邮件";
            case 4: return "上门拜访";
            default: return "其他";
        }
    }

    private String resolveStatus(Integer status)
    {
        if (status == null) return "未知";
        switch (status)
        {
            case 0: return "潜在客户";
            case 1: return "意向客户";
            case 2: return "成交客户";
            default: return "未知";
        }
    }

    private String normalizeLevel(String level, int score)
    {
        if (level != null && level.length() >= 1)
        {
            String l = level.substring(0, 1).toUpperCase();
            if ("A".equals(l) || "B".equals(l) || "C".equals(l) || "D".equals(l))
            {
                return l;
            }
        }
        // 根据分数推断
        if (score >= 80) return "A";
        if (score >= 60) return "B";
        if (score >= 40) return "C";
        return "D";
    }

    private String normalizeRisk(String risk)
    {
        if (risk == null) return "low";
        risk = risk.toLowerCase().trim();
        if (risk.contains("high") || risk.contains("高")) return "high";
        if (risk.contains("medium") || risk.contains("中")) return "medium";
        return "low";
    }

    private boolean notEmpty(String s)
    {
        return s != null && !s.trim().isEmpty();
    }

    private boolean isBlank(String s)
    {
        return s == null || s.trim().isEmpty();
    }

    private String firstNotBlank(String first, String second)
    {
        if (notEmpty(first))
        {
            return first;
        }
        if (notEmpty(second))
        {
            return second;
        }
        return null;
    }

    private String safe(String s)
    {
        return s == null ? "" : s.trim();
    }

    /**
     * AI分析通话内容
     */
    @Override
    public JSONObject analyzeCallContent(Long customerId, String callContent)
    {
        // 获取客户信息
        CustomerInfo customer = customerInfoMapper.selectCustomerInfoById(customerId);
        if (customer == null)
        {
            throw new ServiceException("客户不存在");
        }

        // 构建通话分析提示词
        String prompt = buildCallAnalysisPrompt(customer, callContent);

        // 尝试使用LLM分析
        try
        {
            JSONObject llmResult = callLlmForCallAnalysis(prompt);
            if (llmResult != null)
            {
                return llmResult;
            }
        }
        catch (Exception e)
        {
            log.warn("LLM通话分析失败，使用规则引擎: {}", e.getMessage());
        }

        // 回退到规则引擎
        return analyzeCallByRules(callContent, customer);
    }

    private String buildCallAnalysisPrompt(CustomerInfo customer, String callContent)
    {
        return String.format(
            "你是一位资深的销售分析专家。请分析以下通话记录，提取关键信息并评估客户意向。\n\n" +
            "客户信息：\n" +
            "- 公司名称：%s\n" +
            "- 行业类型：%s\n" +
            "- 当前等级：%s\n\n" +
            "通话内容：\n%s\n\n" +
            "请以JSON格式输出分析结果，包含以下字段：\n" +
            "{\n" +
            "  \"intentScore\": 0-100的意向度评分,\n" +
            "  \"stage\": \"当前阶段（初步接触/需求确认/方案讨论/报价阶段/合同签署）\",\n" +
            "  \"sentiment\": \"客户情绪（积极/中性/消极/弱消极）\",\n" +
            "  \"keyInfo\": {\n" +
            "    \"demand\": \"客户需求产品\",\n" +
            "    \"quantity\": \"采购数量\",\n" +
            "    \"budget\": \"预算范围\",\n" +
            "    \"decisionMaker\": \"决策人\",\n" +
            "    \"competitor\": \"竞争对手\",\n" +
            "    \"timeline\": \"时间节点\"\n" +
            "  },\n" +
            "  \"nextAction\": {\n" +
            "    \"action\": \"下一步行动\",\n" +
            "    \"deadline\": \"截止时间（YYYY-MM-DD）\",\n" +
            "    \"priority\": \"优先级（高/中/低）\"\n" +
            "  },\n" +
            "  \"suggestion\": \"AI建议（1-2句话）\"\n" +
            "}",
            customer.getCustomerName(),
            safe(customer.getIndustryType()),
            safe(customer.getIntention()),
            callContent
        );
    }

    private JSONObject callLlmForCallAnalysis(String prompt)
    {
        if (!aiLlmConfig.isAvailable())
        {
            return null;
        }

        try
        {
            JSONObject requestBody = new JSONObject();
            requestBody.put("model", aiLlmConfig.getModel());
            requestBody.put("temperature", aiLlmConfig.getTemperature());
            requestBody.put("max_tokens", aiLlmConfig.getMaxTokens());

            JSONArray messages = new JSONArray();
            JSONObject message = new JSONObject();
            message.put("role", "user");
            message.put("content", prompt);
            messages.add(message);
            requestBody.put("messages", messages);
            applyThinkingOptions(requestBody, "call_analysis", prompt);

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(aiLlmConfig.getApiUrl()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + aiLlmConfig.getApiKey())
                .timeout(Duration.of(aiLlmConfig.getTimeout(), ChronoUnit.SECONDS))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody.toJSONString()))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200)
            {
                JSONObject responseJson = JSON.parseObject(response.body());
                String content = responseJson.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");

                return JSON.parseObject(content);
            }
        }
        catch (Exception e)
        {
            log.error("LLM通话分析异常", e);
        }

        return null;
    }

    private JSONObject analyzeCallByRules(String callContent, CustomerInfo customer)
    {
        JSONObject result = new JSONObject();

        // 意向度评分
        int score = 50;
        if (callContent.contains("采购") || callContent.contains("订单")) score += 20;
        if (callContent.contains("价格") || callContent.contains("报价")) score += 15;
        if (callContent.contains("合同") || callContent.contains("签约")) score += 15;
        if (callContent.contains("考虑") || callContent.contains("再看看")) score -= 10;
        if (callContent.contains("不需要") || callContent.contains("暂时不")) score -= 20;
        result.put("intentScore", Math.max(0, Math.min(100, score)));

        // 阶段判断
        String stage = "初步接触";
        if (callContent.contains("合同") || callContent.contains("签约")) stage = "合同签署";
        else if (callContent.contains("报价") || callContent.contains("价格")) stage = "报价阶段";
        else if (callContent.contains("方案") || callContent.contains("需求")) stage = "方案讨论";
        result.put("stage", stage);

        // 情绪判断
        String sentiment = "中性";
        if (callContent.contains("很好") || callContent.contains("满意") || callContent.contains("不错")) sentiment = "积极";
        else if (callContent.contains("不满") || callContent.contains("问题")) sentiment = "消极";
        result.put("sentiment", sentiment);

        // 关键信息
        JSONObject keyInfo = new JSONObject();
        keyInfo.put("demand", "待确认");
        keyInfo.put("quantity", null);
        keyInfo.put("budget", null);
        keyInfo.put("decisionMaker", null);
        keyInfo.put("competitor", null);
        keyInfo.put("timeline", null);
        result.put("keyInfo", keyInfo);

        // 下一步行动
        JSONObject nextAction = new JSONObject();
        nextAction.put("action", "继续跟进");
        nextAction.put("deadline", null);
        nextAction.put("priority", "中");
        result.put("nextAction", nextAction);

        // 建议
        result.put("suggestion", "建议根据通话内容及时跟进客户需求。");

        return result;
    }
}
