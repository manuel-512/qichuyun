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
 * 微信公众号API适配器
 * 文档: https://developers.weixin.qq.com/doc/offiaccount/Getting_Started/Overview.html
 *
 * @author 阿然
 */
@Component
public class WechatMpApiAdapter implements PlatformApiAdapter
{
    private static final Logger log = LoggerFactory.getLogger(WechatMpApiAdapter.class);

    private static final String BASE_URL = "https://api.weixin.qq.com";
    private static final String TOKEN_URL = BASE_URL + "/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s";
    private static final String MATERIAL_BATCH_URL = BASE_URL + "/cgi-bin/material/batchget_material?access_token=%s";
    private static final String USER_SUMMARY_URL = BASE_URL + "/datacube/getusersummary?access_token=%s";
    private static final String ARTICLE_SUMMARY_URL = BASE_URL + "/datacube/getarticlesummary?access_token=%s";
    private static final String MESSAGE_LIST_URL = BASE_URL + "/cgi-bin/message/mass/get?access_token=%s";
    private static final String COMMENT_OPEN_URL = BASE_URL + "/cgi-bin/comment/list?access_token=%s";

    private final HttpClient httpClient;

    public WechatMpApiAdapter()
    {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public String getChannelType()
    {
        return "wechat_mp";
    }

    @Override
    public String getAccessToken(String appId, String appSecret)
    {
        try
        {
            String url = String.format(TOKEN_URL, appId, appSecret);
            String response = httpGet(url);
            JSONObject json = JSON.parseObject(response);

            if (json.containsKey("access_token"))
            {
                log.info("微信公众号Token获取成功, appId={}", appId);
                return json.getString("access_token");
            }

            int errcode = json.getIntValue("errcode");
            String errmsg = json.getString("errmsg");
            throw new RuntimeException("微信Token获取失败: errcode=" + errcode + ", errmsg=" + errmsg);
        }
        catch (RuntimeException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new RuntimeException("微信Token请求异常: " + e.getMessage(), e);
        }
    }

    @Override
    public String refreshAccessToken(String appId, String refreshToken)
    {
        // 微信公众号的access_token通过appId+appSecret直接获取，不走refresh_token机制
        // 这里refreshToken参数实际传入的是appSecret
        return getAccessToken(appId, refreshToken);
    }

    @Override
    public List<ContentData> pullContents(String accessToken, int offset, int count)
    {
        List<ContentData> result = new ArrayList<>();
        try
        {
            String url = String.format(MATERIAL_BATCH_URL, accessToken);

            JSONObject body = new JSONObject();
            body.put("type", "news");
            body.put("offset", offset);
            body.put("count", Math.min(count, 20)); // 微信限制最多20

            String response = httpPost(url, body.toJSONString());
            JSONObject json = JSON.parseObject(response);

            if (json.containsKey("errcode") && json.getIntValue("errcode") != 0)
            {
                log.warn("微信拉取素材失败: {}", json.getString("errmsg"));
                return result;
            }

            JSONArray items = json.getJSONArray("item");
            if (items == null)
            {
                return result;
            }

            for (int i = 0; i < items.size(); i++)
            {
                JSONObject item = items.getJSONObject(i);
                ContentData content = new ContentData();
                content.setPlatformPostId(item.getString("media_id"));
                content.setContentType("article");

                // 解析图文内容
                JSONObject contentObj = item.getJSONObject("content");
                if (contentObj != null)
                {
                    long createTime = contentObj.getLongValue("create_time");
                    content.setPublishTime(new Date(createTime * 1000));

                    JSONArray newsItems = contentObj.getJSONArray("news_item");
                    if (newsItems != null && !newsItems.isEmpty())
                    {
                        JSONObject firstArticle = newsItems.getJSONObject(0);
                        content.setTitle(firstArticle.getString("title"));
                        content.setDescription(firstArticle.getString("digest"));
                        content.setCoverUrl(firstArticle.getString("thumb_url"));
                    }
                }

                content.setRawJson(item.toJSONString());
                result.add(content);
            }

            log.info("微信公众号拉取内容 {} 条, offset={}", result.size(), offset);
        }
        catch (Exception e)
        {
            log.error("微信公众号拉取内容失败", e);
        }
        return result;
    }

    @Override
    public List<InteractionData> pullInteractions(String accessToken, String contentId, int offset, int count)
    {
        List<InteractionData> result = new ArrayList<>();
        try
        {
            // 使用评论接口获取文章评论
            if (contentId == null || contentId.isEmpty())
            {
                log.warn("微信公众号拉取评论需要指定内容ID(msg_data_id)");
                return result;
            }

            String url = String.format(COMMENT_OPEN_URL, accessToken);

            JSONObject body = new JSONObject();
            body.put("msg_data_id", Long.parseLong(contentId));
            body.put("index", 0);
            body.put("begin", offset);
            body.put("count", Math.min(count, 50)); // 微信限制最多50
            body.put("type", 0); // 0=普通评论

            String response = httpPost(url, body.toJSONString());
            JSONObject json = JSON.parseObject(response);

            if (json.containsKey("errcode") && json.getIntValue("errcode") != 0)
            {
                log.warn("微信拉取评论失败: errcode={}, errmsg={}",
                        json.getIntValue("errcode"), json.getString("errmsg"));
                return result;
            }

            JSONArray comments = json.getJSONArray("comment");
            if (comments == null)
            {
                return result;
            }

            for (int i = 0; i < comments.size(); i++)
            {
                JSONObject comment = comments.getJSONObject(i);
                InteractionData interaction = new InteractionData();
                interaction.setPlatformInteractionId("cmt_" + contentId + "_" + (offset + i));
                interaction.setPlatformPostId(contentId);
                interaction.setInteractionType("comment");
                interaction.setUserOpenId(comment.getString("openid"));

                // 评论内容
                interaction.setContent(comment.getString("content"));

                long createTime = comment.getLongValue("create_time");
                interaction.setInteractionTime(new Date(createTime * 1000));

                interaction.setRawJson(comment.toJSONString());
                result.add(interaction);
            }

            log.info("微信公众号拉取评论 {} 条, contentId={}", result.size(), contentId);
        }
        catch (Exception e)
        {
            log.error("微信公众号拉取评论失败", e);
        }
        return result;
    }

    @Override
    public Map<String, Object> pullStats(String accessToken, Date startDate, Date endDate)
    {
        Map<String, Object> stats = new HashMap<>();
        try
        {
            // 用户分析
            String userUrl = String.format(USER_SUMMARY_URL, accessToken);
            JSONObject userBody = new JSONObject();
            userBody.put("begin_date", formatDate(startDate));
            userBody.put("end_date", formatDate(endDate));
            String userResponse = httpPost(userUrl, userBody.toJSONString());
            JSONObject userJson = JSON.parseObject(userResponse);
            JSONArray userList = userJson.getJSONArray("list");
            if (userList != null)
            {
                long totalNew = 0;
                long totalCancel = 0;
                for (int i = 0; i < userList.size(); i++)
                {
                    JSONObject item = userList.getJSONObject(i);
                    totalNew += item.getLongValue("new_user");
                    totalCancel += item.getLongValue("cancel_user");
                }
                stats.put("new_followers", totalNew);
                stats.put("cancel_followers", totalCancel);
                stats.put("net_followers", totalNew - totalCancel);
            }

            // 图文分析
            String articleUrl = String.format(ARTICLE_SUMMARY_URL, accessToken);
            String articleResponse = httpPost(articleUrl, userBody.toJSONString());
            JSONObject articleJson = JSON.parseObject(articleResponse);
            JSONArray articleList = articleJson.getJSONArray("list");
            if (articleList != null)
            {
                long totalRead = 0;
                long totalShare = 0;
                long totalLike = 0;
                for (int i = 0; i < articleList.size(); i++)
                {
                    JSONObject item = articleList.getJSONObject(i);
                    totalRead += item.getLongValue("int_page_read_count");
                    totalShare += item.getLongValue("share_count");
                    totalLike += item.getLongValue("add_to_fav_count");
                }
                stats.put("total_read", totalRead);
                stats.put("total_share", totalShare);
                stats.put("total_fav", totalLike);
            }

            log.info("微信公众号拉取统计完成, keys={}", stats.keySet());
        }
        catch (Exception e)
        {
            log.error("微信公众号拉取统计失败", e);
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
            // 调用一个轻量接口验证token有效性
            String url = BASE_URL + "/cgi-bin/getcallbackip?access_token=" + accessToken;
            String response = httpGet(url);
            JSONObject json = JSON.parseObject(response);
            return !json.containsKey("errcode") || json.getIntValue("errcode") == 0;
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

    private String formatDate(Date date)
    {
        if (date == null)
        {
            return "";
        }
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
        return sdf.format(date);
    }
}
