package com.ruoyi.system.domain.agent;

import java.util.ArrayList;
import java.util.List;

/**
 * Sales Agent chat response.
 */
public class SalesAgentChatResponse
{
    private boolean success;
    private Long runId;
    private String runNo;
    private Long conversationId;
    private String conversationNo;
    private String answer;
    private List<String> suggestions = new ArrayList<>();
    private String intent;
    private String toolName;
    private Object toolResult;
    private Object pendingAction;
    private SalesFollowDraftResponse draft;
    private List<String> evidenceFields = new ArrayList<>();
    private List<String> missingInfo = new ArrayList<>();
    private List<String> manualCheckItems = new ArrayList<>();
    private List<String> riskWarnings = new ArrayList<>();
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
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public List<String> getSuggestions() { return suggestions; }
    public void setSuggestions(List<String> suggestions) { this.suggestions = suggestions; }
    public String getIntent() { return intent; }
    public void setIntent(String intent) { this.intent = intent; }
    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }
    public Object getToolResult() { return toolResult; }
    public void setToolResult(Object toolResult) { this.toolResult = toolResult; }
    public Object getPendingAction() { return pendingAction; }
    public void setPendingAction(Object pendingAction) { this.pendingAction = pendingAction; }
    public SalesFollowDraftResponse getDraft() { return draft; }
    public void setDraft(SalesFollowDraftResponse draft) { this.draft = draft; }
    public List<String> getEvidenceFields() { return evidenceFields; }
    public void setEvidenceFields(List<String> evidenceFields) { this.evidenceFields = evidenceFields; }
    public List<String> getMissingInfo() { return missingInfo; }
    public void setMissingInfo(List<String> missingInfo) { this.missingInfo = missingInfo; }
    public List<String> getManualCheckItems() { return manualCheckItems; }
    public void setManualCheckItems(List<String> manualCheckItems) { this.manualCheckItems = manualCheckItems; }
    public List<String> getRiskWarnings() { return riskWarnings; }
    public void setRiskWarnings(List<String> riskWarnings) { this.riskWarnings = riskWarnings; }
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
