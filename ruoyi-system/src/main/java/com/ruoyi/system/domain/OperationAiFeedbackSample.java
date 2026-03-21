package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 模型训练样本沉淀
 *
 * @author 阿然
 */
public class OperationAiFeedbackSample
{
    private Long id;

    private Long interactionId;

    private String cleanContent;

    private String predictedLevel;

    private String reviewResult;

    private String reviewBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getInteractionId()
    {
        return interactionId;
    }

    public void setInteractionId(Long interactionId)
    {
        this.interactionId = interactionId;
    }

    public String getCleanContent()
    {
        return cleanContent;
    }

    public void setCleanContent(String cleanContent)
    {
        this.cleanContent = cleanContent;
    }

    public String getPredictedLevel()
    {
        return predictedLevel;
    }

    public void setPredictedLevel(String predictedLevel)
    {
        this.predictedLevel = predictedLevel;
    }

    public String getReviewResult()
    {
        return reviewResult;
    }

    public void setReviewResult(String reviewResult)
    {
        this.reviewResult = reviewResult;
    }

    public String getReviewBy()
    {
        return reviewBy;
    }

    public void setReviewBy(String reviewBy)
    {
        this.reviewBy = reviewBy;
    }

    public Date getReviewTime()
    {
        return reviewTime;
    }

    public void setReviewTime(Date reviewTime)
    {
        this.reviewTime = reviewTime;
    }
}
