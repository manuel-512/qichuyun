package com.ruoyi.system.domain;

import java.math.BigDecimal;

/**
 * 模型分类结果对象
 *
 * @author 阿然
 */
public class OperationModelClassifyResult
{
    private String category;

    private BigDecimal confidence;

    private String invalidFlag;

    private String invalidReason;

    public String getCategory()
    {
        return category;
    }

    public void setCategory(String category)
    {
        this.category = category;
    }

    public BigDecimal getConfidence()
    {
        return confidence;
    }

    public void setConfidence(BigDecimal confidence)
    {
        this.confidence = confidence;
    }

    public String getInvalidFlag()
    {
        return invalidFlag;
    }

    public void setInvalidFlag(String invalidFlag)
    {
        this.invalidFlag = invalidFlag;
    }

    public String getInvalidReason()
    {
        return invalidReason;
    }

    public void setInvalidReason(String invalidReason)
    {
        this.invalidReason = invalidReason;
    }
}
