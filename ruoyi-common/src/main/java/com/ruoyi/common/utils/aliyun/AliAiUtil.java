package com.ruoyi.common.utils.aliyun;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.utils.DateUtils;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI text-generation utility.
 *
 * Historically this class only used Aliyun Tongyi. It now prefers the shared
 * generic `ai.llm.*` configuration so that customer AI and audio AI can use the
 * same LLM provider in production. When the generic config is unavailable, it
 * falls back to the old Aliyun-specific config.
 */
@Component
public class AliAiUtil {

    private static final Logger log = LoggerFactory.getLogger(AliAiUtil.class);

    @Value("${aliyun.ai.apiKey:}")
    private String aliyunApiKey;

    @Value("${aliyun.ai.model:qwen-turbo}")
    private String aliyunModel;

    @Value("${aliyun.ai.apiUrl:https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation}")
    private String aliyunApiUrl;

    @Value("${ai.llm.enabled:true}")
    private boolean llmEnabled;

    @Value("${ai.llm.provider:}")
    private String llmProvider;

    @Value("${ai.llm.api-url:}")
    private String llmApiUrl;

    @Value("${ai.llm.api-key:}")
    private String llmApiKey;

    @Value("${ai.llm.model:}")
    private String llmModel;

    @Value("${ai.llm.temperature:0.2}")
    private Double llmTemperature;

    @Value("${ai.llm.max-tokens:1024}")
    private Integer llmMaxTokens;

    @Value("${ai.llm.thinking.enabled:true}")
    private boolean llmThinkingEnabled;

    @Value("${ai.llm.thinking.default-mode:auto}")
    private String llmThinkingDefaultMode;

    @Value("${ai.llm.thinking.default-effort:medium}")
    private String llmThinkingDefaultEffort;

    @Value("${ai.llm.thinking.call-summary:disabled}")
    private String llmThinkingCallSummary;

    @Value("${ai.llm.thinking.call-analysis:auto}")
    private String llmThinkingCallAnalysis;

    /**
     * AI analyze call content.
     */
    public String analyzeCallContent(String transcriptText) throws Exception {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .build();

        String prompt = buildPrompt(transcriptText);
        String raw = callAiApi(client, prompt, true);
        return normalizeCallAnalysis(raw, transcriptText).toJSONString();
    }

    /**
     * Generate call summary.
     */
    public String summarizeText(String transcriptText) throws Exception {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .build();

        String prompt = "以下是一段销售通话记录，已标注说话人角色。请生成结构化摘要：\n\n" +
                transcriptText + "\n\n" +
                "请按以下格式输出摘要：\n" +
                "【销售话术】销售的主要沟通内容和策略\n" +
                "【客户反馈】客户的需求、态度和关注点\n" +
                "【关键信息】重要的时间、价格、产品等信息\n\n" +
                "要求：简洁明了，每部分1-2句话，总字数不超过150字。";

        return callAiApi(client, prompt, false);
    }

    /**
     * Call an AI API. Prefer generic ai.llm.* and fall back to aliyun.ai.*.
     */
    private String callAiApi(OkHttpClient client, String prompt, boolean expectJson) throws Exception {
        if (hasGenericLlmConfig()) {
            try {
                return callGenericLlmApi(client, prompt, expectJson, expectJson ? "call_analysis" : "call_summary");
            } catch (Exception e) {
                if (!hasAliyunConfig()) {
                    throw e;
                }
                log.warn("Generic LLM call failed, falling back to Aliyun Tongyi: {}", e.getMessage());
            }
        }

        if (hasAliyunConfig()) {
            return callAliyunQwenApi(client, prompt);
        }

        throw new IllegalStateException(buildMissingConfigMessage());
    }

    private String callAliyunQwenApi(OkHttpClient client, String prompt) throws Exception {
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", aliyunModel);

        JSONObject input = new JSONObject();
        JSONArray messages = new JSONArray();

        JSONObject message = new JSONObject();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);

        input.put("messages", messages);
        requestBody.put("input", input);

        JSONObject parameters = new JSONObject();
        parameters.put("result_format", "message");
        requestBody.put("parameters", parameters);

        RequestBody body = RequestBody.create(
                requestBody.toJSONString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(aliyunApiUrl)
                .post(body)
                .addHeader("Authorization", "Bearer " + aliyunApiKey)
                .addHeader("Content-Type", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            String result = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new Exception("Aliyun AI request failed: " + response.code() + ", response: " + result);
            }

            JSONObject resultJson = JSON.parseObject(result);
            if (resultJson.containsKey("code") && !"Success".equals(resultJson.getString("code"))) {
                String errorMsg = resultJson.getString("message");
                throw new Exception("Aliyun AI returned error: " + errorMsg);
            }

            JSONObject output = resultJson.getJSONObject("output");
            if (output == null) {
                throw new Exception("Aliyun AI response missing output field");
            }

            JSONArray choices = output.getJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new Exception("Aliyun AI response missing choices field");
            }

            JSONObject aiMessage = choices.getJSONObject(0).getJSONObject("message");
            if (aiMessage == null) {
                throw new Exception("Aliyun AI response missing message field");
            }

            return aiMessage.getString("content");
        }
    }

    private String callGenericLlmApi(OkHttpClient client, String prompt, boolean expectJson, String scenario) throws Exception {
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", llmModel);
        requestBody.put("temperature", llmTemperature);
        requestBody.put("max_tokens", llmMaxTokens);

        JSONArray messages = new JSONArray();
        JSONObject message = new JSONObject();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        requestBody.put("messages", messages);
        applyThinkingOptions(requestBody, scenario, prompt);

        if (expectJson && supportsJsonResponseFormat()) {
            JSONObject responseFormat = new JSONObject();
            responseFormat.put("type", "json_object");
            requestBody.put("response_format", responseFormat);
        }

        RequestBody body = RequestBody.create(
                requestBody.toJSONString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(llmApiUrl)
                .post(body)
                .addHeader("Authorization", "Bearer " + llmApiKey)
                .addHeader("Content-Type", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            String result = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new Exception("Generic LLM request failed: " + response.code() + ", response: " + result);
            }

            JSONObject resultJson = JSON.parseObject(result);
            JSONArray choices = resultJson.getJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new Exception("Generic LLM response missing choices field");
            }

            JSONObject aiMessage = choices.getJSONObject(0).getJSONObject("message");
            if (aiMessage == null) {
                throw new Exception("Generic LLM response missing message field");
            }

            return aiMessage.getString("content");
        }
    }

    private void applyThinkingOptions(JSONObject requestBody, String scenario, String sourceText) {
        if (!supportsThinking()) {
            return;
        }
        boolean enabled = shouldUseThinking(scenario, sourceText);
        JSONObject thinking = new JSONObject();
        thinking.put("type", enabled ? "enabled" : "disabled");
        requestBody.put("thinking", thinking);
        if (enabled) {
            requestBody.remove("temperature");
            requestBody.put("reasoning_effort", resolveReasoningEffort(scenario, sourceText));
        }
    }

    private boolean supportsThinking() {
        return llmThinkingEnabled
                && "deepseek".equalsIgnoreCase(llmProvider)
                && llmModel != null
                && llmModel.toLowerCase().contains("deepseek-v4");
    }

    private boolean shouldUseThinking(String scenario, String sourceText) {
        String policy = normalizeThinkingPolicy(resolveThinkingPolicy(scenario));
        if ("disabled".equals(policy)) return false;
        if ("enabled".equals(policy) || isReasoningEffort(policy)) return true;
        if ("call_summary".equals(normalizeScenario(scenario))) return false;
        String text = sourceText == null ? "" : sourceText;
        return text.length() >= 1500 || containsAny(text, "预算", "报价", "合同", "签约", "面积", "入驻", "决策", "竞品", "不需要", "再看看", "暂缓");
    }

    private String resolveReasoningEffort(String scenario, String sourceText) {
        String policy = normalizeThinkingPolicy(resolveThinkingPolicy(scenario));
        if (isReasoningEffort(policy)) return policy;
        String text = sourceText == null ? "" : sourceText;
        if (text.length() >= 3000) return "high";
        String effort = normalizeEffort(llmThinkingDefaultEffort);
        return effort == null ? "medium" : effort;
    }

    private String resolveThinkingPolicy(String scenario) {
        String normalized = normalizeScenario(scenario);
        if ("call_summary".equals(normalized)) return llmThinkingCallSummary;
        if ("call_analysis".equals(normalized)) return llmThinkingCallAnalysis;
        return llmThinkingDefaultMode;
    }

    private boolean supportsJsonResponseFormat() {
        return "tongyi".equalsIgnoreCase(llmProvider)
                || "openai".equalsIgnoreCase(llmProvider)
                || "deepseek".equalsIgnoreCase(llmProvider)
                || "custom".equalsIgnoreCase(llmProvider);
    }

    private boolean hasGenericLlmConfig() {
        return getGenericLlmValidationError() == null;
    }

    private boolean hasAliyunConfig() {
        return notBlank(aliyunApiKey)
                && notBlank(aliyunModel)
                && !isPlaceholderApiKey(aliyunApiKey);
    }

    private boolean isPlaceholderApiKey(String value) {
        String normalized = value == null ? "" : value.trim();
        return normalized.isEmpty()
                || "your-api-key".equalsIgnoreCase(normalized)
                || normalized.startsWith("sk-your-");
    }

    private String buildMissingConfigMessage() {
        String validationError = getGenericLlmValidationError();
        if (validationError != null && !validationError.trim().isEmpty()) {
            return "No available AI model config. Generic ai.llm is invalid: " + validationError
                    + ", and aliyun.ai.apiKey / aliyun.ai.model are also missing";
        }
        return "No available AI model config. Both ai.llm.* and aliyun.ai.* are incomplete";
    }

    private String getGenericLlmValidationError() {
        if (!llmEnabled) {
            return "ai.llm.enabled=false";
        }
        if (!notBlank(llmApiKey) || isPlaceholderApiKey(llmApiKey)) {
            return "ai.llm.api-key is empty or placeholder";
        }
        if (!notBlank(llmApiUrl) || llmApiUrl.contains("your-llm-api-url")) {
            return "ai.llm.api-url is empty or placeholder";
        }
        if (!notBlank(llmModel) || "your-model-name".equalsIgnoreCase(llmModel.trim())) {
            return "ai.llm.model is empty or placeholder";
        }
        return null;
    }

    /**
     * Build call-analysis prompt.
     */
    private String buildPrompt(String transcriptText) {
        return """
                你是一位资深的汽车制造业产业园招商主管分析师，拥有10年B2B销售通话分析经验。
                你的核心任务是：分析销售通话录音，评估客户意向度，识别关键信息，给出专业的跟进建议。

                评分标准（0-100分）：
                - 90-100分: 客户明确表达入驻意向，讨论具体条件（面积/价格/时间），有决策权或已汇报决策层
                - 70-89分: 客户表现出兴趣，询问详细信息，但尚未明确承诺，需进一步跟进
                - 50-69分: 客户态度中立，了解基本情况，未表现明显兴趣或拒绝
                - 0-49分: 客户兴趣低，明确表示暂无需求，或存在明显成交障碍
                - 评分必须是整数，尽量细粒度（例如63、74、87），避免只给60/70/80这类模板分

                阶段判断标准：
                - 初次接触: 首次沟通，介绍产业园基本情况
                - 需求确认: 了解客户具体需求（面积/区位/配套等）
                - 方案报价: 提供具体方案和价格，讨论优惠政策
                - 商务谈判: 讨论合同条款、付款方式、入驻时间
                - 签约成交: 确定签约或已签约
                - 售后维护: 已入驻客户的维护沟通

                关键信息提取重点：
                - 预算信息（明确金额/预算范围/暂无预算）
                - 时间节点（计划入驻时间/决策时间）
                - 面积需求（具体平米数/大致范围）
                - 决策人信息（是否为决策人/需汇报对象）
                - 竞争对手（是否在看其他园区）
                - 痛点需求（当前困难/期望解决的问题）

                === 通话内容 ===
                %s

                硬性规则：
                - key_info必须是数组，没有则返回空数组[]
                - next_action必须是对象，没有明确动作则返回空对象{}
                - 仅输出严格JSON，不要包含解释或markdown

                请严格按以下JSON格式返回分析结果：
                {
                  "score": 0到100的意向评分,
                  "stage": "当前阶段(初次接触/需求确认/方案报价/商务谈判/签约成交/售后维护)",
                  "emotion": "客户情绪(积极/中性/消极)",
                  "key_info": [
                    {"label": "信息类型", "value": "具体内容"}
                  ],
                  "next_action": {
                    "action": "具体下一步行动",
                    "deadline": "建议截止日期YYYY-MM-DD",
                    "priority": "high或medium或low"
                  },
                  "suggestion": "跟进建议，1-3句话，包含具体行动和时间建议"
                }
                """.formatted(transcriptText);
    }

    private JSONObject normalizeCallAnalysis(String rawText, String transcriptText) {
        String content = transcriptText == null ? "" : transcriptText;
        JSONObject raw = null;
        try {
            raw = JSON.parseObject(cleanJsonText(rawText));
        } catch (Exception ignored) {
        }
        if (raw == null) raw = new JSONObject();

        Integer scoreObj = raw.getInteger("score");
        if (scoreObj == null) scoreObj = raw.getInteger("intentScore");
        int score = scoreObj != null ? scoreObj : 50;
        score = calibrateScore(score, content);

        String stage = firstNotBlank(raw.getString("stage"), "初次接触");
        String emotion = firstNotBlank(raw.getString("emotion"), raw.getString("sentiment"), "中性");

        JSONArray keyInfo = parseKeyInfo(raw.get("key_info"));
        if (keyInfo.isEmpty()) keyInfo = parseKeyInfo(raw.get("keyInfo"));

        JSONObject nextAction = parseNextAction(raw.get("next_action"));
        if (nextAction.isEmpty()) nextAction = parseNextAction(raw.get("nextAction"));
        if (!notBlank(nextAction.getString("action"))) {
            nextAction.put("action", "继续跟进并明确预算、时间节点与决策链路");
        }
        if (!notBlank(nextAction.getString("priority"))) {
            nextAction.put("priority", "medium");
        }
        String priority = nextAction.getString("priority");
        if (priority != null) {
            priority = priority.trim().toLowerCase();
            if (priority.contains("高")) nextAction.put("priority", "high");
            else if (priority.contains("低")) nextAction.put("priority", "low");
            else if (!"high".equals(priority) && !"medium".equals(priority) && !"low".equals(priority)) nextAction.put("priority", "medium");
        }
        if (!notBlank(nextAction.getString("deadline"))) {
            Date due = DateUtils.addDays(new Date(), "high".equals(nextAction.getString("priority")) ? 3 : 7);
            nextAction.put("deadline", DateUtils.parseDateToStr("yyyy-MM-dd", due));
        }

        String suggestion = firstNotBlank(raw.getString("suggestion"), "建议继续推进预算、时间节点与决策链路。");

        JSONObject result = new JSONObject();
        result.put("score", score);
        result.put("intentScore", score);
        result.put("intenScore", score);
        result.put("stage", stage);
        result.put("emotion", emotion);
        result.put("sentiment", emotion);
        result.put("key_info", keyInfo);
        result.put("keyInfo", keyInfo);
        result.put("next_action", nextAction);
        result.put("nextAction", nextAction);
        result.put("suggestion", suggestion);
        return result;
    }

    private String cleanJsonText(String text) {
        if (text == null) return "{}";
        String cleaned = text.trim();
        if (cleaned.startsWith("```json")) cleaned = cleaned.substring(7);
        else if (cleaned.startsWith("```")) cleaned = cleaned.substring(3);
        if (cleaned.endsWith("```")) cleaned = cleaned.substring(0, cleaned.length() - 3);
        cleaned = cleaned.trim();
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start < 0 || end <= start) return "{}";
        return cleaned.substring(start, end + 1);
    }

    private int calibrateScore(int baseScore, String content) {
        int score = Math.max(0, Math.min(100, baseScore));
        int positive = countHits(content, new String[] {"预算", "报价", "采购", "订单", "合同", "签约", "推进", "决策"});
        int negative = countHits(content, new String[] {"不需要", "拒绝", "暂缓", "没预算", "再看看", "观望"});
        int digits = countPattern(content, "\\d+");
        score += Math.min(6, positive * 2);
        score -= Math.min(8, negative * 2);
        score += Math.min(3, digits);
        if (score % 10 == 0) score += positive >= negative ? 3 : -3;
        else if (score % 5 == 0) score += positive >= negative ? 1 : -1;
        return Math.max(0, Math.min(100, score));
    }

    private int countHits(String text, String[] words) {
        if (text == null || words == null) return 0;
        int count = 0;
        for (String w : words) {
            if (w != null && !w.isEmpty() && text.contains(w)) count++;
        }
        return count;
    }

    private int countPattern(String text, String regex) {
        if (text == null || regex == null) return 0;
        int count = 0;
        Matcher matcher = Pattern.compile(regex).matcher(text);
        while (matcher.find()) count++;
        return count;
    }

    private JSONArray parseKeyInfo(Object value) {
        if (value instanceof JSONArray) return (JSONArray) value;
        JSONArray arr = new JSONArray();
        if (value instanceof JSONObject) {
            JSONObject map = (JSONObject) value;
            addKeyInfo(arr, "需求", map.getString("demand"));
            addKeyInfo(arr, "数量", map.getString("quantity"));
            addKeyInfo(arr, "预算", map.getString("budget"));
            addKeyInfo(arr, "决策人", map.getString("decisionMaker"));
            addKeyInfo(arr, "竞品", map.getString("competitor"));
            addKeyInfo(arr, "时间节点", map.getString("timeline"));
            return arr;
        }
        if (value instanceof String) {
            String s = ((String) value).trim();
            if (s.isEmpty()) return arr;
            try {
                Object parsed = JSON.parse(s);
                if (parsed instanceof JSONArray) return (JSONArray) parsed;
                if (parsed instanceof JSONObject) return parseKeyInfo(parsed);
            } catch (Exception ignored) {
            }
            addKeyInfo(arr, "关键信息", s);
        }
        return arr;
    }

    private JSONObject parseNextAction(Object value) {
        if (value instanceof JSONObject) return (JSONObject) value;
        if (value instanceof String) {
            String s = ((String) value).trim();
            if (s.isEmpty()) return new JSONObject();
            try {
                Object parsed = JSON.parse(s);
                if (parsed instanceof JSONObject) return (JSONObject) parsed;
            } catch (Exception ignored) {
            }
            JSONObject fallback = new JSONObject();
            fallback.put("action", s);
            return fallback;
        }
        return new JSONObject();
    }

    private void addKeyInfo(JSONArray arr, String label, String value) {
        if (arr == null || !notBlank(value)) return;
        JSONObject item = new JSONObject();
        item.put("label", label);
        item.put("value", value.trim());
        arr.add(item);
    }

    private String firstNotBlank(String... values) {
        if (values == null) return "";
        for (String v : values) {
            if (notBlank(v)) return v.trim();
        }
        return "";
    }

    private String normalizeScenario(String scenario) {
        return scenario == null ? "" : scenario.trim().toLowerCase();
    }

    private String normalizeThinkingPolicy(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase();
        if (normalized.isEmpty()) return "auto";
        if ("off".equals(normalized) || "false".equals(normalized) || "none".equals(normalized)) return "disabled";
        if ("on".equals(normalized) || "true".equals(normalized)) return "enabled";
        if ("disabled".equals(normalized) || "enabled".equals(normalized) || "auto".equals(normalized) || isReasoningEffort(normalized)) {
            return normalized;
        }
        return "auto";
    }

    private String normalizeEffort(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase();
        return isReasoningEffort(normalized) ? normalized : null;
    }

    private boolean isReasoningEffort(String value) {
        return "low".equals(value) || "medium".equals(value) || "high".equals(value) || "max".equals(value);
    }

    private boolean containsAny(String text, String... keywords) {
        if (text == null || keywords == null) return false;
        for (String keyword : keywords) {
            if (notBlank(keyword) && text.contains(keyword)) return true;
        }
        return false;
    }

    private boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}


