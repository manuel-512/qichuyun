package com.ruoyi.system.service.platform;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 抖音开放平台API适配器
 * 文档: https://developer.open-douyin.com/docs/resource/zh-CN/dop/develop/openapi/
 *
 * @author 阿然
 */
@Component
public class DouyinApiAdapter implements PlatformApiAdapter
{
    private static final Logger log = LoggerFactory.getLogger(DouyinApiAdapter.class);

    private static final String BASE_URL = "https://open.douyin.com";
    private static final String TOKEN_URL = BASE_URL + "/oauth/client_token/";
    private static final String REFRESH_TOKEN_URL = BASE_URL + "/oauth/refresh_token/";
    private static final String VIDEO_LIST_URL = BASE_URL + "/api/douyin/v1/video/video_list/";
    private static final String COMMENT_LIST_URL = BASE_URL + "/api/douyin/v1/video/comment/list/";
    private static final String DATA_FANS_URL = BASE_URL + "/api/douyin/v1/data/external/user/fans/";
    private static final String DATA_ITEM_URL = BASE_URL + "/api/douyin/v1/data/external/item/base/";

    private final HttpClient httpClient;

    public DouyinApiAdapter()
    {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public String getChannelType()
    {
        return "douyin";
    }

    @Override
    public String getAccessToken(String clientKey, String clientSecret)
    {
        try
        {
            JSONObject body = new JSONObject();
            body.put("client_key", clientKey);
            body.put("client_secret", clientSecret);
            body.put("grant_type", "client_credential");

            String response = httpPost(TOKEN_URL, body.toJSONString());
            JSONObject json = JSON.parseObject(response);
            JSONObject data = json.getJSONObject("data");

            if (data != null && data.containsKey("access_token"))
            {
                log.info("抖音Token获取成功, clientKey={}", clientKey);
                return data.getString("access_token");
            }

            String errorMsg = data != null ? data.getString("description") : "未知错误";
            throw new RuntimeException("抖音Token获取失败: " + errorMsg);
        }
        catch (RuntimeException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new RuntimeException("抖音Token请求异常: " + e.getMessage(), e);
        }
    }

    @Override
    public String refreshAccessToken(String clientKey, String refreshToken)
    {
        try
        {
            JSONObject body = new JSONObject();
            body.put("client_key", clientKey);
            body.put("refresh_token", refreshToken);
            body.put("grant_type", "refresh_token");

            String response = httpPost(REFRESH_TOKEN_URL, body.toJSONString());
            JSONObject json = JSON.parseObject(response);
            JSONObject data = json.getJSONObject("data");

            if (data != null && data.containsKey("access_token"))
            {
                log.info("抖音Token刷新成功");
                return data.getString("access_token");
            }

            String errorMsg = data != null ? data.getString("description") : "未知错误";
            throw new RuntimeException("抖音Token刷新失败: " + errorMsg);
        }
        catch (RuntimeException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new RuntimeException("抖音Token刷新异常: " + e.getMessage(), e);
        }
    }

    @Override
    public List<ContentData> pullContents(String accessToken, int offset, int count)
    {
        List<ContentData> result = new ArrayList<>();
        try
        {
            String url = VIDEO_LIST_URL + "?access_token=" + accessToken + "&cursor=" + offset + "&count=" + Math.min(count, 20);
            String response = httpGet(url);
            JSONObject json = JSON.parseObject(response);
            JSONObject data = json.getJSONObject("data");

            if (data == null || data.getIntValue("error_code") != 0)
            {
                log.warn("抖音拉取视频失败: {}", data != null ? data.getString("description") : "null");
                return result;
            }

            JSONArray list = data.getJSONArray("list");
            if (list == null)
            {
                return result;
            }

            for (int i = 0; i < list.size(); i++)
            {
                JSONObject item = list.getJSONObject(i);
                ContentData content = new ContentData();
                content.setPlatformPostId(item.getString("item_id"));
                content.setContentType(item.getBooleanValue("is_top") ? "video" : "short_video");
                content.setTitle(item.getString("title"));
                content.setCoverUrl(item.getString("cover"));

                long createTime = item.getLongValue("create_time");
                content.setPublishTime(new Date(createTime * 1000));

                // 统计数据
                JSONObject statistics = item.getJSONObject("statistics");
                if (statistics != null)
                {
                    content.setViewCnt(statistics.getLongValue("play_count"));
                    content.setLikeCnt(statistics.getLongValue("digg_count"));
                    content.setCommentCnt(statistics.getLongValue("comment_count"));
                    content.setShareCnt(statistics.getLongValue("share_count"));
                    content.setFavoriteCnt(statistics.getLongValue("collect_count"));
                }

                content.setRawJson(item.toJSONString());
                result.add(content);
            }

            log.info("抖音拉取视频 {} 条, offset={}", result.size(), offset);
        }
        catch (Exception e)
        {
            log.error("抖音拉取视频失败", e);
        }
        return result;
    }

    @Override
    public List<InteractionData> pullInteractions(String accessToken, String contentId, int offset, int count)
    {
        List<InteractionData> result = new ArrayList<>();
        try
        {
            if (contentId == null || contentId.isEmpty())
            {
                log.warn("抖音拉取评论需要指定视频item_id");
                return result;
            }

            String url = COMMENT_LIST_URL + "?access_token=" + accessToken
                    + "&item_id=" + contentId + "&cursor=" + offset + "&count=" + Math.min(count, 50);
            String response = httpGet(url);
            JSONObject json = JSON.parseObject(response);
            JSONObject data = json.getJSONObject("data");

            if (data == null || data.getIntValue("error_code") != 0)
            {
                log.warn("抖音拉取评论失败: {}", data != null ? data.getString("description") : "null");
                return result;
            }

            JSONArray list = data.getJSONArray("list");
            if (list == null)
            {
                return result;
            }

            for (int i = 0; i < list.size(); i++)
            {
                JSONObject comment = list.getJSONObject(i);
                InteractionData interaction = new InteractionData();
                interaction.setPlatformInteractionId(comment.getString("comment_id"));
                interaction.setPlatformPostId(contentId);
                interaction.setInteractionType("comment");
                interaction.setUserOpenId(comment.getString("comment_user_id"));

                // 评论内容
                interaction.setContent(comment.getString("content"));

                long createTime = comment.getLongValue("create_time");
                interaction.setInteractionTime(new Date(createTime * 1000));

                interaction.setRawJson(comment.toJSONString());
                result.add(interaction);
            }

            log.info("抖音拉取评论 {} 条, contentId={}", result.size(), contentId);
        }
        catch (Exception e)
        {
            log.error("抖音拉取评论失败", e);
        }
        return result;
    }

    @Override
    public Map<String, Object> pullStats(String accessToken, Date startDate, Date endDate)
    {
        Map<String, Object> stats = new HashMap<>();
        try
        {
            // 粉丝数据
            String fansUrl = DATA_FANS_URL + "?access_token=" + accessToken + "&date_type=7";
            String fansResponse = httpGet(fansUrl);
            JSONObject fansJson = JSON.parseObject(fansResponse);
            JSONObject fansData = fansJson.getJSONObject("data");
            if (fansData != null && fansData.getIntValue("error_code") == 0)
            {
                JSONObject result = fansData.getJSONObject("result");
                if (result != null)
                {
                    stats.put("total_fans", result.getLongValue("total_fans_count"));
                    stats.put("new_fans", result.getLongValue("new_fans_count"));
                }
            }
        }
        catch (Exception e)
        {
            log.error("抖音拉取统计失败", e);
        }
        return stats;
    }

    @Override
    public boolean isTokenValid(String accessToken)
    {
        if (accessToken == null || accessToken.isEmpty())
        {
            return false;
        }
        try
        {
            String url = VIDEO_LIST_URL + "?access_token=" + accessToken + "&cursor=0&count=1";
            String response = httpGet(url);
            JSONObject json = JSON.parseObject(response);
            JSONObject data = json.getJSONObject("data");
            return data != null && data.getIntValue("error_code") == 0;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    // ========== HTTP工具方法 ==========

    private String httpGet(String url) throws Exception
    {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return response.body();
    }

    private String httpPost(String url, String jsonBody) throws Exception
    {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(15))
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return response.body();
    }
}
