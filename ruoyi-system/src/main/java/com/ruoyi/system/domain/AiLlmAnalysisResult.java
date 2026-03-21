package com.ruoyi.system.domain;

import java.util.List;

/**
 * AI大模型分析结果（LLM返回的结构化数据）
 *
 * @author 阿然
 */
public class AiLlmAnalysisResult
{
    /** 分类: consult/compare/clear_demand/invalid */
    private String category;

    /** 分类置信度 0.0-1.0 */
    private double confidence;

    /** 意向评分 0-100 */
    private int intentScore;

    /** 意向等级 A/B/C */
    private String intentLevel;

    /** 识别到的企业名称 */
    private String companyName;

    /** 识别到的电话号码 */
    private String contactPhone;

    /** 识别到的微信号 */
    private String contactWechat;

    /** 关键需求点 */
    private List<String> keyDemands;

    /** 行业判断 */
    private String industry;

    /** 地区判断 */
    private String region;

    /** 是否垃圾信息 */
    private boolean spam;

    /** 垃圾原因 */
    private String spamReason;

    /** 判断依据标签列表 */
    private List<String> reasonTags;

    /** 一句话摘要 */
    private String summary;

    /** 是否来自LLM（true=LLM分析结果，false=规则引擎回退结果） */
    private boolean fromLlm;

    /** 原始LLM响应文本（调试用） */
    private String rawResponse;

    public String getCategory()
    {
        return category;
    }

    public void setCategory(String category)
    {
        this.category = category;
    }

    public double getConfidence()
    {
        return confidence;
    }

    public void setConfidence(double confidence)
    {
        this.confidence = confidence;
    }

    public int getIntentScore()
    {
        return intentScore;
    }

    public void setIntentScore(int intentScore)
    {
        this.intentScore = intentScore;
    }

    public String getIntentLevel()
    {
        return intentLevel;
    }

    public void setIntentLevel(String intentLevel)
    {
        this.intentLevel = intentLevel;
    }

    public String getCompanyName()
    {
        return companyName;
    }

    public void setCompanyName(String companyName)
    {
        this.companyName = companyName;
    }

    public String getContactPhone()
    {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone)
    {
        this.contactPhone = contactPhone;
    }

    public String getContactWechat()
    {
        return contactWechat;
    }

    public void setContactWechat(String contactWechat)
    {
        this.contactWechat = contactWechat;
    }

    public List<String> getKeyDemands()
    {
        return keyDemands;
    }

    public void setKeyDemands(List<String> keyDemands)
    {
        this.keyDemands = keyDemands;
    }

    public String getIndustry()
    {
        return industry;
    }

    public void setIndustry(String industry)
    {
        this.industry = industry;
    }

    public String getRegion()
    {
        return region;
    }

    public void setRegion(String region)
    {
        this.region = region;
    }

    public boolean isSpam()
    {
        return spam;
    }

    public void setSpam(boolean spam)
    {
        this.spam = spam;
    }

    public String getSpamReason()
    {
        return spamReason;
    }

    public void setSpamReason(String spamReason)
    {
        this.spamReason = spamReason;
    }

    public List<String> getReasonTags()
    {
        return reasonTags;
    }

    public void setReasonTags(List<String> reasonTags)
    {
        this.reasonTags = reasonTags;
    }

    public String getSummary()
    {
        return summary;
    }

    public void setSummary(String summary)
    {
        this.summary = summary;
    }

    public boolean isFromLlm()
    {
        return fromLlm;
    }

    public void setFromLlm(boolean fromLlm)
    {
        this.fromLlm = fromLlm;
    }

    public String getRawResponse()
    {
        return rawResponse;
    }

    public void setRawResponse(String rawResponse)
    {
        this.rawResponse = rawResponse;
    }
}
