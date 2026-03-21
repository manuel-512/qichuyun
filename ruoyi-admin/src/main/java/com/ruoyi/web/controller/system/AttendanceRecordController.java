package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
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
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.service.IAttendanceRecordService;
import com.ruoyi.system.service.ILeaveApplicationService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.web.bind.annotation.RequestParam;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 考勤记录Controller
 *
 * @author 伊甸
 * @date 2026-02-20
 */
@Tag(name = "考勤记录管理")
@RestController
@RequestMapping("/system/record")
public class AttendanceRecordController extends BaseController
{
    @Autowired
    private IAttendanceRecordService attendanceRecordService;

    @Autowired
    private ILeaveApplicationService leaveApplicationService;

    /**
     * 打卡接口
     */
    @Operation(summary = "员工打卡")
    @Log(title = "打卡", businessType = BusinessType.INSERT)
    @PostMapping("/clock")
    public AjaxResult clock(@RequestBody AttendanceRecord attendanceRecord)
    {
        // 根据PRD文档：总经理不能打卡
        Set<Long> roleIds = SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .map(role -> role.getRoleId()).collect(Collectors.toSet());
        if (roleIds.contains(2L)) {
            return AjaxResult.error("总经理无需打卡");
        }

        // 检查是否在请假/调休期间
        Long employeeId = getUserId();
        if (leaveApplicationService.isEmployeeOnLeave(employeeId)) {
            return AjaxResult.error("您当前处于请假/调休期间,无需打卡");
        }

        attendanceRecord.setEmployeeId(employeeId);
        attendanceRecord.setEmployeeName(SecurityUtils.getLoginUser().getUser().getNickName());
        if (SecurityUtils.getLoginUser().getUser().getDept() != null) {
            attendanceRecord.setDeptId(SecurityUtils.getLoginUser().getUser().getDept().getDeptId());
            attendanceRecord.setDeptName(SecurityUtils.getLoginUser().getUser().getDept().getDeptName());
        }
        return toAjax(attendanceRecordService.clockIn(attendanceRecord));
    }

    /**
     * 查询考勤记录列表
     */
    @Operation(summary = "查询考勤记录列表")
    @PreAuthorize("@ss.hasPermi('system:record:list')")
    @GetMapping("/list")
    public TableDataInfo list(AttendanceRecord attendanceRecord)
    {
        startPage();
        // 根据角色权限过滤数据：总经理(2)、行政部主管(3)、行政部员工(4)可查看全部，其他角色只能查看本人
        Set<Long> roleIds = SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .map(role -> role.getRoleId()).collect(Collectors.toSet());
        if (!roleIds.contains(1L) && !roleIds.contains(2L) && !roleIds.contains(3L) && !roleIds.contains(4L) && !roleIds.contains(7L) && !roleIds.contains(8L)) {
            attendanceRecord.setEmployeeId(getUserId());
        }
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(attendanceRecord);
        return getDataTable(list);
    }

    /**
     * 导出考勤记录列表
     */
    @Operation(summary = "导出考勤记录列表")
    @PreAuthorize("@ss.hasPermi('system:record:export')")
    @Log(title = "考勤记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AttendanceRecord attendanceRecord)
    {
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(attendanceRecord);
        ExcelUtil<AttendanceRecord> util = new ExcelUtil<AttendanceRecord>(AttendanceRecord.class);
        util.exportExcel(response, list, "考勤记录数据");
    }

    /**
     * 获取考勤记录详细信息
     */
    @Operation(summary = "获取考勤记录详细信息")
    @PreAuthorize("@ss.hasPermi('system:record:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(attendanceRecordService.selectAttendanceRecordById(id));
    }

    /**
     * 新增考勤记录
     */
    @Operation(summary = "新增考勤记录")
    @PreAuthorize("@ss.hasPermi('system:record:add')")
    @Log(title = "考勤记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AttendanceRecord attendanceRecord)
    {
        return toAjax(attendanceRecordService.insertAttendanceRecord(attendanceRecord));
    }

    /**
     * 修改考勤记录
     */
    @Operation(summary = "修改考勤记录")
    @PreAuthorize("@ss.hasPermi('system:record:edit')")
    @Log(title = "考勤记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AttendanceRecord attendanceRecord)
    {
        return toAjax(attendanceRecordService.updateAttendanceRecord(attendanceRecord));
    }

    /**
     * 删除考勤记录
     */
    @Operation(summary = "删除考勤记录")
    @PreAuthorize("@ss.hasPermi('system:record:remove')")
    @Log(title = "考勤记录", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(attendanceRecordService.deleteAttendanceRecordByIds(ids));
    }

    /** 打卡页面：查询当前用户今日打卡记录（自服务接口，无需权限校验） */
    @Operation(summary = "查询本人今日打卡记录")
    @GetMapping("/myToday")
    public TableDataInfo myToday()
    {
        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(getUserId());
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        query.setBeginClockTime(today);
        query.setEndClockTime(today);
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(query);
        return getDataTable(list);
    }

    /** 打卡页面：查询当前用户指定月份打卡记录（自服务接口，无需权限校验） */
    @Operation(summary = "查询本人月度打卡记录")
    @GetMapping("/myMonth")
    public TableDataInfo myMonth(@RequestParam String month)
    {
        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(getUserId());
        // month格式: yyyy-MM，计算该月首尾日期
        try {
            java.time.YearMonth ym = java.time.YearMonth.parse(month);
            query.setBeginClockTime(ym.atDay(1).toString());
            query.setEndClockTime(ym.atEndOfMonth().toString());
        } catch (Exception e) {
            return getDataTable(java.util.Collections.emptyList());
        }
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(query);
        return getDataTable(list);
    }
}
