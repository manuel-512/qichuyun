package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.agent.AgentApproval;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * Agent approval mapper.
 */
public interface AgentApprovalMapper
{
    public int insertAgentApproval(AgentApproval approval);

    public AgentApproval selectById(Long id);

    public AgentApproval selectByIdForUpdate(Long id);

    public List<AgentApproval> selectByRequester(@Param("requesterId") Long requesterId,
            @Param("status") String status, @Param("limit") Integer limit);

    public int updateAgentApproval(AgentApproval approval);
}
