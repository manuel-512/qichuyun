package com.ruoyi.web.service;

import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

@Service
public class CallAiAnalysisService {

    @Value("${ai.llm.api-url}")
    private String apiUrl;

    @Value("${ai.llm.api-key}")
    private String apiKey;

    @Value("${ai.llm.model}")
    private String model;

    public JSONObject analyzeCall(String callContent) {
        try {
            String prompt = "请分析以下销售与客户的通话内容，从以下维度分析：\n" +
                    "1. 客户意向度评分（0-100）\n" +
                    "2. 客户当前阶段（初步接触/需求确认/方案讨论/谈判阶段/成交阶段）\n" +
                    "3. 客户情绪（积极/中性/消极/犹豫）\n" +
                    "4. 关键需求点（列出3-5个）\n" +
                    "5. 客户异议点（如有）\n" +
                    "6. 下一步行动建议\n\n" +
                    "通话内容：\n" + callContent + "\n\n" +
                    "请以JSON格式返回，格式如下：\n" +
                    "{\"intentScore\":80,\"stage\":\"需求确认\",\"emotion\":\"积极\",\"keyNeeds\":[\"价格优惠\",\"配置对比\"],\"objections\":[\"价格偏高\"],\"nextAction\":\"周末安排试驾\"}";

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

            HttpEntity<String> entity = new HttpEntity<>(requestBody.toJSONString(), headers);
            ResponseEntity<String> response = restTemplate.exchange(apiUrl, HttpMethod.POST, entity, String.class);

            JSONObject result = JSONObject.parseObject(response.getBody());
            String content = result.getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content");

            return JSONObject.parseObject(content);
        } catch (Exception e) {
            JSONObject fallback = new JSONObject();
            fallback.put("intentScore", 50);
            fallback.put("stage", "待分析");
            fallback.put("emotion", "中性");
            fallback.put("error", e.getMessage());
            return fallback;
        }
    }
}
