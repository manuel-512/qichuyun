package com.ruoyi.web.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.ruoyi.common.utils.DateUtils;

@Service
public class CallAiAnalysisService {

    @Value("${ai.llm.api-url}")
    private String apiUrl;

    @Value("${ai.llm.api-key}")
    private String apiKey;

    @Value("${ai.llm.model}")
    private String model;

    @Value("${ai.llm.provider:}")
    private String provider;

    @Value("${ai.llm.thinking.enabled:true}")
    private boolean thinkingEnabled;

    @Value("${ai.llm.thinking.default-effort:medium}")
    private String thinkingDefaultEffort;

    @Value("${ai.llm.thinking.call-analysis:auto}")
    private String thinkingCallAnalysis;

    public JSONObject analyzeCall(String callContent) {
        String content = callContent == null ? "" : callContent.trim();
        try {
            String prompt = "请分析以下销售与客户的通话内容，从以下维度分析：\n" +
                    "1. 客户意向度评分（0-100，必须是整数，尽量细粒度如63/74/87，不要只给整十）\n" +
                    "2. 客户当前阶段（初步接触/需求确认/方案讨论/谈判阶段/成交阶段）\n" +
                    "3. 客户情绪（积极/中性/消极/犹豫）\n" +
                    "4. 关键需求点（列出3-5个）\n" +
                    "5. 客户异议点（如有）\n" +
                    "6. 下一步行动建议\n\n" +
                    "通话内容：\n" + content + "\n\n" +
                    "请以JSON格式返回，格式如下：\n" +
                    "{\"score\":74,\"stage\":\"需求确认\",\"emotion\":\"积极\",\"key_info\":[{\"label\":\"预算\",\"value\":\"已提及\"}],\"next_action\":{\"action\":\"发送详细方案\",\"deadline\":\"2026-04-20\",\"priority\":\"high\"},\"suggestion\":\"建议48小时内跟进预算与决策链路\"}";

            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            JSONObject requestBody = new JSONObject();
            requestBody.put("model", model);
            requestBody.put("messages", new Object[]{
                    new JSONObject().fluentPut("role", "user").fluentPut("content", prompt)
            });
            requestBody.put("temperature", 0.3);
            applyThinkingOptions(requestBody, content);

            HttpEntity<String> entity = new HttpEntity<>(requestBody.toJSONString(), headers);
            ResponseEntity<String> response = restTemplate.exchange(apiUrl, HttpMethod.POST, entity, String.class);

            JSONObject result = JSONObject.parseObject(response.getBody());
            String llmContent = result.getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content");

            JSONObject parsed = JSONObject.parseObject(cleanJsonText(llmContent));
            return normalizeCallResult(parsed, content);
        } catch (Exception e) {
            JSONObject fallback = new JSONObject();
            fallback.put("score", 50);
            fallback.put("stage", "待分析");
            fallback.put("emotion", "中性");
            fallback.put("key_info", new JSONArray());
            JSONObject next = new JSONObject();
            next.put("action", "继续跟进并补全预算与决策链路");
            next.put("deadline", DateUtils.parseDateToStr("yyyy-MM-dd", DateUtils.addDays(new Date(), 7)));
            next.put("priority", "medium");
            fallback.put("next_action", next);
            fallback.put("suggestion", "建议继续跟进客户需求，补充预算和决策信息。");
            fallback.put("error", e.getMessage());
            return normalizeCallResult(fallback, content);
        }
    }

    private void applyThinkingOptions(JSONObject requestBody, String sourceText) {
        if (!supportsThinking()) return;
        boolean enabled = shouldUseThinking(sourceText);
        JSONObject thinking = new JSONObject();
        thinking.put("type", enabled ? "enabled" : "disabled");
        requestBody.put("thinking", thinking);
        if (enabled) {
            requestBody.remove("temperature");
            requestBody.put("reasoning_effort", resolveReasoningEffort(sourceText));
        }
    }

    private boolean supportsThinking() {
        return thinkingEnabled
                && "deepseek".equalsIgnoreCase(provider)
                && model != null
                && model.toLowerCase().contains("deepseek-v4");
    }

    private boolean shouldUseThinking(String sourceText) {
        String policy = normalizeThinkingPolicy(thinkingCallAnalysis);
        if ("disabled".equals(policy)) return false;
        if ("enabled".equals(policy) || isReasoningEffort(policy)) return true;
        String text = sourceText == null ? "" : sourceText;
        return text.length() >= 1500 || containsAny(text, "预算", "报价", "合同", "签约", "面积", "入驻", "决策", "竞品", "不需要", "再看看", "暂缓");
    }

    private String resolveReasoningEffort(String sourceText) {
        String policy = normalizeThinkingPolicy(thinkingCallAnalysis);
        if (isReasoningEffort(policy)) return policy;
        if (sourceText != null && sourceText.length() >= 3000) return "high";
        String effort = normalizeEffort(thinkingDefaultEffort);
        return effort == null ? "medium" : effort;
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

    private JSONObject normalizeCallResult(JSONObject raw, String content) {
        JSONObject source = raw == null ? new JSONObject() : raw;
        String text = content == null ? "" : content;
        Integer scoreObj = source.getInteger("score");
        if (scoreObj == null) scoreObj = source.getInteger("intentScore");
        int score = scoreObj != null ? scoreObj : 50;
        score = calibrateScore(score, text);

        String stage = firstNotBlank(source.getString("stage"), "初步接触");
        String emotion = firstNotBlank(source.getString("emotion"), source.getString("sentiment"), "中性");

        JSONArray keyInfo = toKeyInfoArray(source.get("key_info"));
        if (keyInfo.isEmpty()) {
            keyInfo = toKeyInfoArray(source.get("keyInfo"));
        }

        JSONObject nextAction = toJsonObject(source.get("next_action"));
        if (nextAction.isEmpty()) {
            nextAction = toJsonObject(source.get("nextAction"));
        }
        if (!nextAction.containsKey("action")) {
            nextAction.put("action", "继续跟进并确认预算与决策人");
        }
        if (!nextAction.containsKey("priority")) {
            nextAction.put("priority", "medium");
        }
        if (!nextAction.containsKey("deadline")) {
            nextAction.put("deadline", DateUtils.parseDateToStr("yyyy-MM-dd", DateUtils.addDays(new Date(), 7)));
        }

        String suggestion = firstNotBlank(source.getString("suggestion"), "建议继续推进预算、时间节点与决策链路。");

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

    private String firstNotBlank(String... values) {
        if (values == null) return "";
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        return "";
    }

    private JSONArray toKeyInfoArray(Object value) {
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
                Object parsed = JSONObject.parse(s);
                if (parsed instanceof JSONArray) return (JSONArray) parsed;
                if (parsed instanceof JSONObject) return toKeyInfoArray(parsed);
            } catch (Exception ignored) {
            }
            addKeyInfo(arr, "关键信息", s);
        }
        return arr;
    }

    private JSONObject toJsonObject(Object value) {
        if (value instanceof JSONObject) return (JSONObject) value;
        if (value instanceof String) {
            String s = ((String) value).trim();
            if (s.isEmpty()) return new JSONObject();
            try {
                Object parsed = JSONObject.parse(s);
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
        if (arr == null || value == null || value.trim().isEmpty()) return;
        JSONObject item = new JSONObject();
        item.put("label", label);
        item.put("value", value.trim());
        arr.add(item);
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
            if (keyword != null && !keyword.isEmpty() && text.contains(keyword)) return true;
        }
        return false;
    }
}
