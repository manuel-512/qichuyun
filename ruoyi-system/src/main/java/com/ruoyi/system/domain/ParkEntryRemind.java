package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 成交档案提醒对象 park_entry_remind
 */
public class ParkEntryRemind
{
    private Long id;
    private Long orderId;
    private String stepCode;
    private String remindType;
    private String remindLevel;
    private String remindTitle;
    private String remindContent;
    private String status;
    private Long handlerId;
    private String handlerName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date handleTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public String getStepCode() { return stepCode; }
    public void setStepCode(String stepCode) { this.stepCode = stepCode; }
    public String getRemindType() { return remindType; }
    public void setRemindType(String remindType) { this.remindType = remindType; }
    public String getRemindLevel() { return remindLevel; }
    public void setRemindLevel(String remindLevel) { this.remindLevel = remindLevel; }
    public String getRemindTitle() { return remindTitle; }
    public void setRemindTitle(String remindTitle) { this.remindTitle = remindTitle; }
    public String getRemindContent() { return remindContent; }
    public void setRemindContent(String remindContent) { this.remindContent = remindContent; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getHandlerId() { return handlerId; }
    public void setHandlerId(Long handlerId) { this.handlerId = handlerId; }
    public String getHandlerName() { return handlerName; }
    public void setHandlerName(String handlerName) { this.handlerName = handlerName; }
    public Date getHandleTime() { return handleTime; }
    public void setHandleTime(Date handleTime) { this.handleTime = handleTime; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
