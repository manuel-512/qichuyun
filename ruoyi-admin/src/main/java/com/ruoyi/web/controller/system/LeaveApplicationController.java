package com.ruoyi.web.controller.system;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.RequestParam;
import com.ruoyi.common.utils.SecurityUtils;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.LeaveApplication;
import com.ruoyi.system.service.IAttendanceParticipantService;
import com.ruoyi.system.service.ILeaveApplicationService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 请假申请Controller
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@RestController
@RequestMapping("/system/leave")
public class LeaveApplicationController extends BaseController
{
    @Autowired
    private ILeaveApplicationService leaveApplicationService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private IAttendanceParticipantService attendanceParticipantService;

    /**
     * 查询请假申请列表
     */
    @PreAuthorize("@ss.hasPermi('system:leave:list')")
    @GetMapping("/list")
    public TableDataInfo list(LeaveApplication leaveApplication)
    {
        startPage();
        List<LeaveApplication> list = leaveApplicationService.selectLeaveApplicationList(leaveApplication);
        return getDataTable(list);
    }

    /**
     * 导出请假申请列表
     */
    @PreAuthorize("@ss.hasPermi('system:leave:export')")
    @Log(title = "请假申请", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LeaveApplication leaveApplication)
    {
        List<LeaveApplication> list = leaveApplicationService.selectLeaveApplicationList(leaveApplication);
        ExcelUtil<LeaveApplication> util = new ExcelUtil<LeaveApplication>(LeaveApplication.class);
        util.exportExcel(response, list, "请假申请数据");
    }

    /**
     * 获取请假申请详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:leave:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(leaveApplicationService.selectLeaveApplicationById(id));
    }

    /**
     * 新增请假申请
     */
    @PreAuthorize("@ss.hasPermi('system:leave:add')")
    @Log(title = "请假申请", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody LeaveApplication leaveApplication)
    {
        if (leaveApplication.getEmployeeId() == null) {
            leaveApplication.setEmployeeId(getUserId());
        }
        return toAjax(leaveApplicationService.insertLeaveApplication(leaveApplication));
    }

    /**
     * 修改请假申请
     */
    @PreAuthorize("@ss.hasPermi('system:leave:edit')")
    @Log(title = "请假申请", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody LeaveApplication leaveApplication)
    {
        return toAjax(leaveApplicationService.updateLeaveApplication(leaveApplication));
    }

    /**
     * 删除请假申请
     */
    @PreAuthorize("@ss.hasPermi('system:leave:remove')")
    @Log(title = "请假申请", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(leaveApplicationService.deleteLeaveApplicationByIds(ids));
    }

    /**
     * 审批通过请假申请
     */
    @PreAuthorize("@ss.hasPermi('system:leave:approve')")
    @Log(title = "请假申请", businessType = BusinessType.UPDATE)
    @PutMapping("/approve/{id}")
    public AjaxResult approve(@PathVariable Long id, @RequestBody(required = false) Map<String, String> params)
    {
        Long approverId = getUserId();
        String approvalComment = params != null ? params.get("approvalComment") : null;
        return toAjax(leaveApplicationService.approveLeaveApplication(id, approverId, approvalComment));
    }

    /**
     * 审批拒绝请假申请
     */
    @PreAuthorize("@ss.hasPermi('system:leave:approve')")
    @Log(title = "请假申请", businessType = BusinessType.UPDATE)
    @PutMapping("/reject/{id}")
    public AjaxResult reject(@PathVariable Long id, @RequestBody Map<String, String> params)
    {
        Long approverId = getUserId();
        String rejectReason = params.get("rejectReason");
        return toAjax(leaveApplicationService.rejectLeaveApplication(id, approverId, rejectReason));
    }

    /**
     * 撤销请假申请
     */
    @PreAuthorize("@ss.hasPermi('system:leave:cancel')")
    @Log(title = "请假申请", businessType = BusinessType.UPDATE)
    @PutMapping("/cancel/{id}")
    public AjaxResult cancel(@PathVariable Long id)
    {
        return toAjax(leaveApplicationService.cancelLeaveApplication(id));
    }

    /**
     * 根据员工ID获取员工信息
     */
    @GetMapping("/employee/{employeeId}")
    public AjaxResult getEmployeeInfo(@PathVariable Long employeeId)
    {
        SysUser user = userService.selectUserById(employeeId);
        if (!attendanceParticipantService.isAttendanceParticipant(user)) {
            return error("总经理不参与请假/调休申请");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("employeeName", user.getNickName());
        data.put("deptId", user.getDeptId());
        data.put("deptName", user.getDept() != null ? user.getDept().getDeptName() : "");
        return success(data);
    }

    /**
     * 获取员工列表（用于下拉框）
     */
    @GetMapping("/employees")
    public AjaxResult getEmployeeList()
    {
        SysUser user = new SysUser();
        List<SysUser> list = userService.selectUserList(user);
        return success(attendanceParticipantService.filterAttendanceParticipants(list));
    }

    /**
     * 获取指定年份的法定节假日列表
     */
    @GetMapping("/holidays/{year}")
    public AjaxResult getHolidays(@PathVariable Long year)
    {
        return success(leaveApplicationService.selectHolidaysByYear(year));
    }

    /**
     * 检查当前用户是否在请假/调休期间
     */
    @GetMapping("/checkLeaveStatus")
    public AjaxResult checkLeaveStatus()
    {
        Long employeeId = getUserId();
        boolean isOnLeave = leaveApplicationService.isEmployeeOnLeave(employeeId);
        Map<String, Object> result = new HashMap<>();
        result.put("isOnLeave", isOnLeave);
        return success(result);
    }

    /**
     * 获取员工已占用的日期列表，供前端日历组件禁用
     * 包含待审批(0)和已审批通过(1)的请假及调休日期
     *
     * @param employeeId  员工ID（管理员可指定，非管理员自动使用当前用户ID）
     * @param excludeId   排除的请假ID（修改请假时传入，避免当前记录的日期被禁用）
     */
    @PreAuthorize("@ss.hasPermi('system:leave:list')")
    @GetMapping("/occupiedDates")
    public AjaxResult getOccupiedDates(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) Long excludeId)
    {
        // 非管理员只能查自己的占用日期
        SysUser currentUser = SecurityUtils.getLoginUser().getUser();
        boolean hasGlobalView = currentUser.getRoles().stream()
            .anyMatch(role -> "admin".equals(role.getRoleKey())
                || "general_manager".equals(role.getRoleKey())
                || "admin_manager".equals(role.getRoleKey()));
        if (!hasGlobalView || employeeId == null) {
            employeeId = getUserId();
        }
        return success(leaveApplicationService.getOccupiedDates(employeeId, excludeId));
    }
}
