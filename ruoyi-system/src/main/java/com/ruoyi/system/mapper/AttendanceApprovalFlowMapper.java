package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.AttendanceApprovalFlow;
import java.util.List;

/**
 * 考勤审批流程Mapper接口
 *
 * @author ruoyi
 */
public interface AttendanceApprovalFlowMapper
{
    /**
     * 查询待审批的流程记录
     */
    public List<AttendanceApprovalFlow> selectPendingApprovals();
}
