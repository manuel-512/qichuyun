package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.domain.agent.SalesAudioFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;
import com.ruoyi.system.mapper.AudioAnalysisMapper;
import com.ruoyi.system.service.agent.ISalesFollowDraftService;

/**
 * 通话后跟进草稿服务测试。
 */
public class SalesAudioFollowDraftServiceImplTest
{
    @InjectMocks
    private SalesAudioFollowDraftServiceImpl audioFollowDraftService;

    @Mock
    private AudioAnalysisMapper audioAnalysisMapper;

    @Mock
    private ISalesFollowDraftService salesFollowDraftService;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void generateAudioDraft_missingAudioRecordId_shouldReturnValidationError()
    {
        SalesFollowDraftResponse response = audioFollowDraftService.generateAudioDraft(new SalesAudioFollowDraftRequest());

        assertFalse(response.isSuccess());
        assertEquals("AUDIO_RECORD_REQUIRED", response.getErrorCode());
        verify(salesFollowDraftService, never()).generateDraft(any());
    }

    @Test
    public void generateAudioDraft_audioNotFound_shouldReturnNotFound()
    {
        SalesAudioFollowDraftRequest request = request();
        when(audioAnalysisMapper.selectAudioAnalysisRecordById(10L)).thenReturn(null);

        SalesFollowDraftResponse response = audioFollowDraftService.generateAudioDraft(request);

        assertFalse(response.isSuccess());
        assertEquals("AUDIO_RECORD_NOT_FOUND", response.getErrorCode());
        verify(salesFollowDraftService, never()).generateDraft(any());
    }

    @Test
    public void generateAudioDraft_emptyContent_shouldReturnEmptyError()
    {
        SalesAudioFollowDraftRequest request = request();
        AudioAnalysisRecord record = new AudioAnalysisRecord();
        record.setId(10L);
        record.setCustomerId(1L);
        record.setStatus("completed");
        when(audioAnalysisMapper.selectAudioAnalysisRecordById(10L)).thenReturn(record);

        SalesFollowDraftResponse response = audioFollowDraftService.generateAudioDraft(request);

        assertFalse(response.isSuccess());
        assertEquals("AUDIO_ANALYSIS_EMPTY", response.getErrorCode());
        verify(salesFollowDraftService, never()).generateDraft(any());
    }

    @Test
    public void generateAudioDraft_success_shouldDelegateToDraftService()
    {
        SalesAudioFollowDraftRequest request = request();
        request.setConversationId(99L);
        request.setUserRequirement("请强调客户预算风险");
        AudioAnalysisRecord record = new AudioAnalysisRecord();
        record.setId(10L);
        record.setCustomerId(1L);
        record.setSummary("客户确认本周需要报价，关注预算和交付周期。");
        record.setStatus("completed");
        when(audioAnalysisMapper.selectAudioAnalysisRecordById(10L)).thenReturn(record);
        SalesFollowDraftResponse expected = new SalesFollowDraftResponse();
        expected.setSuccess(true);
        expected.setDraftContent("跟进草稿");
        when(salesFollowDraftService.generateDraft(any(SalesFollowDraftRequest.class))).thenReturn(expected);

        SalesFollowDraftResponse response = audioFollowDraftService.generateAudioDraft(request);

        ArgumentCaptor<SalesFollowDraftRequest> captor = ArgumentCaptor.forClass(SalesFollowDraftRequest.class);
        verify(salesFollowDraftService).generateDraft(captor.capture());
        SalesFollowDraftRequest draftRequest = captor.getValue();
        assertTrue(response.isSuccess());
        assertEquals(99L, draftRequest.getConversationId());
        assertEquals(1L, draftRequest.getCustomerId());
        assertEquals(10L, draftRequest.getAudioRecordId());
        assertEquals("sales_audio_follow_draft", draftRequest.getScenario());
        assertEquals("请强调客户预算风险", draftRequest.getUserRequirement());
    }

    @Test
    public void generateAudioDraft_customerMismatch_shouldReturnMismatchError()
    {
        SalesAudioFollowDraftRequest request = request();
        request.setCustomerId(2L);
        AudioAnalysisRecord record = new AudioAnalysisRecord();
        record.setId(10L);
        record.setCustomerId(1L);
        record.setSummary("有效摘要");
        when(audioAnalysisMapper.selectAudioAnalysisRecordById(10L)).thenReturn(record);

        SalesFollowDraftResponse response = audioFollowDraftService.generateAudioDraft(request);

        assertFalse(response.isSuccess());
        assertEquals("CUSTOMER_AUDIO_MISMATCH", response.getErrorCode());
        verify(salesFollowDraftService, never()).generateDraft(any());
    }

    private SalesAudioFollowDraftRequest request()
    {
        SalesAudioFollowDraftRequest request = new SalesAudioFollowDraftRequest();
        request.setAudioRecordId(10L);
        request.setCustomerId(1L);
        return request;
    }
}
