package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.agent.AgentConversation;

/**
 * Agent conversation mapper.
 */
public interface AgentConversationMapper
{
    public AgentConversation selectById(Long id);

    public List<AgentConversation> selectByUserId(@Param("userId") Long userId, @Param("limit") int limit,
            @Param("offset") int offset);

    public int insertAgentConversation(AgentConversation conversation);

    public int updateAgentConversation(AgentConversation conversation);

    public int touchConversation(@Param("id") Long id, @Param("messageCount") int messageCount);

    public int archiveByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
