package com.ruoyi.system.service;

import com.ruoyi.system.domain.AiLlmAnalysisResult;

/**
 * AI大模型分析服务接口
 *
 * @author 阿然
 */
public interface IAiLlmService
{
    /**
     * 分析单条评论/私信，返回结构化意向分析结果
     *
     * @param text        评论/私信文本内容
     * @param channelType 渠道类型（wechat_mp/wechat_video/douyin）
     * @param userName    用户昵称
     * @return 分析结果（含分类/评分/企业名/联系方式等）
     */
    AiLlmAnalysisResult analyzeComment(String text, String channelType, String userName);

    /**
     * 批量分析（内部串行调用，含错误隔离）
     *
     * @param texts        文本数组
     * @param channelTypes 渠道类型数组
     * @param userNames    用户名数组
     * @return 分析结果数组（与输入一一对应，失败的为null）
     */
    AiLlmAnalysisResult[] batchAnalyze(String[] texts, String[] channelTypes, String[] userNames);

    /**
     * 判断LLM服务是否可用
     */
    boolean isAvailable();
}
