package com.ruoyi.system.service.impl;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.ruoyi.system.config.AiLlmConfig;
import com.ruoyi.system.domain.AiLlmAnalysisResult;
import com.ruoyi.system.service.IAiLlmService;

/**
 * AI大模型分析服务实现
 * 支持 OpenAI 兼容协议（通义千问/DeepSeek/百度文心/OpenAI）
 *
 * @author 阿然
 */
@Service
public class AiLlmServiceImpl implements IAiLlmService
{
    private static final Logger log = LoggerFactory.getLogger(AiLlmServiceImpl.class);

    /** 系统提示词：定义AI角色和分析框架 */
    private static final String SYSTEM_PROMPT = """
            你是一个专业的B2B销售线索分析AI助手，服务于汽车制造业企业的企宣部。
            你的核心任务是：分析来自社交媒体平台（微信公众号、微信视频号、抖音）的用户评论和私信，
            从中识别潜在的企业客户线索，为招商部提供精准的跟进目标。

            你需要具备以下能力：
            1. 准确识别评论中的购买/合作意向信号
            2. 提取企业名称、联系方式等关键实体
            3. 区分真实需求与广告/垃圾信息
            4. 给出合理的意向评分和分类

            评分标准：
            - 90-100分(A级): 明确表达采购/合作/入驻意向，提供了联系方式，有具体预算或需求
            - 70-89分(B级): 有一定意向但不够明确，如询价、了解产品、比较方案
            - 40-69分(C级): 一般性咨询，意向不明确，可能只是随意浏览
            - 0-39分(无效): 无效评论、广告、垃圾信息、纯灌水

            分类标准：
            - consult: 咨询类（一般性了解、询问信息）
            - compare: 比价类（询价、比较、预算相关）
            - clear_demand: 明确需求类（明确表达要购买/合作/入驻，提供联系方式）
            - invalid: 无效类（广告、垃圾、灌水、无意义内容）
            """;

    /** 用户提示词模板 */
    private static final String USER_PROMPT_TEMPLATE = """
            请分析以下社交媒体用户评论，返回严格的JSON格式结果。

            评论内容: %s
            渠道来源: %s
            用户昵称: %s

            请严格按照以下JSON格式返回（不要包含任何其他文字、不要使用markdown代码块）：
            {
              "category": "分类，可选值: consult/compare/clear_demand/invalid",
              "confidence": 0.85,
              "intent_score": 78,
              "intent_level": "B",
              "company_name": "识别到的企业名称，没有则为空字符串",
              "contact_phone": "识别到的电话号码，没有则为空字符串",
              "contact_wechat": "识别到的微信号，没有则为空字符串",
              "key_demands": ["需求点1", "需求点2"],
              "industry": "行业判断，如：汽车制造/机械加工/物流仓储等，无法判断则为空",
              "region": "地区判断，如：上海/广东/江苏等，无法判断则为空",
              "is_spam": false,
              "spam_reason": "",
              "reason_tags": ["判断依据1", "判断依据2"],
              "summary": "一句话总结该评论的意图和价值"
            }
            """;

    private final AiLlmConfig config;
    private final HttpClient httpClient;

    public AiLlmServiceImpl(AiLlmConfig config)
    {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public boolean isAvailable()
    {
        return config != null && config.isAvailable();
    }

    @Override
    public AiLlmAnalysisResult analyzeComment(String text, String channelType, String userName)
    {
        if (!isAvailable())
        {
            log.debug("LLM服务未启用或未配置，跳过AI分析");
            return null;
        }

        if (text == null || text.trim().isEmpty())
        {
            return buildInvalidResult("empty_content", "评论内容为空");
        }

        String channelLabel = resolveChannelLabel(channelType);
        String userLabel = (userName == null || userName.isEmpty()) ? "匿名用户" : userName;
        String userPrompt = String.format(USER_PROMPT_TEMPLATE, text, channelLabel, userLabel);

        for (int attempt = 1; attempt <= config.getMaxRetries(); attempt++)
        {
            try
            {
                String response = callLlmApi(userPrompt);
                AiLlmAnalysisResult result = parseResponse(response);
                if (result != null)
                {
                    result.setFromLlm(true);
                    result.setRawResponse(config.isDebugLog() ? response : null);
                    log.info("LLM分析成功: score={}, level={}, category={}, company={}",
                            result.getIntentScore(), result.getIntentLevel(),
                            result.getCategory(), result.getCompanyName());
                    return result;
                }
                log.warn("LLM返回解析失败(第{}次), 响应内容: {}", attempt, truncate(response, 200));
            }
            catch (Exception e)
            {
                log.warn("LLM调用失败(第{}次): {}", attempt, e.getMessage());
                if (attempt == config.getMaxRetries())
                {
                    log.error("LLM分析最终失败，将回退到规则引擎", e);
                }
            }
        }

        return null; // 返回null表示LLM分析失败，调用方应回退到规则引擎
    }

    @Override
    public AiLlmAnalysisResult[] batchAnalyze(String[] texts, String[] channelTypes, String[] userNames)
    {
        if (texts == null || texts.length == 0)
        {
            return new AiLlmAnalysisResult[0];
        }

        AiLlmAnalysisResult[] results = new AiLlmAnalysisResult[texts.length];
        for (int i = 0; i < texts.length; i++)
        {
            try
            {
                String channel = (channelTypes != null && i < channelTypes.length) ? channelTypes[i] : "";
                String user = (userNames != null && i < userNames.length) ? userNames[i] : "";
                results[i] = analyzeComment(texts[i], channel, user);
            }
            catch (Exception e)
            {
                log.warn("批量分析第{}条失败: {}", i, e.getMessage());
                results[i] = null;
            }
        }
        return results;
    }

    /**
     * 调用LLM API（OpenAI兼容格式）
     */
    private String callLlmApi(String userPrompt) throws Exception
    {
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", config.getModel());
        requestBody.put("temperature", config.getTemperature());
        requestBody.put("max_tokens", config.getMaxTokens());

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

        // 部分供应商支持response_format
        if ("tongyi".equals(config.getProvider()) || "openai".equals(config.getProvider())
                || "deepseek".equals(config.getProvider()))
        {
            JSONObject responseFormat = new JSONObject();
            responseFormat.put("type", "json_object");
            requestBody.put("response_format", responseFormat);
        }

        String jsonBody = requestBody.toJSONString();

        if (config.isDebugLog())
        {
            log.debug("LLM请求: url={}, model={}, body长度={}", config.getApiUrl(), config.getModel(), jsonBody.length());
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.getApiUrl()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + config.getApiKey())
                .timeout(Duration.ofSeconds(config.getTimeout()))
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200)
        {
            throw new RuntimeException("LLM API返回HTTP " + response.statusCode() + ": " + truncate(response.body(), 300));
        }

        // 解析OpenAI兼容格式响应
        JSONObject respJson = JSON.parseObject(response.body());
        JSONArray choices = respJson.getJSONArray("choices");
        if (choices == null || choices.isEmpty())
        {
            throw new RuntimeException("LLM响应中无choices: " + truncate(response.body(), 300));
        }

        JSONObject firstChoice = choices.getJSONObject(0);
        JSONObject message = firstChoice.getJSONObject("message");
        if (message == null)
        {
            throw new RuntimeException("LLM响应中无message");
        }

        return message.getString("content");
    }

    /**
     * 解析LLM返回的JSON文本为结构化结果
     */
    private AiLlmAnalysisResult parseResponse(String responseText)
    {
        if (responseText == null || responseText.trim().isEmpty())
        {
            return null;
        }

        try
        {
            // 去除可能的markdown代码块标记
            String cleaned = responseText.trim();
            if (cleaned.startsWith("```json"))
            {
                cleaned = cleaned.substring(7);
            }
            else if (cleaned.startsWith("```"))
            {
                cleaned = cleaned.substring(3);
            }
            if (cleaned.endsWith("```"))
            {
                cleaned = cleaned.substring(0, cleaned.length() - 3);
            }
            cleaned = cleaned.trim();

            // 尝试找到JSON对象的起止位置
            int jsonStart = cleaned.indexOf('{');
            int jsonEnd = cleaned.lastIndexOf('}');
            if (jsonStart >= 0 && jsonEnd > jsonStart)
            {
                cleaned = cleaned.substring(jsonStart, jsonEnd + 1);
            }

            JSONObject json = JSON.parseObject(cleaned);
            if (json == null)
            {
                return null;
            }

            AiLlmAnalysisResult result = new AiLlmAnalysisResult();

            // 分类
            result.setCategory(normalizeCategory(json.getString("category")));
            result.setConfidence(json.getDoubleValue("confidence"));

            // 评分
            int score = json.getIntValue("intent_score");
            result.setIntentScore(Math.max(0, Math.min(100, score)));
            result.setIntentLevel(resolveLevel(result.getIntentScore(), json.getString("intent_level")));

            // 实体提取
            result.setCompanyName(nullToEmpty(json.getString("company_name")));
            result.setContactPhone(nullToEmpty(json.getString("contact_phone")));
            result.setContactWechat(nullToEmpty(json.getString("contact_wechat")));

            // 需求和行业
            JSONArray demands = json.getJSONArray("key_demands");
            if (demands != null)
            {
                List<String> demandList = new ArrayList<>();
                for (int i = 0; i < demands.size(); i++)
                {
                    String d = demands.getString(i);
                    if (d != null && !d.isEmpty())
                    {
                        demandList.add(d);
                    }
                }
                result.setKeyDemands(demandList);
            }
            result.setIndustry(nullToEmpty(json.getString("industry")));
            result.setRegion(nullToEmpty(json.getString("region")));

            // 垃圾信息判断
            result.setSpam(json.getBooleanValue("is_spam"));
            result.setSpamReason(nullToEmpty(json.getString("spam_reason")));

            // 判断依据
            JSONArray tags = json.getJSONArray("reason_tags");
            if (tags != null)
            {
                List<String> tagList = new ArrayList<>();
                for (int i = 0; i < tags.size(); i++)
                {
                    String t = tags.getString(i);
                    if (t != null && !t.isEmpty())
                    {
                        tagList.add(t);
                    }
                }
                result.setReasonTags(tagList);
            }

            result.setSummary(nullToEmpty(json.getString("summary")));

            return result;
        }
        catch (Exception e)
        {
            log.warn("解析LLM响应JSON失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 构建无效结果
     */
    private AiLlmAnalysisResult buildInvalidResult(String reason, String summary)
    {
        AiLlmAnalysisResult result = new AiLlmAnalysisResult();
        result.setCategory("invalid");
        result.setConfidence(0.95);
        result.setIntentScore(0);
        result.setIntentLevel("C");
        result.setCompanyName("");
        result.setContactPhone("");
        result.setContactWechat("");
        result.setKeyDemands(new ArrayList<>());
        result.setIndustry("");
        result.setRegion("");
        result.setSpam(false);
        result.setSpamReason(reason);
        result.setReasonTags(Arrays.asList(reason));
        result.setSummary(summary);
        result.setFromLlm(false);
        return result;
    }

    /**
     * 标准化分类值
     */
    private String normalizeCategory(String category)
    {
        if (category == null)
        {
            return "consult";
        }
        String c = category.trim().toLowerCase();
        if ("clear_demand".equals(c) || "compare".equals(c) || "consult".equals(c) || "invalid".equals(c))
        {
            return c;
        }
        // 兼容中文返回
        if (c.contains("明确需求") || c.contains("clear"))
        {
            return "clear_demand";
        }
        if (c.contains("比价") || c.contains("compare") || c.contains("询价"))
        {
            return "compare";
        }
        if (c.contains("无效") || c.contains("invalid") || c.contains("垃圾"))
        {
            return "invalid";
        }
        return "consult";
    }

    /**
     * 根据分数确定等级，以分数为准
     */
    private String resolveLevel(int score, String suggestedLevel)
    {
        if (score >= 80)
        {
            return "A";
        }
        if (score >= 60)
        {
            return "B";
        }
        return "C";
    }

    /**
     * 渠道类型映射为中文标签
     */
    private String resolveChannelLabel(String channelType)
    {
        if (channelType == null)
        {
            return "未知渠道";
        }
        switch (channelType)
        {
            case "wechat_mp":
                return "微信公众号";
            case "wechat_video":
                return "微信视频号";
            case "douyin":
                return "抖音";
            default:
                return channelType;
        }
    }

    private String nullToEmpty(String value)
    {
        return value == null ? "" : value.trim();
    }

    private String truncate(String text, int maxLen)
    {
        if (text == null)
        {
            return "";
        }
        return text.length() <= maxLen ? text : text.substring(0, maxLen) + "...";
    }
}
