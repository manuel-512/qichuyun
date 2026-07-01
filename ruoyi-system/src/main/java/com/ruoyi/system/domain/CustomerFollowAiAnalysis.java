package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 跟进记录AI分析结果
 *
 * @author 阿然
 * @date 2026-03-05
 */
public class CustomerFollowAiAnalysis extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long followId;
    private Integer score;
    private String stage;
    private String emotion;
    private String keyInfo;
    private String nextAction;
    private String suggestion;
    private Boolean fromLlm;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date analyzedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFollowId() { return followId; }
    public void setFollowId(Long followId) { this.followId = followId; }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }

    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }

    public String getEmotion() { return emotion; }
    public void setEmotion(String emotion) { this.emotion = emotion; }

    public String getKeyInfo() { return keyInfo; }
    public void setKeyInfo(String keyInfo) { this.keyInfo = keyInfo; }

    public String getNextAction() { return nextAction; }
    public void setNextAction(String nextAction) { this.nextAction = nextAction; }

    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }

    public Boolean getFromLlm() { return fromLlm; }
    public void setFromLlm(Boolean fromLlm) { this.fromLlm = fromLlm; }

    public Date getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(Date analyzedAt) { this.analyzedAt = analyzedAt; }
}
