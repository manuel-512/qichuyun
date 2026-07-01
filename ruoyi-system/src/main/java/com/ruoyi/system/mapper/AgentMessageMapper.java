package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.agent.AgentMessage;

/**
 * Agent message mapper.
 */
public interface AgentMessageMapper
{
    public List<AgentMessage> selectByConversationId(@Param("conversationId") Long conversationId, @Param("limit") int limit);

    public int insertAgentMessage(AgentMessage message);
}
