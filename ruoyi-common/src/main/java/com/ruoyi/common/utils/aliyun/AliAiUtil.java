package com.ruoyi.common.utils.aliyun;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 阿里云通义千问AI工具类
 */
@Component
public class AliAiUtil {

    @Value("${aliyun.ai.apiKey}")
    private String apiKey;

    @Value("${aliyun.ai.model}")
    private String model;

    private static final String API_URL = "https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation";

    /**
     * AI分析通话内容
     */
    public String analyzeCallContent(String transcriptText) throws Exception {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .build();

        // 构建提示词
        String prompt = buildPrompt(transcriptText);

        return callAiApi(client, prompt);
    }

    /**
     * 生成通话摘要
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

        return callAiApi(client, prompt);
    }

    /**
     * 调用AI API
     */
    private String callAiApi(OkHttpClient client, String prompt) throws Exception {

        // 构建请求体
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", model);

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

        // 发送请求
        RequestBody body = RequestBody.create(
                requestBody.toJSONString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(API_URL)
                .post(body)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            String result = response.body().string();
            System.out.println("AI API 原始响应: " + result);

            if (!response.isSuccessful()) {
                throw new Exception("AI分析请求失败: " + response.code() + ", 响应: " + result);
            }

            JSONObject resultJson = JSON.parseObject(result);

            // 检查是否有错误
            if (resultJson.containsKey("code") && !resultJson.getString("code").equals("Success")) {
                String errorMsg = resultJson.getString("message");
                throw new Exception("AI API 返回错误: " + errorMsg);
            }

            // 解析AI返回的结果
            JSONObject output = resultJson.getJSONObject("output");
            if (output == null) {
                throw new Exception("AI 响应中没有 output 字段");
            }

            String aiResponse = output.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content");

            return aiResponse;
        }
    }

    /**
     * 构建分析提示词
     */
    private String buildPrompt(String transcriptText) {
        return "请分析以下销售通话内容，并以JSON格式返回分析结果：\n\n" +
                "通话内容：\n" + transcriptText + "\n\n" +
                "请返回以下JSON格式的分析结果：\n" +
                "{\n" +
                "  \"score\": 客户意向度评分(0-100),\n" +
                "  \"stage\": \"当前阶段(初步接触/意向阶段/商务洽谈/签约阶段)\",\n" +
                "  \"emotion\": \"客户情绪(积极/中立/消极)\",\n" +
                "  \"key_info\": [\n" +
                "    {\"label\": \"信息类型\", \"value\": \"具体内容\"}\n" +
                "  ],\n" +
                "  \"next_action\": {\n" +
                "    \"action\": \"下一步行动建议\",\n" +
                "    \"deadline\": \"建议时间\",\n" +
                "    \"priority\": \"优先级(high/medium/low)\"\n" +
                "  },\n" +
                "  \"suggestion\": \"跟进建议\"\n" +
                "}\n\n" +
                "只返回JSON，不要其他说明文字。";
    }
}
