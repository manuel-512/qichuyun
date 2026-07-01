package com.ruoyi.system.service.agent.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.domain.agent.SalesAudioFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;
import com.ruoyi.system.mapper.AudioAnalysisMapper;
import com.ruoyi.system.service.agent.ISalesAudioFollowDraftService;
import com.ruoyi.system.service.agent.ISalesFollowDraftService;

/**
 * 通话后跟进草稿服务实现。
 */
@Service
public class SalesAudioFollowDraftServiceImpl implements ISalesAudioFollowDraftService
{
    private static final int MAX_REQUIREMENT_LENGTH = 1000;

    @Autowired
    private AudioAnalysisMapper audioAnalysisMapper;

    @Autowired
    private ISalesFollowDraftService salesFollowDraftService;

    @Override
    public SalesFollowDraftResponse generateAudioDraft(SalesAudioFollowDraftRequest request)
    {
        SalesFollowDraftResponse result = new SalesFollowDraftResponse();
        if (request == null || request.getAudioRecordId() == null)
        {
            return failure(result, "AUDIO_RECORD_REQUIRED", "请选择要生成跟进草稿的通话记录");
        }
        if (request.getUserRequirement() != null && request.getUserRequirement().length() > MAX_REQUIREMENT_LENGTH)
        {
            return failure(result, "REQUIREMENT_TOO_LONG", "补充要求过长，请控制在1000字以内");
        }

        AudioAnalysisRecord record = audioAnalysisMapper.selectAudioAnalysisRecordById(request.getAudioRecordId());
        if (record == null)
        {
            return failure(result, "AUDIO_RECORD_NOT_FOUND", "通话记录不存在或已删除");
        }
        if (request.getCustomerId() != null && record.getCustomerId() != null && !request.getCustomerId().equals(record.getCustomerId()))
        {
            return failure(result, "CUSTOMER_AUDIO_MISMATCH", "通话记录不属于当前客户，请刷新后重试");
        }
        if (record.getCustomerId() == null)
        {
            return failure(result, "CUSTOMER_REQUIRED", "通话记录未关联客户，无法生成跟进草稿");
        }
        if ("failed".equalsIgnoreCase(record.getStatus()) && !hasUsableContent(record))
        {
            return failure(result, "AUDIO_ANALYSIS_FAILED", "通话分析失败且没有可用文本，请先编辑通话内容后再生成");
        }
        if (!hasUsableContent(record))
        {
            return failure(result, "AUDIO_ANALYSIS_EMPTY", "通话分析暂无摘要、转写或AI分析，请等待分析完成或手动编辑内容");
        }

        SalesFollowDraftRequest draftRequest = new SalesFollowDraftRequest();
        draftRequest.setConversationId(request.getConversationId());
        draftRequest.setCustomerId(record.getCustomerId());
        draftRequest.setAudioRecordId(record.getId());
        draftRequest.setScenario("sales_audio_follow_draft");
        draftRequest.setUserRequirement(defaultRequirement(request.getUserRequirement()));
        return salesFollowDraftService.generateDraft(draftRequest);
    }

    private SalesFollowDraftResponse failure(SalesFollowDraftResponse result, String errorCode, String errorMessage)
    {
        result.setSuccess(false);
        result.setErrorCode(errorCode);
        result.setErrorMessage(errorMessage);
        return result;
    }

    private boolean hasUsableContent(AudioAnalysisRecord record)
    {
        return !isBlank(record.getSummary()) || !isBlank(record.getTranscriptText()) || !isBlank(record.getAiAnalysis());
    }

    private String defaultRequirement(String userRequirement)
    {
        if (!isBlank(userRequirement))
        {
            return userRequirement;
        }
        return "请基于这次通话内容、客户画像和历史跟进，生成下一步跟进建议。只输出草稿，不写入正式跟进记录。";
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }
}
