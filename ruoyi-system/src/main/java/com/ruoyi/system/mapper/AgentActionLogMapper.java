package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.agent.AgentActionLog;
import java.util.Date;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * Agent action log mapper.
 */
public interface AgentActionLogMapper
{
    public int insertAgentActionLog(AgentActionLog actionLog);

    public AgentActionLog selectLatestAdoptedActionByUserAndCustomer(@Param("userId") Long userId, @Param("customerId") Long customerId);

    public AgentActionLog selectLatestIgnoredActionByUserAndCustomer(@Param("userId") Long userId, @Param("customerId") Long customerId);

    public java.util.List<AgentActionLog> selectRecentIgnoredActionsByUser(@Param("userId") Long userId, @Param("limit") Integer limit);

    public Map<String, Object> selectAdoptedClosureMetricsByUser(@Param("userId") Long userId, @Param("beginTime") Date beginTime);
}
