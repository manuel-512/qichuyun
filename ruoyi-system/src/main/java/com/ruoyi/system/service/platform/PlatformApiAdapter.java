package com.ruoyi.system.service.platform;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 多平台API适配器接口
 * 统一微信公众号/微信视频号/抖音等平台的数据拉取能力
 *
 * @author 阿然
 */
public interface PlatformApiAdapter
{
    /**
     * 获取渠道类型标识
     */
    String getChannelType();

    /**
     * 使用 appId + appSecret 获取 access_token
     *
     * @return access_token字符串
     */
    String getAccessToken(String appId, String appSecret);

    /**
     * 使用 refresh_token 刷新 access_token
     *
     * @return 新的access_token
     */
    String refreshAccessToken(String appId, String refreshToken);

    /**
     * 拉取内容列表（文章/视频）
     *
     * @param accessToken 访问令牌
     * @param offset      偏移量
     * @param count       数量（平台通常限制20条）
     * @return 内容数据列表
     */
    List<ContentData> pullContents(String accessToken, int offset, int count);

    /**
     * 拉取互动数据（评论/私信）
     *
     * @param accessToken 访问令牌
     * @param contentId   内容ID（为null则拉取全部最新）
     * @param offset      偏移量
     * @param count       数量
     * @return 互动数据列表
     */
    List<InteractionData> pullInteractions(String accessToken, String contentId, int offset, int count);

    /**
     * 拉取统计数据
     *
     * @param accessToken 访问令牌
     * @param startDate   开始日期
     * @param endDate     结束日期
     * @return 统计数据（key-value形式）
     */
    Map<String, Object> pullStats(String accessToken, Date startDate, Date endDate);

    /**
     * 检测当前token是否有效
     */
    boolean isTokenValid(String accessToken);

    // ========== 内部数据结构 ==========

    /**
     * 统一的内容数据结构
     */
    class ContentData
    {
        private String platformPostId;
        private String contentType; // article / video / short_video
        private String title;
        private String description;
        private String coverUrl;
        private Date publishTime;
        private long impressionCnt;
        private long viewCnt;
        private long likeCnt;
        private long favoriteCnt;
        private long shareCnt;
        private long commentCnt;
        private long dmCnt;
        private String rawJson;

        public String getPlatformPostId() { return platformPostId; }
        public void setPlatformPostId(String platformPostId) { this.platformPostId = platformPostId; }
        public String getContentType() { return contentType; }
        public void setContentType(String contentType) { this.contentType = contentType; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getCoverUrl() { return coverUrl; }
        public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
        public Date getPublishTime() { return publishTime; }
        public void setPublishTime(Date publishTime) { this.publishTime = publishTime; }
        public long getImpressionCnt() { return impressionCnt; }
        public void setImpressionCnt(long impressionCnt) { this.impressionCnt = impressionCnt; }
        public long getViewCnt() { return viewCnt; }
        public void setViewCnt(long viewCnt) { this.viewCnt = viewCnt; }
        public long getLikeCnt() { return likeCnt; }
        public void setLikeCnt(long likeCnt) { this.likeCnt = likeCnt; }
        public long getFavoriteCnt() { return favoriteCnt; }
        public void setFavoriteCnt(long favoriteCnt) { this.favoriteCnt = favoriteCnt; }
        public long getShareCnt() { return shareCnt; }
        public void setShareCnt(long shareCnt) { this.shareCnt = shareCnt; }
        public long getCommentCnt() { return commentCnt; }
        public void setCommentCnt(long commentCnt) { this.commentCnt = commentCnt; }
        public long getDmCnt() { return dmCnt; }
        public void setDmCnt(long dmCnt) { this.dmCnt = dmCnt; }
        public String getRawJson() { return rawJson; }
        public void setRawJson(String rawJson) { this.rawJson = rawJson; }
    }

    /**
     * 统一的互动数据结构
     */
    class InteractionData
    {
        private String platformInteractionId;
        private String platformPostId;
        private String interactionType; // comment / dm / like / favorite / share
        private String userOpenId;
        private String userName;
        private String userAvatar;
        private String content;
        private Date interactionTime;
        private String rawJson;

        public String getPlatformInteractionId() { return platformInteractionId; }
        public void setPlatformInteractionId(String platformInteractionId) { this.platformInteractionId = platformInteractionId; }
        public String getPlatformPostId() { return platformPostId; }
        public void setPlatformPostId(String platformPostId) { this.platformPostId = platformPostId; }
        public String getInteractionType() { return interactionType; }
        public void setInteractionType(String interactionType) { this.interactionType = interactionType; }
        public String getUserOpenId() { return userOpenId; }
        public void setUserOpenId(String userOpenId) { this.userOpenId = userOpenId; }
        public String getUserName() { return userName; }
        public void setUserName(String userName) { this.userName = userName; }
        public String getUserAvatar() { return userAvatar; }
        public void setUserAvatar(String userAvatar) { this.userAvatar = userAvatar; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Date getInteractionTime() { return interactionTime; }
        public void setInteractionTime(Date interactionTime) { this.interactionTime = interactionTime; }
        public String getRawJson() { return rawJson; }
        public void setRawJson(String rawJson) { this.rawJson = rawJson; }
    }
}
