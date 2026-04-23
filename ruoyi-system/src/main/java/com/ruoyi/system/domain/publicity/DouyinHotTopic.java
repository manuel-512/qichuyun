package com.ruoyi.system.domain.publicity;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 抖音热门话题对象 publicity_douyin_hot_topic
 * @author 阿然
 */
public class DouyinHotTopic extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;

    @Excel(name = "话题ID")
    private String topicId;

    @Excel(name = "话题名称")
    private String topicName;

    @Excel(name = "话题标签")
    private String topicTag;

    @Excel(name = "浏览量")
    private Long viewCount;

    @Excel(name = "视频数量")
    private Integer videoCount;

    @Excel(name = "热度分数")
    private BigDecimal heatScore;

    @Excel(name = "趋势类型", readConverterExp = "rising=上升,falling=下降,stable=平稳")
    private String trendType;

    @Excel(name = "趋势变化率(%)")
    private BigDecimal trendRate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date collectTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTopicId() {
        return topicId;
    }

    public void setTopicId(String topicId) {
        this.topicId = topicId;
    }

    public String getTopicName() {
        return topicName;
    }

    public void setTopicName(String topicName) {
        this.topicName = topicName;
    }

    public String getTopicTag() {
        return topicTag;
    }

    public void setTopicTag(String topicTag) {
        this.topicTag = topicTag;
    }

    public Long getViewCount() {
        return viewCount;
    }

    public void setViewCount(Long viewCount) {
        this.viewCount = viewCount;
    }

    public Integer getVideoCount() {
        return videoCount;
    }

    public void setVideoCount(Integer videoCount) {
        this.videoCount = videoCount;
    }

    public BigDecimal getHeatScore() {
        return heatScore;
    }

    public void setHeatScore(BigDecimal heatScore) {
        this.heatScore = heatScore;
    }

    public String getTrendType() {
        return trendType;
    }

    public void setTrendType(String trendType) {
        this.trendType = trendType;
    }

    public BigDecimal getTrendRate() {
        return trendRate;
    }

    public void setTrendRate(BigDecimal trendRate) {
        this.trendRate = trendRate;
    }

    public Date getCollectTime() {
        return collectTime;
    }

    public void setCollectTime(Date collectTime) {
        this.collectTime = collectTime;
    }
}
