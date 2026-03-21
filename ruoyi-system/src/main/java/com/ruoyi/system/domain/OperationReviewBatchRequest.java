package com.ruoyi.system.domain;

import java.util.List;

/**
 * 批量复核请求
 *
 * @author 阿然
 */
public class OperationReviewBatchRequest
{
    private List<Long> ids;

    private String reviewResult;

    private String reviewNote;

    public List<Long> getIds()
    {
        return ids;
    }

    public void setIds(List<Long> ids)
    {
        this.ids = ids;
    }

    public String getReviewResult()
    {
        return reviewResult;
    }

    public void setReviewResult(String reviewResult)
    {
        this.reviewResult = reviewResult;
    }

    public String getReviewNote()
    {
        return reviewNote;
    }

    public void setReviewNote(String reviewNote)
    {
        this.reviewNote = reviewNote;
    }
}
