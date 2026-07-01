package com.ruoyi.quartz.task;

import com.ruoyi.system.domain.AttendanceApprovalFlow;
import com.ruoyi.system.mapper.AttendanceApprovalFlowMapper;
import com.ruoyi.system.service.ITodoTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.List;

/**
 * 待办任务提醒定时任务
 *
 * @author ruoyi
 */
@Component("todoReminderTask")
public class TodoReminderTask
{
    @Autowired
    private AttendanceApprovalFlowMapper approvalFlowMapper;

    @Autowired
    private ITodoTaskService todoTaskService;

    /**
     * 每天0点检测未审批的申请并重新提醒
     */
    public void remindPendingApprovals()
    {
        // 查询所有待审批的流程（approval_status=0 且 is_current=1）
        List<AttendanceApprovalFlow> pendingApprovals = approvalFlowMapper.selectPendingApprovals();

        for (AttendanceApprovalFlow flow : pendingApprovals)
        {
            String businessType = getBusinessType(flow.getApplicationType());
            String title = "待审批通知";
            String content = flow.getEmployeeName() + "的" + flow.getApplicationTypeName() + "申请待审批";

            // 创建或更新待办任务（设置为未读）
            todoTaskService.createOrUpdateTodo(
                flow.getApproverId(),
                flow.getApproverName(),
                businessType,
                flow.getApplicationId(),
                title,
                content
            );
        }
    }

    /**
     * 根据申请类型获取业务类型
     */
    private String getBusinessType(Integer applicationType)
    {
        switch (applicationType)
        {
            case 1: return "leave_application";
            case 2: return "overtime_application";
            case 3: return "day_off_request";
            case 4: return "makeup_clock_application";
            default: return "unknown";
        }
    }
}
