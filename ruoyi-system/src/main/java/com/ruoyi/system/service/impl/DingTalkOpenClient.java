package com.ruoyi.system.service.impl;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.service.ISysConfigService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class DingTalkOpenClient
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    @Autowired
    private ISysConfigService configService;

    public JsonNode listAttendanceRecords(List<String> dingUserIds, Date beginTime, Date endTime)
    {
        ensureEnabled();
        if (dingUserIds == null || dingUserIds.isEmpty()) {
            throw new ServiceException("没有可同步的钉钉用户绑定");
        }
        ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("checkDateFrom", formatDingTalkTime(beginTime));
        body.put("checkDateTo", formatDingTalkTime(endTime));
        ArrayNode userIds = body.putArray("userIds");
        for (String dingUserId : dingUserIds) {
            if (StringUtils.isNotBlank(dingUserId)) {
                userIds.add(dingUserId.trim());
            }
        }
        return post("/attendance/listRecord", body);
    }

    public JsonNode listApprovalInstanceIds(String processCode, Date beginTime, Date endTime, Long cursor, Integer size)
    {
        ensureEnabled();
        ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("process_code", processCode);
        body.put("start_time", beginTime.getTime());
        body.put("end_time", endTime.getTime());
        body.put("cursor", cursor == null ? 0L : cursor);
        body.put("size", size == null ? 20 : size);
        return post("/topapi/processinstance/listids", body);
    }

    public JsonNode getApprovalInstance(String processInstanceId)
    {
        ensureEnabled();
        ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("process_instance_id", processInstanceId);
        return post("/topapi/processinstance/get", body);
    }

    public JsonNode getUserInfoByAuthCode(String authCode)
    {
        ensureEnabled();
        if (StringUtils.isBlank(authCode)) {
            throw new ServiceException("缂哄皯閽夐拤鍏嶇櫥 authCode");
        }
        ObjectNode body = OBJECT_MAPPER.createObjectNode();
        body.put("code", authCode);
        return post("/topapi/v2/user/getuserinfo", body);
    }

    public Map<String, Object> jsapiAuthConfig(String pageUrl)
    {
        ensureEnabled();
        if (StringUtils.isBlank(pageUrl)) {
            throw new ServiceException("缂哄皯閽夐拤 H5 椤甸潰 URL");
        }
        String nonceStr = UUID.randomUUID().toString().replace("-", "");
        long timeStamp = System.currentTimeMillis() / 1000;
        String ticket = jsapiTicket();
        String plain = "jsapi_ticket=" + ticket
            + "&noncestr=" + nonceStr
            + "&timestamp=" + timeStamp
            + "&url=" + pageUrl;

        Map<String, Object> result = new HashMap<>();
        result.put("corpId", StringUtils.trimToEmpty(configService.selectConfigByKey("dingtalk_corp_id")));
        result.put("agentId", StringUtils.trimToEmpty(configService.selectConfigByKey("dingtalk_agent_id")));
        result.put("nonceStr", nonceStr);
        result.put("timeStamp", timeStamp);
        result.put("signature", sha1(plain));
        result.put("url", pageUrl);
        return result;
    }

    private JsonNode post(String path, JsonNode body)
    {
        try {
            String token = accessToken();
            String url = baseUrl() + path + "?access_token=" + url(token);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(OBJECT_MAPPER.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonNode root = OBJECT_MAPPER.readTree(response.body());
            int errcode = root.path("errcode").asInt(0);
            if (response.statusCode() >= 400 || errcode != 0) {
                throw new ServiceException("钉钉接口调用失败: " + root.path("errmsg").asText(response.body()));
            }
            return root;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("钉钉接口调用异常: " + e.getMessage());
        }
    }

    private String accessToken()
    {
        try {
            String appKey = requiredConfig("dingtalk_app_key");
            String appSecret = requiredConfig("dingtalk_app_secret");
            String url = baseUrl() + "/gettoken?appkey=" + url(appKey) + "&appsecret=" + url(appSecret);
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonNode root = OBJECT_MAPPER.readTree(response.body());
            int errcode = root.path("errcode").asInt(0);
            if (response.statusCode() >= 400 || errcode != 0) {
                throw new ServiceException("获取钉钉 access_token 失败: " + root.path("errmsg").asText(response.body()));
            }
            String token = root.path("access_token").asText("");
            if (StringUtils.isBlank(token)) {
                throw new ServiceException("钉钉 access_token 为空");
            }
            return token;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("获取钉钉 access_token 异常: " + e.getMessage());
        }
    }

    private String jsapiTicket()
    {
        try {
            String url = baseUrl() + "/get_jsapi_ticket?access_token=" + url(accessToken());
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            JsonNode root = OBJECT_MAPPER.readTree(response.body());
            int errcode = root.path("errcode").asInt(0);
            if (response.statusCode() >= 400 || errcode != 0) {
                throw new ServiceException("鑾峰彇閽夐拤 jsapi_ticket 澶辫触: " + root.path("errmsg").asText(response.body()));
            }
            String ticket = root.path("ticket").asText(root.path("jsapi_ticket").asText(""));
            if (StringUtils.isBlank(ticket)) {
                throw new ServiceException("閽夐拤 jsapi_ticket 涓虹┖");
            }
            return ticket;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ServiceException("鑾峰彇閽夐拤 jsapi_ticket 寮傚父: " + e.getMessage());
        }
    }

    private String sha1(String value)
    {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte item : bytes) {
                builder.append(String.format("%02x", item));
            }
            return builder.toString();
        } catch (Exception e) {
            throw new ServiceException("鐢熸垚閽夐拤 JSAPI 绛惧悕澶辫触: " + e.getMessage());
        }
    }

    private void ensureEnabled()
    {
        String enabled = configService.selectConfigByKey("dingtalk_attendance_enabled");
        if (!isTruthy(enabled)) {
            throw new ServiceException("钉钉考勤同步未启用，请先配置 dingtalk_attendance_enabled=true");
        }
    }

    private String baseUrl()
    {
        return StringUtils.defaultIfBlank(configService.selectConfigByKey("dingtalk_api_base_url"), "https://oapi.dingtalk.com");
    }

    private String requiredConfig(String key)
    {
        String value = configService.selectConfigByKey(key);
        if (StringUtils.isBlank(value)) {
            throw new ServiceException("缺少钉钉配置: " + key);
        }
        return value.trim();
    }

    private String formatDingTalkTime(Date date)
    {
        if (date == null) {
            throw new ServiceException("同步时间不能为空");
        }
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
    }

    private String url(String value)
    {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private boolean isTruthy(String value)
    {
        String text = StringUtils.trimToEmpty(value);
        return "true".equalsIgnoreCase(text) || "1".equals(text) || "yes".equalsIgnoreCase(text);
    }
}
