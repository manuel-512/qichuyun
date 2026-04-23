package com.ruoyi.system.utils.douyin;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.http.MediaType;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.http.HttpUtils;
import com.ruoyi.system.config.PublicityDouyinConfig;
import com.ruoyi.system.domain.publicity.DouyinAuthToken;

/**
 * Douyin Open Platform API client (minimal wrappers).
 */
@Component
public class DouyinOpenApiClient {

    private final PublicityDouyinConfig config;

    public DouyinOpenApiClient(PublicityDouyinConfig config) {
        this.config = config;
    }

    public String buildAuthUrl(String state) {
        if (StringUtils.isEmpty(config.getClientKey())) {
            throw new IllegalStateException("Douyin client_key is not configured");
        }
        if (StringUtils.isEmpty(resolveRedirectUri())) {
            throw new IllegalStateException("Douyin redirect_uri is not configured");
        }
        Map<String, String> params = new LinkedHashMap<>();
        params.put("client_key", config.getClientKey());
        params.put("response_type", "code");
        params.put("scope", StringUtils.isNotEmpty(config.getScope()) ? config.getScope() : "user_info");
        params.put("state", StringUtils.isNotEmpty(state) ? state : "state");
        params.put("redirect_uri", resolveRedirectUri());
        return joinUrl(config.getAuthUrl(), toQuery(params));
    }

    public DouyinAuthToken exchangeCode(String code) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("client_key", config.getClientKey());
        params.put("client_secret", config.getClientSecret());
        params.put("code", code);
        params.put("grant_type", "authorization_code");
        JSONObject data = postForData(config.getTokenUrl(), params);
        return mapToken(data);
    }

    public DouyinAuthToken refreshToken(String refreshToken) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("client_key", config.getClientKey());
        params.put("refresh_token", refreshToken);
        params.put("grant_type", "refresh_token");
        JSONObject data = postForData(config.getRefreshUrl(), params);
        return mapToken(data);
    }

    public JSONObject getUserInfo(String accessToken, String openId) {
        Map<String, String> headers = buildAccessTokenHeaders(accessToken);
        try {
            return postForData(config.getUserInfoUrl(), "{}", MediaType.APPLICATION_JSON_VALUE, headers);
        } catch (RuntimeException primaryEx) {
            Map<String, String> legacyParams = new LinkedHashMap<>();
            legacyParams.put("access_token", accessToken);
            if (StringUtils.isNotEmpty(openId)) {
                legacyParams.put("open_id", openId);
            }
            try {
                return getForData(config.getUserInfoUrl(), legacyParams);
            } catch (RuntimeException ignored) {
                throw primaryEx;
            }
        }
    }

    public JSONObject getVideoList(String accessToken, String openId, Long cursor, Integer count) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("open_id", openId);
        if (cursor != null) {
            params.put("cursor", String.valueOf(cursor));
        }
        if (count != null) {
            params.put("count", String.valueOf(count));
        }
        Map<String, String> headers = buildAccessTokenHeaders(accessToken);
        try {
            return getForData(config.getVideoListUrl(), params, headers);
        } catch (RuntimeException primaryEx) {
            params.put("access_token", accessToken);
            try {
                return getForData(config.getVideoListUrl(), params);
            } catch (RuntimeException ignored) {
                throw primaryEx;
            }
        }
    }

    public JSONObject getVideoData(String accessToken, String openId, String itemIds) {
        Map<String, String> headers = buildAccessTokenHeaders(accessToken);
        JSONObject body = new JSONObject();
        if (StringUtils.isNotEmpty(openId)) {
            body.put("open_id", openId);
        }
        body.put("item_ids", toJsonArray(itemIds));
        try {
            return postForData(config.getVideoDataUrl(), body.toJSONString(), MediaType.APPLICATION_JSON_VALUE, headers);
        } catch (RuntimeException primaryEx) {
            Map<String, String> legacyParams = new LinkedHashMap<>();
            legacyParams.put("access_token", accessToken);
            legacyParams.put("open_id", openId);
            legacyParams.put("item_ids", itemIds);
            try {
                return getForData(config.getVideoDataUrl(), legacyParams);
            } catch (RuntimeException ignored) {
                throw primaryEx;
            }
        }
    }

    public JSONObject getCommentList(String accessToken, String openId, String itemId, Long cursor, Integer count) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("open_id", openId);
        params.put("item_id", itemId);
        if (cursor != null) {
            params.put("cursor", String.valueOf(cursor));
        }
        if (count != null) {
            params.put("count", String.valueOf(count));
        }
        Map<String, String> headers = buildAccessTokenHeaders(accessToken);
        RuntimeException primaryEx = null;
        for (String commentUrl : resolveCommentUrls()) {
            if (StringUtils.isEmpty(commentUrl)) {
                continue;
            }
            try {
                return getForData(commentUrl, params, headers);
            } catch (RuntimeException ex) {
                if (primaryEx == null) {
                    primaryEx = ex;
                }
            }
        }

        params.put("access_token", accessToken);
        for (String commentUrl : resolveCommentUrls()) {
            if (StringUtils.isEmpty(commentUrl)) {
                continue;
            }
            try {
                return getForData(commentUrl, params);
            } catch (RuntimeException ignored) {
                // try next url
            }
        }
        throw primaryEx != null ? primaryEx : new IllegalStateException("Douyin comment api call failed");
    }

    private String resolveRedirectUri() {
        if (StringUtils.isNotEmpty(config.getRedirectUri())) {
            return config.getRedirectUri();
        }
        return "";
    }

    private String joinUrl(String base, String query) {
        if (StringUtils.isEmpty(base)) {
            return "";
        }
        String separator = base.contains("?") ? "&" : "?";
        return base + separator + query;
    }

    private JSONObject getForData(String url, Map<String, String> params) {
        String response = HttpUtils.sendGet(url, toQuery(params));
        return extractData(response);
    }

    private JSONObject getForData(String url, Map<String, String> params, Map<String, String> headers) {
        String response = HttpUtils.sendGet(url, toQuery(params), StandardCharsets.UTF_8.name(), headers);
        return extractData(response);
    }

    private JSONObject postForData(String url, Map<String, String> params) {
        String response = HttpUtils.sendPost(url, toQuery(params));
        return extractData(response);
    }

    private JSONObject postForData(String url, String body, String contentType, Map<String, String> headers) {
        String response = HttpUtils.sendPost(url, body, contentType, headers);
        return extractData(response);
    }

    private JSONObject extractData(String response) {
        if (StringUtils.isEmpty(response)) {
            throw new IllegalStateException("Douyin API empty response");
        }
        JSONObject json = JSON.parseObject(response);
        if (json == null) {
            throw new IllegalStateException("Douyin API invalid json");
        }
        Integer errorCode = firstNonNull(json.getInteger("error_code"), json.getInteger("errno"));
        if (errorCode != null && errorCode != 0) {
            String message = firstNonEmpty(json.getString("description"), json.getString("message"), json.getString("errmsg"));
            throw new IllegalStateException("Douyin API error " + errorCode + ": " + firstNonEmpty(message, "unknown error"));
        }
        if (json.containsKey("data")) {
            return json.getJSONObject("data");
        }
        return json;
    }

    private DouyinAuthToken mapToken(JSONObject data) {
        if (data == null) {
            return null;
        }
        DouyinAuthToken token = new DouyinAuthToken();
        token.setAccessToken(data.getString("access_token"));
        token.setRefreshToken(data.getString("refresh_token"));
        token.setOpenId(data.getString("open_id"));
        token.setUnionId(data.getString("union_id"));
        token.setScope(data.getString("scope"));
        token.setExpiresIn(data.getInteger("expires_in"));
        if (token.getExpiresIn() != null) {
            token.setExpireTime(new java.util.Date(System.currentTimeMillis() + token.getExpiresIn() * 1000L));
        }
        return token;
    }

    private String toQuery(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (StringUtils.isEmpty(entry.getValue())) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append("&");
            }
            sb.append(encode(entry.getKey()))
              .append("=")
              .append(encode(entry.getValue()));
        }
        return sb.toString();
    }

    private String encode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            return value;
        }
    }

    private Map<String, String> buildAccessTokenHeaders(String accessToken) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("access-token", accessToken);
        headers.put("Content-Type", MediaType.APPLICATION_JSON_VALUE);
        return headers;
    }

    private JSONArray toJsonArray(String rawItemIds) {
        JSONArray array = new JSONArray();
        if (StringUtils.isEmpty(rawItemIds)) {
            return array;
        }
        Arrays.stream(rawItemIds.split(","))
            .map(String::trim)
            .filter(StringUtils::isNotEmpty)
            .forEach(array::add);
        return array;
    }

    private String[] resolveCommentUrls() {
        String preferred = "item".equalsIgnoreCase(config.getCommentApiType())
            ? config.getItemCommentListUrl()
            : config.getVideoCommentListUrl();
        String fallback = "item".equalsIgnoreCase(config.getCommentApiType())
            ? config.getVideoCommentListUrl()
            : config.getItemCommentListUrl();
        return new String[] { preferred, fallback };
    }

    private Integer firstNonNull(Integer... values) {
        for (Integer value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String firstNonEmpty(String... values) {
        for (String value : values) {
            if (StringUtils.isNotEmpty(value)) {
                return value;
            }
        }
        return null;
    }
}
