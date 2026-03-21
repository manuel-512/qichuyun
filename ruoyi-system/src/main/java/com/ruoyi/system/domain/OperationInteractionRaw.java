package com.ruoyi.system.domain;

import java.util.Date;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 互动原始数据对象 operation_interaction_raw
 *
 * @author 阿然
 */
public class OperationInteractionRaw extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long channelAccountId;

    private String platformPostId;

    private String platformInteractionId;

    private String pullBatchNo;

    private String interactionType;

    private String userOpenId;

    private String userName;

    private String interactionContent;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date interactionTime;

    private String isValid;

    private String aiStatus;

    private String cleanContent;

    private String entityTags;

    private String languageCode;

    private String industryTags;

    private String preprocessStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date preprocessTime;

    private String ruleStatus;

    private String ruleTags;

    private String contactFlag;

    private String spamFlag;

    private String modelStatus;

    private String modelCategory;

    private BigDecimal modelConfidence;

    private String invalidReason;

    private String scoreStatus;

    private Integer intentScore;

    private String intentLevel;

    private String reasonTags;

    private String reviewStatus;

    private String reviewResult;

    private String reviewNote;

    private String reviewBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date reviewTime;

    private String leadState;

    private String leadStateReason;

    private String leadStateEvidence;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date leadStateTime;

    private String slaWarningType;

    private Integer overdueHours;

    private String remindTargets;

    private String phoneFollowResult;

    private String phoneFailReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date nextFollowTime;

    private String phoneFollowBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date phoneFollowTime;

    private Long dealCustomerId;

    private String dealCustomerName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date dealTime;

    private BigDecimal dealAmount;

    private String dealRemark;

    private String dealFeedbackBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date dealFeedbackTime;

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

    public String getPlatformInteractionId()
    {
        return platformInteractionId;
    }

    public void setPlatformInteractionId(String platformInteractionId)
    {
        this.platformInteractionId = platformInteractionId;
    }

    public String getPullBatchNo()
    {
        return pullBatchNo;
    }

    public void setPullBatchNo(String pullBatchNo)
    {
        this.pullBatchNo = pullBatchNo;
    }

    public String getInteractionType()
    {
        return interactionType;
    }

    public void setInteractionType(String interactionType)
    {
        this.interactionType = interactionType;
    }

    public String getUserOpenId()
    {
        return userOpenId;
    }

    public void setUserOpenId(String userOpenId)
    {
        this.userOpenId = userOpenId;
    }

    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    public String getInteractionContent()
    {
        return interactionContent;
    }

    public void setInteractionContent(String interactionContent)
    {
        this.interactionContent = interactionContent;
    }

    public Date getInteractionTime()
    {
        return interactionTime;
    }

    public void setInteractionTime(Date interactionTime)
    {
        this.interactionTime = interactionTime;
    }

    public String getIsValid()
    {
        return isValid;
    }

    public void setIsValid(String isValid)
    {
        this.isValid = isValid;
    }

    public String getAiStatus()
    {
        return aiStatus;
    }

    public void setAiStatus(String aiStatus)
    {
        this.aiStatus = aiStatus;
    }

    public String getRawJson()
    {
        return rawJson;
    }

    public void setRawJson(String rawJson)
    {
        this.rawJson = rawJson;
    }

    public String getCleanContent()
    {
        return cleanContent;
    }

    public void setCleanContent(String cleanContent)
    {
        this.cleanContent = cleanContent;
    }

    public String getEntityTags()
    {
        return entityTags;
    }

    public void setEntityTags(String entityTags)
    {
        this.entityTags = entityTags;
    }

    public String getLanguageCode()
    {
        return languageCode;
    }

    public void setLanguageCode(String languageCode)
    {
        this.languageCode = languageCode;
    }

    public String getIndustryTags()
    {
        return industryTags;
    }

    public void setIndustryTags(String industryTags)
    {
        this.industryTags = industryTags;
    }

    public String getPreprocessStatus()
    {
        return preprocessStatus;
    }

    public void setPreprocessStatus(String preprocessStatus)
    {
        this.preprocessStatus = preprocessStatus;
    }

    public Date getPreprocessTime()
    {
        return preprocessTime;
    }

    public void setPreprocessTime(Date preprocessTime)
    {
        this.preprocessTime = preprocessTime;
    }

    public String getRuleStatus()
    {
        return ruleStatus;
    }

    public void setRuleStatus(String ruleStatus)
    {
        this.ruleStatus = ruleStatus;
    }

    public String getRuleTags()
    {
        return ruleTags;
    }

    public void setRuleTags(String ruleTags)
    {
        this.ruleTags = ruleTags;
    }

    public String getContactFlag()
    {
        return contactFlag;
    }

    public void setContactFlag(String contactFlag)
    {
        this.contactFlag = contactFlag;
    }

    public String getSpamFlag()
    {
        return spamFlag;
    }

    public void setSpamFlag(String spamFlag)
    {
        this.spamFlag = spamFlag;
    }

    public String getModelStatus()
    {
        return modelStatus;
    }

    public void setModelStatus(String modelStatus)
    {
        this.modelStatus = modelStatus;
    }

    public String getModelCategory()
    {
        return modelCategory;
    }

    public void setModelCategory(String modelCategory)
    {
        this.modelCategory = modelCategory;
    }

    public BigDecimal getModelConfidence()
    {
        return modelConfidence;
    }

    public void setModelConfidence(BigDecimal modelConfidence)
    {
        this.modelConfidence = modelConfidence;
    }

    public String getInvalidReason()
    {
        return invalidReason;
    }

    public void setInvalidReason(String invalidReason)
    {
        this.invalidReason = invalidReason;
    }

    public String getScoreStatus()
    {
        return scoreStatus;
    }

    public void setScoreStatus(String scoreStatus)
    {
        this.scoreStatus = scoreStatus;
    }

    public Integer getIntentScore()
    {
        return intentScore;
    }

    public void setIntentScore(Integer intentScore)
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

    public String getReasonTags()
    {
        return reasonTags;
    }

    public void setReasonTags(String reasonTags)
    {
        this.reasonTags = reasonTags;
    }

    public String getReviewStatus()
    {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus)
    {
        this.reviewStatus = reviewStatus;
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

    public String getLeadState()
    {
        return leadState;
    }

    public void setLeadState(String leadState)
    {
        this.leadState = leadState;
    }

    public String getLeadStateReason()
    {
        return leadStateReason;
    }

    public void setLeadStateReason(String leadStateReason)
    {
        this.leadStateReason = leadStateReason;
    }

    public String getLeadStateEvidence()
    {
        return leadStateEvidence;
    }

    public void setLeadStateEvidence(String leadStateEvidence)
    {
        this.leadStateEvidence = leadStateEvidence;
    }

    public Date getLeadStateTime()
    {
        return leadStateTime;
    }

    public void setLeadStateTime(Date leadStateTime)
    {
        this.leadStateTime = leadStateTime;
    }

    public String getSlaWarningType()
    {
        return slaWarningType;
    }

    public void setSlaWarningType(String slaWarningType)
    {
        this.slaWarningType = slaWarningType;
    }

    public Integer getOverdueHours()
    {
        return overdueHours;
    }

    public void setOverdueHours(Integer overdueHours)
    {
        this.overdueHours = overdueHours;
    }

    public String getRemindTargets()
    {
        return remindTargets;
    }

    public void setRemindTargets(String remindTargets)
    {
        this.remindTargets = remindTargets;
    }

    public String getPhoneFollowResult()
    {
        return phoneFollowResult;
    }

    public void setPhoneFollowResult(String phoneFollowResult)
    {
        this.phoneFollowResult = phoneFollowResult;
    }

    public String getPhoneFailReason()
    {
        return phoneFailReason;
    }

    public void setPhoneFailReason(String phoneFailReason)
    {
        this.phoneFailReason = phoneFailReason;
    }

    public Date getNextFollowTime()
    {
        return nextFollowTime;
    }

    public void setNextFollowTime(Date nextFollowTime)
    {
        this.nextFollowTime = nextFollowTime;
    }

    public String getPhoneFollowBy()
    {
        return phoneFollowBy;
    }

    public void setPhoneFollowBy(String phoneFollowBy)
    {
        this.phoneFollowBy = phoneFollowBy;
    }

    public Date getPhoneFollowTime()
    {
        return phoneFollowTime;
    }

    public void setPhoneFollowTime(Date phoneFollowTime)
    {
        this.phoneFollowTime = phoneFollowTime;
    }

    public Long getDealCustomerId()
    {
        return dealCustomerId;
    }

    public void setDealCustomerId(Long dealCustomerId)
    {
        this.dealCustomerId = dealCustomerId;
    }

    public String getDealCustomerName()
    {
        return dealCustomerName;
    }

    public void setDealCustomerName(String dealCustomerName)
    {
        this.dealCustomerName = dealCustomerName;
    }

    public Date getDealTime()
    {
        return dealTime;
    }

    public void setDealTime(Date dealTime)
    {
        this.dealTime = dealTime;
    }

    public BigDecimal getDealAmount()
    {
        return dealAmount;
    }

    public void setDealAmount(BigDecimal dealAmount)
    {
        this.dealAmount = dealAmount;
    }

    public String getDealRemark()
    {
        return dealRemark;
    }

    public void setDealRemark(String dealRemark)
    {
        this.dealRemark = dealRemark;
    }

    public String getDealFeedbackBy()
    {
        return dealFeedbackBy;
    }

    public void setDealFeedbackBy(String dealFeedbackBy)
    {
        this.dealFeedbackBy = dealFeedbackBy;
    }

    public Date getDealFeedbackTime()
    {
        return dealFeedbackTime;
    }

    public void setDealFeedbackTime(Date dealFeedbackTime)
    {
        this.dealFeedbackTime = dealFeedbackTime;
    }
}
