package com.ruoyi.web.controller.system;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.IAttendanceStatisticsService;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.dto.MonthlyReportEditRequest;
import com.ruoyi.system.domain.dto.MonthlyReportDayDetailDTO;

/**
 * 考勤统计Controller
 *
 * 权限矩阵（PRD 5.4 + 5.5）：
 * - 总经理(2)/行政部主管(3)/行政部员工(4): 查看全部 + 导出全部
 * - 部门主管(5,7): 查看本人 + 导出本部门/个人
 * - 普通员工(6,8,9): 查看本人 + 导出个人
 *
 * @author 伊甸
 * @date 2026-02-21
 */
@RestController
@RequestMapping("/system/attendance/statistics")
public class AttendanceStatisticsController extends BaseController
{
    @Autowired
    private IAttendanceStatisticsService attendanceStatisticsService;

    /** 管理角色ID：总经理(2)、行政部主管(3)、行政部员工(4)、财务部主管(7)、财务部员工(8) */
    private static final Set<Long> ADMIN_ROLE_IDS = Set.of(1L, 2L, 3L, 4L, 7L, 8L);

    /** 部门主管角色ID：招商部主管(5) */
    private static final Set<Long> DEPT_MANAGER_ROLE_IDS = Set.of(5L);

    /**
     * 获取当前用户角色ID集合
     */
    private Set<Long> getCurrentRoleIds()
    {
        return SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .map(role -> role.getRoleId()).collect(Collectors.toSet());
    }

    /**
     * 是否为管理角色（总经理/行政部主管/行政部员工）
     */
    private boolean isAdminRole(Set<Long> roleIds)
    {
        return roleIds.stream().anyMatch(ADMIN_ROLE_IDS::contains);
    }

    /**
     * 是否为部门主管
     */
    private boolean isDeptManager(Set<Long> roleIds)
    {
        return roleIds.stream().anyMatch(DEPT_MANAGER_ROLE_IDS::contains);
    }

    /**
     * 查询个人考勤统计（自服务接口，所有登录用户可用，非管理角色只能查自己）
     */
    @GetMapping("/personal/{employeeId}/{month}")
    public AjaxResult getPersonalStatistics(@PathVariable Long employeeId, @PathVariable String month)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        // 非管理角色只能查看本人数据
        if (!isAdminRole(roleIds))
        {
            employeeId = getUserId();
        }
        return success(attendanceStatisticsService.getPersonalStatistics(employeeId, month));
    }

    /**
     * 查询部门考勤统计
     * PRD: 管理角色可查看任意部门，部门主管只能查看本部门，普通员工无权限
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:query')")
    @GetMapping("/department/{deptId}/{month}")
    public AjaxResult getDepartmentStatistics(@PathVariable Long deptId, @PathVariable String month)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (isAdminRole(roleIds))
        {
            return success(attendanceStatisticsService.getDepartmentStatistics(deptId, month));
        }
        if (isDeptManager(roleIds))
        {
            // 部门主管只能查看本部门
            Long userDeptId = SecurityUtils.getLoginUser().getUser().getDeptId();
            return success(attendanceStatisticsService.getDepartmentStatistics(userDeptId, month));
        }
        // 普通员工无权查看部门统计
        return error("您没有权限查看部门考勤统计");
    }

    /**
     * 查询全公司考勤统计
     * PRD: 仅管理角色可查看
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:query')")
    @GetMapping("/company/{month}")
    public AjaxResult getCompanyStatistics(@PathVariable String month)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds))
        {
            return error("您没有权限查看全公司考勤统计");
        }
        return success(attendanceStatisticsService.getCompanyStatistics(month));
    }

    /**
     * 查询全公司单日考勤统计
     * 仅管理角色可查看
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:query')")
    @GetMapping("/company/day/{date}")
    public AjaxResult getCompanyDailyStatistics(@PathVariable String date)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds))
        {
            return error("您没有权限查看全公司单日考勤统计");
        }
        return success(attendanceStatisticsService.getCompanyDailyStatistics(date));
    }

    /**
     * 查询全公司单日考勤统计
     * 查询参数版本，兼容 APP 端请求
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:query')")
    @GetMapping("/company/day")
    public AjaxResult getCompanyDailyStatisticsByQuery(@RequestParam String date)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds))
        {
            return error("您没有权限查看全公司单日考勤统计");
        }
        return success(attendanceStatisticsService.getCompanyDailyStatistics(date));
    }

    /**
     * 查询考勤异常统计
     * PRD: 管理角色查看全部，部门主管查看本部门，普通员工查看本人
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:query')")
    @GetMapping("/abnormal/{month}")
    public AjaxResult getAbnormalStatistics(@PathVariable String month)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (isAdminRole(roleIds))
        {
            return success(attendanceStatisticsService.getAbnormalStatistics(month));
        }
        if (isDeptManager(roleIds))
        {
            Long deptId = SecurityUtils.getLoginUser().getUser().getDeptId();
            return success(attendanceStatisticsService.getDepartmentStatistics(deptId, month));
        }
        // 普通员工只能看自己
        return success(attendanceStatisticsService.getPersonalStatistics(getUserId(), month));
    }

    /**
     * 查询月度考勤汇总
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:query')")
    @GetMapping("/monthly/{employeeId}/{month}")
    public AjaxResult getMonthlySummary(@PathVariable Long employeeId, @PathVariable String month)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds))
        {
            employeeId = getUserId();
        }
        return success(attendanceStatisticsService.getMonthlySummary(employeeId, month));
    }

    /**
     * 查询考勤月报表数据
     * PRD 5.5: 仅管理角色可查看
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:export')")
    @GetMapping("/report/monthly")
    public AjaxResult getMonthlyReport(@RequestParam(required = false) Long deptId,
                                       @RequestParam String month)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds)) {
            return error("您没有权限查看考勤月报表");
        }
        return success(attendanceStatisticsService.getMonthlyReport(deptId, month));
    }

    /**
     * 查询月报单日详情
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:export')")
    @GetMapping("/report/day")
    public AjaxResult getMonthlyReportDayDetail(@RequestParam Long employeeId,
                                                @RequestParam String date)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds)) {
            return error("您没有权限查看考勤月报表");
        }
        MonthlyReportDayDetailDTO detail = attendanceStatisticsService.getMonthlyReportDayDetail(employeeId, date);
        return success(detail);
    }

    /**
     * 编辑月报单日数据
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:export')")
    @PostMapping("/report/monthly/edit")
    public AjaxResult editMonthlyReport(@RequestBody MonthlyReportEditRequest request)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds)) {
            return error("您没有权限编辑考勤月报表");
        }
        return success(attendanceStatisticsService.editMonthlyReport(request));
    }

    /**
     * 导出考勤月报表
     * PRD 5.5: 仅管理角色（总经理/行政部主管/行政部员工）可导出
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:export')")
    @GetMapping("/export/monthly")
    public void exportMonthlyReport(@RequestParam(required = false) Long deptId,
                                    @RequestParam String month,
                                    HttpServletResponse response) throws Exception
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds)) {
            throw new RuntimeException("您没有权限导出考勤统计");
        }
        byte[] data = attendanceStatisticsService.exportMonthlyReport(deptId, month);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=attendance_monthly_" + month + ".xlsx");
        response.getOutputStream().write(data);
    }

    /**
     * 导出考勤明细
     * PRD 5.5: 仅管理角色（总经理/行政部主管/行政部员工）可导出
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:export')")
    @GetMapping("/export/details")
    public void exportAttendanceDetails(@RequestParam(required = false) Long deptId,
                                        @RequestParam String month,
                                        HttpServletResponse response) throws Exception
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds)) {
            throw new RuntimeException("您没有权限导出考勤统计");
        }
        byte[] data = attendanceStatisticsService.exportAttendanceDetails(deptId, month);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=attendance_details_" + month + ".xlsx");
        response.getOutputStream().write(data);
    }

    /**
     * 导出考勤异常记录
     * PRD 5.5: 仅管理角色（总经理/行政部主管/行政部员工）可导出
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:export')")
    @GetMapping("/export/abnormal")
    public void exportAbnormalRecords(@RequestParam String month,
                                      HttpServletResponse response) throws Exception
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdminRole(roleIds)) {
            throw new RuntimeException("您没有权限导出考勤统计");
        }
        byte[] data = attendanceStatisticsService.exportAbnormalRecords(month);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=attendance_abnormal_" + month + ".xlsx");
        response.getOutputStream().write(data);
    }
}
