package com.ruoyi.system.service;

import java.util.Date;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.OperationAiFeedbackSampleMapper;
import com.ruoyi.system.mapper.OperationAiRuleWeightMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.impl.OperationLeadAiServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI误判样本复核测试（8.1.2）
 */
@ExtendWith(MockitoExtension.class)
class OperationLeadAiReviewServiceTest
{
    private static final Long SAMPLE_ID = 1001L;
    private static final String OPERATOR = "tester";

    @Mock
    private OperationInteractionRawMapper operationInteractionRawMapper;

    @Mock
    private OperationAiRuleWeightMapper operationAiRuleWeightMapper;

    @Mock
    private OperationAiFeedbackSampleMapper operationAiFeedbackSampleMapper;

    @Mock
    private CustomerInfoMapper customerInfoMapper;

    @Mock
    private SysUserMapper sysUserMapper;

    @InjectMocks
    private OperationLeadAiServiceImpl operationLeadAiService;

    @Test
    void testReviewRejectWillBackfillMisjudgeSample()
    {
        when(operationInteractionRawMapper.updateReviewResult(org.mockito.ArgumentMatchers.any(OperationInteractionRaw.class)))
            .thenReturn(1);
        when(operationAiFeedbackSampleMapper.insertSampleByInteractionId(SAMPLE_ID)).thenReturn(1);

        int rows = operationLeadAiService.reviewOne(SAMPLE_ID, "reject", "误判样本：应判无效", OPERATOR);

        assertEquals(1, rows);

        ArgumentCaptor<OperationInteractionRaw> captor = ArgumentCaptor.forClass(OperationInteractionRaw.class);
        verify(operationInteractionRawMapper, times(1)).updateReviewResult(captor.capture());
        OperationInteractionRaw update = captor.getValue();

        assertEquals(SAMPLE_ID, update.getId());
        assertEquals("1", update.getReviewStatus());
        assertEquals("reject", update.getReviewResult());
        assertEquals("0", update.getIsValid());
        assertEquals(OPERATOR, update.getReviewBy());
        assertNotNull(update.getReviewTime());
        assertNotNull(update.getUpdateTime());

        verify(operationAiFeedbackSampleMapper, times(1)).insertSampleByInteractionId(SAMPLE_ID);
    }

    @Test
    void testReviewPassWillMarkValidAndBackfillSample()
    {
        when(operationInteractionRawMapper.updateReviewResult(org.mockito.ArgumentMatchers.any(OperationInteractionRaw.class)))
            .thenReturn(1);
        when(operationAiFeedbackSampleMapper.insertSampleByInteractionId(SAMPLE_ID)).thenReturn(1);

        int rows = operationLeadAiService.reviewOne(SAMPLE_ID, "pass", "人工确认高意向", OPERATOR);

        assertEquals(1, rows);

        ArgumentCaptor<OperationInteractionRaw> captor = ArgumentCaptor.forClass(OperationInteractionRaw.class);
        verify(operationInteractionRawMapper, times(1)).updateReviewResult(captor.capture());
        OperationInteractionRaw update = captor.getValue();
        assertEquals("1", update.getIsValid());
        assertEquals("pass", update.getReviewResult());
        assertNotNull(update.getReviewTime());

        verify(operationAiFeedbackSampleMapper, times(1)).insertSampleByInteractionId(SAMPLE_ID);
    }
}
