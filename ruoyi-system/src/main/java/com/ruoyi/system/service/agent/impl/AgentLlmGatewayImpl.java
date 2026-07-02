package com.ruoyi.system.service.agent.impl;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.config.AiLlmConfig;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.service.agent.AgentStreamCallback;
import com.ruoyi.system.service.agent.IAgentLlmGateway;

/**
 * Agent统一LLM网关实现
 */
@Service
public class AgentLlmGatewayImpl implements IAgentLlmGateway
{
    private static final Logger log = LoggerFactory.getLogger(AgentLlmGatewayImpl.class);
    private static final int CIRCUIT_FAILURE_THRESHOLD = 3;
    private static final long CIRCUIT_OPEN_MILLIS = 5L * 60L * 1000L;
    private static final String CIRCUIT_OPEN_CODE = "LLM_CIRCUIT_OPEN";
    private static final String CIRCUIT_OPEN_MESSAGE = "模型连续失败，已临时切换为规则模式，请稍后再试";

    @Autowired
    private AiLlmConfig aiLlmConfig;

    private final ConcurrentHashMap<String, CircuitState> circuitStates = new ConcurrentHashMap<>();

    private static class CircuitState
    {
        private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
        private volatile long openedUntil;
        private volatile long lastFailureAt;
        private volatile String lastErrorCode;
        private volatile String lastErrorMessage;
    }

    @Override
    public AgentLlmResponse chat(AgentLlmRequest request)
    {
        long start = System.currentTimeMillis();
        if (!aiLlmConfig.isAvailable())
        {
            return withPromptMetadata(AgentLlmResponse.failure("CONFIG_UNAVAILABLE", aiLlmConfig.getValidationError(), null,
                    aiLlmConfig.getModel(), elapsed(start), 0), request);
        }
        if (request == null || isBlank(request.getUserPrompt()))
        {
            return withPromptMetadata(AgentLlmResponse.failure("INVALID_REQUEST", "用户提示词不能为空", null,
                    aiLlmConfig.getModel(), elapsed(start), 0), request);
        }

        String circuitKey = buildCircuitKey(request);
        AgentLlmResponse circuitOpen = buildCircuitOpenResponseIfNeeded(circuitKey, request, start);
        if (circuitOpen != null)
        {
            return circuitOpen;
        }

        int maxRetries = resolveMaxRetries(request);
        String rawResponse = null;
        String lastError = null;
        String lastCode = "LLM_ERROR";
        for (int attempt = 0; attempt <= maxRetries; attempt++)
        {
            try
                {
                    HttpResponse<String> response = httpClient().send(buildHttpRequest(request), HttpResponse.BodyHandlers.ofString());
                    rawResponse = response.body();
                if (response.statusCode() < 200 || response.statusCode() >= 300)
                {
                    lastCode = classifyHttpError(response.statusCode());
                    lastError = "LLM接口返回HTTP " + response.statusCode();
                    if (!isRetryableStatus(response.statusCode()))
                    {
                        break;
                    }
                    continue;
                }

                String content = extractMessageContent(rawResponse);
                JSONObject json = request.isJsonMode() ? parseJsonObject(content) : null;
                if (request.isJsonMode() && json == null)
                {
                    lastCode = "PARSE_ERROR";
                    lastError = "LLM响应不是有效JSON";
                    continue;
                }
                recordLlmSuccess(circuitKey);
                return withPromptMetadata(AgentLlmResponse.success(content, rawResponse, json, aiLlmConfig.getModel(), elapsed(start), attempt), request);
            }
            catch (Exception e)
            {
                lastCode = classifyException(e);
                lastError = e.getMessage();
                log.warn("Agent LLM调用失败: scenario={}, attempt={}, error={}",
                        request.getScenario(), attempt + 1, e.getMessage());
            }
        }
        recordLlmFailure(circuitKey, lastCode, lastError);
        return withPromptMetadata(AgentLlmResponse.failure(lastCode, lastError, rawResponse, aiLlmConfig.getModel(), elapsed(start), maxRetries), request);
    }

    @Override
    public AgentLlmResponse chatStream(AgentLlmRequest request, AgentStreamCallback callback)
    {
        long start = System.currentTimeMillis();
        if (!aiLlmConfig.isAvailable())
        {
            return withPromptMetadata(AgentLlmResponse.failure("CONFIG_UNAVAILABLE", aiLlmConfig.getValidationError(), null,
                    aiLlmConfig.getModel(), elapsed(start), 0), request);
        }
        if (request == null || isBlank(request.getUserPrompt()))
        {
            return withPromptMetadata(AgentLlmResponse.failure("INVALID_REQUEST", "用户提示词不能为空", null,
                    aiLlmConfig.getModel(), elapsed(start), 0), request);
        }

        String circuitKey = buildCircuitKey(request);
        AgentLlmResponse circuitOpen = buildCircuitOpenResponseIfNeeded(circuitKey, request, start);
        if (circuitOpen != null)
        {
            return circuitOpen;
        }

        int maxRetries = resolveMaxRetries(request);
        String lastError = null;
        String lastCode = "LLM_STREAM_ERROR";
        StringBuilder content = new StringBuilder();
        StringBuilder raw = new StringBuilder();
        for (int attempt = 0; attempt <= maxRetries; attempt++)
        {
            content.setLength(0);
            raw.setLength(0);
            try
            {
                HttpResponse<InputStream> response = httpClient().send(buildHttpRequest(request, true), HttpResponse.BodyHandlers.ofInputStream());
                if (response.statusCode() < 200 || response.statusCode() >= 300)
                {
                    lastCode = classifyHttpError(response.statusCode());
                    lastError = "LLM流式接口返回HTTP " + response.statusCode();
                    if (!isRetryableStatus(response.statusCode()))
                    {
                        break;
                    }
                    continue;
                }
                AtomicReference<String> finishReason = new AtomicReference<>();
                readStreamLines(response.body(), line -> handleStreamLine(line, raw, content, finishReason, callback));
                if (content.length() == 0)
                {
                    lastCode = "EMPTY_STREAM";
                    lastError = "LLM流式响应为空";
                    continue;
                }
                JSONObject json = request.isJsonMode() ? parseJsonObject(content.toString()) : null;
                if (request.isJsonMode() && json == null)
                {
                    lastCode = "PARSE_ERROR";
                    lastError = "LLM流式响应不是有效JSON";
                    continue;
                }
                recordLlmSuccess(circuitKey);
                AgentLlmResponse result = AgentLlmResponse.success(content.toString(), raw.toString(), json, aiLlmConfig.getModel(), elapsed(start), attempt);
                result.setErrorMessage(finishReason.get());
                return withPromptMetadata(result, request);
            }
            catch (Exception e)
            {
                lastCode = classifyException(e);
                lastError = e.getMessage();
                log.warn("Agent LLM流式调用失败: scenario={}, attempt={}, error={}",
                        request.getScenario(), attempt + 1, e.getMessage());
            }
        }
        recordLlmFailure(circuitKey, lastCode, lastError);
        return withPromptMetadata(AgentLlmResponse.failure(lastCode, lastError, raw.toString(), aiLlmConfig.getModel(), elapsed(start), maxRetries), request);
    }

    private AgentLlmResponse buildCircuitOpenResponseIfNeeded(String circuitKey, AgentLlmRequest request, long start)
    {
        CircuitState state = circuitStates.get(circuitKey);
        long now = System.currentTimeMillis();
        if (state == null || state.openedUntil <= now)
        {
            return null;
        }
        AgentLlmResponse response = AgentLlmResponse.failure(CIRCUIT_OPEN_CODE, CIRCUIT_OPEN_MESSAGE, null,
                aiLlmConfig.getModel(), elapsed(start), 0);
        return withPromptMetadata(response, request);
    }

    private void recordLlmSuccess(String circuitKey)
    {
        CircuitState state = circuitStates.get(circuitKey);
        if (state == null)
        {
            return;
        }
        state.consecutiveFailures.set(0);
        state.openedUntil = 0L;
        state.lastErrorCode = null;
        state.lastErrorMessage = null;
    }

    private void recordLlmFailure(String circuitKey, String errorCode, String errorMessage)
    {
        if (isBlank(circuitKey) || !isCircuitBreakerEligible(errorCode))
        {
            return;
        }
        CircuitState state = circuitStates.computeIfAbsent(circuitKey, key -> new CircuitState());
        int failures = state.consecutiveFailures.incrementAndGet();
        state.lastFailureAt = System.currentTimeMillis();
        state.lastErrorCode = errorCode;
        state.lastErrorMessage = errorMessage;
        if (failures >= CIRCUIT_FAILURE_THRESHOLD)
        {
            state.openedUntil = System.currentTimeMillis() + CIRCUIT_OPEN_MILLIS;
            log.warn("Agent LLM熔断打开: key={}, failures={}, errorCode={}, openedSeconds={}",
                    circuitKey, failures, errorCode, CIRCUIT_OPEN_MILLIS / 1000);
        }
    }

    private boolean isCircuitBreakerEligible(String errorCode)
    {
        return !"INVALID_REQUEST".equals(errorCode) && !"CONFIG_UNAVAILABLE".equals(errorCode);
    }

    private String buildCircuitKey(AgentLlmRequest request)
    {
        String scenario = request == null || isBlank(request.getScenario()) ? "default" : request.getScenario().trim();
        return safeKeyPart(aiLlmConfig.getProvider()) + "|" + safeKeyPart(aiLlmConfig.getModel()) + "|" + safeKeyPart(scenario);
    }

    private String safeKeyPart(String value)
    {
        return isBlank(value) ? "-" : value.trim().toLowerCase();
    }

    private AgentLlmResponse withPromptMetadata(AgentLlmResponse response, AgentLlmRequest request)
    {
        if (response == null || request == null)
        {
            return response;
        }
        response.setPromptTemplateKey(request.getPromptTemplateKey());
        response.setPromptTemplateVersion(request.getPromptTemplateVersion());
        response.setPromptTemplateFallback(request.isPromptTemplateFallback());
        return response;
    }

    private void readStreamLines(InputStream inputStream, Consumer<String> consumer) throws java.io.IOException
    {
        if (inputStream == null)
        {
            return;
        }
        try (InputStream stream = inputStream;
                InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8))
        {
            char[] chunk = new char[256];
            StringBuilder line = new StringBuilder();
            int read;
            while ((read = reader.read(chunk)) != -1)
            {
                for (int i = 0; i < read; i++)
                {
                    char current = chunk[i];
                    if (current == '\n')
                    {
                        consumer.accept(trimTrailingCarriageReturn(line.toString()));
                        line.setLength(0);
                    }
                    else
                    {
                        line.append(current);
                    }
                }
            }
            if (line.length() > 0)
            {
                consumer.accept(trimTrailingCarriageReturn(line.toString()));
            }
        }
    }

    private String trimTrailingCarriageReturn(String line)
    {
        if (line != null && line.endsWith("\r"))
        {
            return line.substring(0, line.length() - 1);
        }
        return line;
    }

    @Override
    public JSONObject parseJsonObject(String content)
    {
        if (isBlank(content))
        {
            return null;
        }
        String text = stripMarkdownFence(content.trim());
        try
        {
            return JSON.parseObject(text);
        }
        catch (Exception ignored)
        {
            String extracted = extractJsonObjectText(text);
            if (extracted == null)
            {
                return null;
            }
            try
            {
                return JSON.parseObject(extracted);
            }
            catch (Exception e)
            {
                return null;
            }
        }
    }

    @Override
    public Map<String, Object> getStatus()
    {
        Map<String, Object> status = new HashMap<>();
        status.put("enabled", aiLlmConfig.isEnabled());
        status.put("available", aiLlmConfig.isAvailable());
        status.put("provider", aiLlmConfig.getProvider());
        status.put("model", aiLlmConfig.getModel());
        status.put("apiUrl", aiLlmConfig.getApiUrl());
        status.put("timeout", aiLlmConfig.getTimeout());
        status.put("maxRetries", aiLlmConfig.getMaxRetries());
        status.put("maxTokens", aiLlmConfig.getMaxTokens());
        status.put("apiKeyConfigured", !isBlank(aiLlmConfig.getApiKey()));
        status.put("validationError", aiLlmConfig.getValidationError());
        status.put("thinkingSupported", aiLlmConfig.supportsThinking());
        status.put("thinkingEnabled", aiLlmConfig.getThinking() != null && aiLlmConfig.getThinking().isEnabled());
        status.put("circuitBreaker", buildCircuitBreakerStatus());
        return status;
    }

    private Map<String, Object> buildCircuitBreakerStatus()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("failureThreshold", CIRCUIT_FAILURE_THRESHOLD);
        data.put("openSeconds", CIRCUIT_OPEN_MILLIS / 1000);
        int openCount = 0;
        long now = System.currentTimeMillis();
        Map<String, Object> states = new HashMap<>();
        for (Map.Entry<String, CircuitState> entry : circuitStates.entrySet())
        {
            CircuitState state = entry.getValue();
            Map<String, Object> item = new HashMap<>();
            boolean open = state.openedUntil > now;
            if (open)
            {
                openCount++;
            }
            item.put("open", open);
            item.put("consecutiveFailures", state.consecutiveFailures.get());
            item.put("openedUntil", state.openedUntil);
            item.put("lastFailureAt", state.lastFailureAt);
            item.put("lastErrorCode", state.lastErrorCode);
            item.put("lastErrorMessage", state.lastErrorMessage);
            states.put(entry.getKey(), item);
        }
        data.put("openCount", openCount);
        data.put("states", states);
        return data;
    }

    private HttpClient httpClient()
    {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.max(1, aiLlmConfig.getTimeout())))
                .build();
    }

    private int resolveMaxRetries(AgentLlmRequest request)
    {
        if (request != null && request.getMaxRetries() != null)
        {
            return Math.max(0, request.getMaxRetries());
        }
        return Math.max(0, aiLlmConfig.getMaxRetries());
    }

    private int resolveTimeoutSeconds(AgentLlmRequest request)
    {
        if (request != null && request.getTimeoutSeconds() != null)
        {
            return Math.max(1, request.getTimeoutSeconds());
        }
        return Math.max(1, aiLlmConfig.getTimeout());
    }

    private HttpRequest buildHttpRequest(AgentLlmRequest request)
    {
        return buildHttpRequest(request, false);
    }

    private HttpRequest buildHttpRequest(AgentLlmRequest request, boolean stream)
    {
        JSONObject body = new JSONObject();
        body.put("model", aiLlmConfig.getModel());
        body.put("temperature", request.getTemperature() != null ? request.getTemperature() : aiLlmConfig.getTemperature());
        body.put("max_tokens", request.getMaxTokens() != null ? request.getMaxTokens() : aiLlmConfig.getMaxTokens());
        if (stream)
        {
            body.put("stream", true);
        }

        JSONArray messages = new JSONArray();
        if (!isBlank(request.getSystemPrompt()))
        {
            JSONObject systemMessage = new JSONObject();
            systemMessage.put("role", "system");
            systemMessage.put("content", request.getSystemPrompt());
            messages.add(systemMessage);
        }
        JSONObject userMessage = new JSONObject();
        userMessage.put("role", "user");
        userMessage.put("content", request.getUserPrompt());
        messages.add(userMessage);
        body.put("messages", messages);
        applyThinkingOptions(body, request);

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(aiLlmConfig.getApiUrl()))
                .timeout(Duration.ofSeconds(resolveTimeoutSeconds(request)))
                .header("Content-Type", "application/json")
                .header("Accept", stream ? "text/event-stream" : "application/json")
                .header("Authorization", "Bearer " + aiLlmConfig.getApiKey());
        return builder.POST(HttpRequest.BodyPublishers.ofString(body.toJSONString())).build();
    }

    private void applyThinkingOptions(JSONObject body, AgentLlmRequest request)
    {
        if (request == null || !aiLlmConfig.supportsThinking())
        {
            return;
        }
        boolean enabled = aiLlmConfig.shouldUseThinking(request.getScenario(), request.getThinkingMode(), request.getUserPrompt());
        JSONObject thinking = new JSONObject();
        thinking.put("type", enabled ? "enabled" : "disabled");
        body.put("thinking", thinking);
        if (enabled)
        {
            body.remove("temperature");
            body.put("reasoning_effort", aiLlmConfig.resolveReasoningEffort(
                    request.getScenario(), request.getThinkingMode(), request.getReasoningEffort(), request.getUserPrompt()));
        }
    }

    private void handleStreamLine(String line, StringBuilder raw, StringBuilder content, AtomicReference<String> finishReason,
            AgentStreamCallback callback)
    {
        if (line == null || line.trim().isEmpty())
        {
            return;
        }
        raw.append(line).append('\n');
        String text = line.trim();
        if (text.startsWith("data:"))
        {
            text = text.substring(5).trim();
        }
        if ("[DONE]".equals(text))
        {
            return;
        }
        JSONObject chunk;
        try
        {
            chunk = JSON.parseObject(text);
        }
        catch (Exception e)
        {
            return;
        }
        JSONArray choices = chunk.getJSONArray("choices");
        if (choices == null || choices.isEmpty())
        {
            return;
        }
        JSONObject first = choices.getJSONObject(0);
        String reason = first.getString("finish_reason");
        if (reason != null)
        {
            finishReason.set(reason);
        }
        JSONObject delta = first.getJSONObject("delta");
        if (delta == null)
        {
            return;
        }
        // Do not forward provider reasoning tokens to the browser. Public progress is generated by the service layer.
        String answerDelta = firstNonBlank(delta.getString("content"), delta.getString("text"));
        if (isBlank(answerDelta))
        {
            return;
        }
        content.append(answerDelta);
        if (callback != null)
        {
            callback.onEvent("answer_delta", answerDelta);
        }
    }

    private String extractMessageContent(String rawResponse)
    {
        JSONObject json = JSON.parseObject(rawResponse);
        JSONArray choices = json.getJSONArray("choices");
        if (choices == null || choices.isEmpty())
        {
            throw new IllegalArgumentException("LLM响应缺少choices");
        }
        JSONObject first = choices.getJSONObject(0);
        JSONObject message = first.getJSONObject("message");
        if (message == null)
        {
            throw new IllegalArgumentException("LLM响应缺少message");
        }
        return message.getString("content");
    }

    private String stripMarkdownFence(String text)
    {
        String result = text;
        if (result.startsWith("```"))
        {
            int firstLineEnd = result.indexOf('\n');
            if (firstLineEnd >= 0)
            {
                result = result.substring(firstLineEnd + 1);
            }
            if (result.endsWith("```"))
            {
                result = result.substring(0, result.length() - 3);
            }
        }
        return result.trim();
    }

    private String extractJsonObjectText(String text)
    {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start)
        {
            return null;
        }
        return text.substring(start, end + 1);
    }

    private String classifyHttpError(int statusCode)
    {
        if (statusCode == 401 || statusCode == 403) return "AUTH_ERROR";
        if (statusCode == 429) return "RATE_LIMIT";
        if (statusCode >= 500) return "SERVER_ERROR";
        return "HTTP_ERROR";
    }

    private boolean isRetryableStatus(int statusCode)
    {
        return statusCode == 429 || statusCode >= 500;
    }

    private String classifyException(Exception e)
    {
        String name = e.getClass().getSimpleName().toLowerCase();
        if (name.contains("timeout")) return "TIMEOUT";
        if (name.contains("connect")) return "NETWORK_ERROR";
        if (name.contains("parse") || e instanceof IllegalArgumentException) return "PARSE_ERROR";
        return "NETWORK_ERROR";
    }

    private long elapsed(long start)
    {
        return System.currentTimeMillis() - start;
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }

    private String firstNonBlank(String... values)
    {
        if (values == null)
        {
            return null;
        }
        for (String value : values)
        {
            if (!isBlank(value))
            {
                return value;
            }
        }
        return null;
    }
}
