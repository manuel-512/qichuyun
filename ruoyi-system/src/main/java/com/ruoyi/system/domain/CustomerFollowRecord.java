package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 客户跟进记录对象 customer_follow_record
 *
 * @author 伊甸
 * @date 2026-02-20
 */
public class CustomerFollowRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 客户ID（关联customer_info.id） */
    @Excel(name = "客户ID", readConverterExp = "关=联customer_info.id")
    private Long customerId;

    /** 跟进方式（0电话/1拜访/2其他） */
    @Excel(name = "跟进方式", readConverterExp = "0=电话/1=拜访/2=其他")
    private Integer followType;

    /** 客情（文字段落，可包含时间信息） */
    private String customerSituation;

    /** 跟进内容 */
    private String followContent;

    /** 从客情中提取的日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "从客情中提取的日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date extractedDate;

    /** 下次跟进时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "下次跟进时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date nextFollowTime;

    /** 附件URL */
    private String attachmentUrl;

    /** 跟进人ID（关联sys_user.user_id） */
    @Excel(name = "跟进人ID", readConverterExp = "关=联sys_user.user_id")
    private Long followBy;

    /** 登记时招商专员展示名（历史快照，对齐客户 follower 解析后的姓名） */
    private String followerSnapshot;

    /** 跟进时间（从客情中提取或系统时间） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "跟进时间", readConverterExp = "从=客情中提取或系统时间")
    private Date followTime;

    /** 客户状态（临时字段，用于在创建跟进记录时同步更新客户状态，不存储到数据库） */
    private Integer customerStatus;

    /** 意向度（临时字段，用于编辑时同步更新到客户信息表，不存储到跟进记录表） */
    private String intention;

    /** Agent待办ID（临时字段，用于完成待办闭环，不存储到数据库） */
    private Long agentTodoId;

    /** Agent采纳日志ID（临时字段，用于后续审计关联，不存储到数据库） */
    private Long agentActionLogId;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }

    public void setCustomerId(Long customerId)
    {
        this.customerId = customerId;
    }

    public Long getCustomerId()
    {
        return customerId;
    }

    public void setFollowType(Integer followType)
    {
        this.followType = followType;
    }

    public Integer getFollowType()
    {
        return followType;
    }

    public void setCustomerSituation(String customerSituation)
    {
        this.customerSituation = customerSituation;
    }

    public String getCustomerSituation()
    {
        return customerSituation;
    }

    public void setFollowContent(String followContent)
    {
        this.followContent = followContent;
    }

    public String getFollowContent()
    {
        return followContent;
    }

    public void setExtractedDate(Date extractedDate)
    {
        this.extractedDate = extractedDate;
    }

    public Date getExtractedDate()
    {
        return extractedDate;
    }

    public void setNextFollowTime(Date nextFollowTime)
    {
        this.nextFollowTime = nextFollowTime;
    }

    public Date getNextFollowTime()
    {
        return nextFollowTime;
    }

    public void setAttachmentUrl(String attachmentUrl)
    {
        this.attachmentUrl = attachmentUrl;
    }

    public String getAttachmentUrl()
    {
        return attachmentUrl;
    }

    public void setFollowBy(Long followBy)
    {
        this.followBy = followBy;
    }

    public Long getFollowBy()
    {
        return followBy;
    }

    public void setFollowerSnapshot(String followerSnapshot)
    {
        this.followerSnapshot = followerSnapshot;
    }

    public String getFollowerSnapshot()
    {
        return followerSnapshot;
    }

    public void setFollowTime(Date followTime)
    {
        this.followTime = followTime;
    }

    public Date getFollowTime()
    {
        return followTime;
    }

    public void setCustomerStatus(Integer customerStatus)
    {
        this.customerStatus = customerStatus;
    }

    public Integer getCustomerStatus()
    {
        return customerStatus;
    }

    public void setIntention(String intention)
    {
        this.intention = intention;
    }

    public String getIntention()
    {
        return intention;
    }

    public void setAgentTodoId(Long agentTodoId)
    {
        this.agentTodoId = agentTodoId;
    }

    public Long getAgentTodoId()
    {
        return agentTodoId;
    }

    public void setAgentActionLogId(Long agentActionLogId)
    {
        this.agentActionLogId = agentActionLogId;
    }

    public Long getAgentActionLogId()
    {
        return agentActionLogId;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("customerId", getCustomerId())
            .append("followType", getFollowType())
            .append("customerSituation", getCustomerSituation())
            .append("followContent", getFollowContent())
            .append("extractedDate", getExtractedDate())
            .append("nextFollowTime", getNextFollowTime())
            .append("attachmentUrl", getAttachmentUrl())
            .append("followBy", getFollowBy())
            .append("followerSnapshot", getFollowerSnapshot())
            .append("followTime", getFollowTime())
            .append("agentTodoId", getAgentTodoId())
            .append("agentActionLogId", getAgentActionLogId())
            .toString();
    }
}
