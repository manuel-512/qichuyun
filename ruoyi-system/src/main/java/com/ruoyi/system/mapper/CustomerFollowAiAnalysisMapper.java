package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.CustomerFollowAiAnalysis;
import java.util.List;

/**
 * 跟进记录AI分析Mapper接口
 *
 * @author 阿然
 * @date 2026-03-05
 */
public interface CustomerFollowAiAnalysisMapper
{
    /**
     * 根据跟进记录ID查询分析结果
     */
    CustomerFollowAiAnalysis selectByFollowId(Long followId);

    /**
     * 批量查询跟进记录的分析结果
     */
    List<CustomerFollowAiAnalysis> selectByFollowIds(List<Long> followIds);

    /**
     * 新增分析结果
     */
    int insertAnalysis(CustomerFollowAiAnalysis analysis);

    /**
     * 更新分析结果
     */
    int updateByFollowId(CustomerFollowAiAnalysis analysis);

    /**
     * 删除某条跟进对应的分析缓存（跟进变更后需重算）
     */
    int deleteByFollowId(Long followId);
}
