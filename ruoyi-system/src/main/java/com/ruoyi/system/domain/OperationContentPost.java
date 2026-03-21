package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 内容主数据对象 operation_content_post
 *
 * @author 阿然
 */
public class OperationContentPost extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long channelAccountId;

    private String platformPostId;

    private String pullBatchNo;

    private String contentType;

    private String title;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date publishTime;

    private Long impressionCnt;

    private Long viewCnt;

    private Long likeCnt;

    private Long favoriteCnt;

    private Long shareCnt;

    private Long commentCnt;

    private Long dmCnt;

    private String rawJson;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getChannelAccountId()
    {
        return channelAccountId;
    }

    public void setChannelAccountId(Long channelAccountId)
    {
        this.channelAccountId = channelAccountId;
    }

    public String getPlatformPostId()
    {
        return platformPostId;
    }

    public void setPlatformPostId(String platformPostId)
    {
        this.platformPostId = platformPostId;
    }

    public String getPullBatchNo()
    {
        return pullBatchNo;
    }

    public void setPullBatchNo(String pullBatchNo)
    {
        this.pullBatchNo = pullBatchNo;
    }

    public String getContentType()
    {
        return contentType;
    }

    public void setContentType(String contentType)
    {
        this.contentType = contentType;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public Date getPublishTime()
    {
        return publishTime;
    }

    public void setPublishTime(Date publishTime)
    {
        this.publishTime = publishTime;
    }

    public Long getImpressionCnt()
    {
        return impressionCnt;
    }

    public void setImpressionCnt(Long impressionCnt)
    {
        this.impressionCnt = impressionCnt;
    }

    public Long getViewCnt()
    {
        return viewCnt;
    }

    public void setViewCnt(Long viewCnt)
    {
        this.viewCnt = viewCnt;
    }

    public Long getLikeCnt()
    {
        return likeCnt;
    }

    public void setLikeCnt(Long likeCnt)
    {
        this.likeCnt = likeCnt;
    }

    public Long getFavoriteCnt()
    {
        return favoriteCnt;
    }

    public void setFavoriteCnt(Long favoriteCnt)
    {
        this.favoriteCnt = favoriteCnt;
    }

    public Long getShareCnt()
    {
        return shareCnt;
    }

    public void setShareCnt(Long shareCnt)
    {
        this.shareCnt = shareCnt;
    }

    public Long getCommentCnt()
    {
        return commentCnt;
    }

    public void setCommentCnt(Long commentCnt)
    {
        this.commentCnt = commentCnt;
    }

    public Long getDmCnt()
    {
        return dmCnt;
    }

    public void setDmCnt(Long dmCnt)
    {
        this.dmCnt = dmCnt;
    }

    public String getRawJson()
    {
        return rawJson;
    }

    public void setRawJson(String rawJson)
    {
        this.rawJson = rawJson;
    }
}
