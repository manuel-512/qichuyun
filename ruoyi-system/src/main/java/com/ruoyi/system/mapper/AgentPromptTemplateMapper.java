package com.ruoyi.system.mapper;

import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.agent.AgentPromptTemplate;

/**
 * Agent prompt template mapper.
 */
public interface AgentPromptTemplateMapper
{
    public AgentPromptTemplate selectEnabledTemplate(@Param("templateKey") String templateKey,
            @Param("scenario") String scenario);
}
