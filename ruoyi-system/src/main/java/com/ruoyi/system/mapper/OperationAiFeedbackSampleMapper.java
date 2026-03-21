package com.ruoyi.system.mapper;

/**
 * AI反馈样本Mapper
 *
 * @author 阿然
 */
public interface OperationAiFeedbackSampleMapper
{
    public int insertSampleByInteractionId(Long interactionId);

    public int batchBackfillSamples(int limit);

    public Long countSamples();
}
