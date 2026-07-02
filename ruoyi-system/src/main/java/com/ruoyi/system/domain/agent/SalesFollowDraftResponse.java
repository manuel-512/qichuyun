package com.ruoyi.system.domain.agent;

import java.util.ArrayList;
import java.util.List;

/**
 * Sales follow draft response.
 */
public class SalesFollowDraftResponse
{
    private boolean success;
    private Long runId;
    private String runNo;
    private Long conversationId;
    private String conversationNo;
    private String draftContent;
    private String customerSituation;
    private String followType;
    private String nextPlan;
    private String nextFollowTimeText;
    private String suggestedScript;
    private List<String> risks = new ArrayList<>();
    private List<String> evidenceFields = new ArrayList<>();
    private List<String> missingInfo = new ArrayList<>();
    private List<String> manualCheckItems = new ArrayList<>();
    private String confidenceLevel;
    private String errorCode;
    private String errorMessage;
    private String modelName;
    private long latencyMs;

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public Long getRunId() { return runId; }
    public void setRunId(Long runId) { this.runId = runId; }
    public String getRunNo() { return runNo; }
    public void setRunNo(String runNo) { this.runNo = runNo; }
    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public String getConversationNo() { return conversationNo; }
    public void setConversationNo(String conversationNo) { this.conversationNo = conversationNo; }
    public String getDraftContent() { return draftContent; }
    public void setDraftContent(String draftContent) { this.draftContent = draftContent; }
    public String getCustomerSituation() { return customerSituation; }
    public void setCustomerSituation(String customerSituation) { this.customerSituation = customerSituation; }
    public String getFollowType() { return followType; }
    public void setFollowType(String followType) { this.followType = followType; }
    public String getNextPlan() { return nextPlan; }
    public void setNextPlan(String nextPlan) { this.nextPlan = nextPlan; }
    public String getNextFollowTimeText() { return nextFollowTimeText; }
    public void setNextFollowTimeText(String nextFollowTimeText) { this.nextFollowTimeText = nextFollowTimeText; }
    public String getSuggestedScript() { return suggestedScript; }
    public void setSuggestedScript(String suggestedScript) { this.suggestedScript = suggestedScript; }
    public List<String> getRisks() { return risks; }
    public void setRisks(List<String> risks) { this.risks = risks; }
    public List<String> getEvidenceFields() { return evidenceFields; }
    public void setEvidenceFields(List<String> evidenceFields) { this.evidenceFields = evidenceFields; }
    public List<String> getMissingInfo() { return missingInfo; }
    public void setMissingInfo(List<String> missingInfo) { this.missingInfo = missingInfo; }
    public List<String> getManualCheckItems() { return manualCheckItems; }
    public void setManualCheckItems(List<String> manualCheckItems) { this.manualCheckItems = manualCheckItems; }
    public String getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(String confidenceLevel) { this.confidenceLevel = confidenceLevel; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public long getLatencyMs() { return latencyMs; }
    public void setLatencyMs(long latencyMs) { this.latencyMs = latencyMs; }
}
