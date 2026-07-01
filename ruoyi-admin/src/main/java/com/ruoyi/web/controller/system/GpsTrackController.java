package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.time.LocalTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.AttendanceUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.GpsTrack;
import com.ruoyi.system.mapper.SysDeptMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IAttendanceRecordService;
import com.ruoyi.system.service.IGpsTrackService;
import com.ruoyi.system.service.IAttendanceConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * GPS轨迹Controller
 *
 * @author 伊甸
 * @date 2026-02-27
 */
@Tag(name = "GPS轨迹管理")
@RestController
@RequestMapping("/system/gps")
public class GpsTrackController extends BaseController
{
    @Autowired
    private IGpsTrackService gpsTrackService;

    @Autowired
    private IAttendanceConfigService attendanceConfigService;

    @Autowired
    private IAttendanceRecordService attendanceRecordService;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysDeptMapper deptMapper;

    /**
     * 查询员工实时位置（普通员工只返回本人，管理员/总经理返回全员）
     */
    @Operation(summary = "查询员工实时位置")
    @GetMapping("/realtime")
    public TableDataInfo realtimeLocations(GpsTrack gpsTrack, Boolean forExport)
    {
        if (!canViewAllGpsTrack()) {
            gpsTrack.setEmployeeId(getUserId());
        }

        // 如果不是导出请求，判断当前是否在工作时间内
        if (forExport == null || !forExport) {
            if (!isWorkingTime()) {
                return getDataTable(List.of());
            }
        }
        List<GpsTrack> list = gpsTrackService.selectLatestLocationPerEmployee(gpsTrack);
        return getDataTable(list);
    }

    /**
     * 查询员工GPS轨迹（普通员工只返回本人，管理员/总经理返回全员）
     */
    @Operation(summary = "查询员工GPS轨迹")
    @GetMapping("/track")
    public TableDataInfo trackList(GpsTrack gpsTrack)
    {
        // 数据权限控制：超级管理员、总经理可查看全部；其他账号只能查看自己的轨迹
        if (!canViewAllGpsTrack()) {
            gpsTrack.setEmployeeId(getUserId());
        }

        // 只在上班前限制查看今天的轨迹，下班后可以查看
        if (isQueryingToday(gpsTrack) && isBeforeWorkStart()) {
            return getDataTable(List.of());
        }
        List<GpsTrack> list = gpsTrackService.selectGpsTrackList(gpsTrack);
        return getDataTable(list);
    }

    @Operation(summary = "查询GPS员工选项")
    @GetMapping("/employees")
    public TableDataInfo employeeOptions(SysUser user)
    {
        if (!canViewAllGpsTrack()) {
            SysUser self = userMapper.selectUserById(getUserId());
            return getDataTable(self == null ? List.of() : List.of(self));
        }
        user.setStatus("0");
        List<SysUser> list = userMapper.selectUserList(user);
        return getDataTable(list);
    }

    @Operation(summary = "查询GPS部门选项")
    @GetMapping("/depts")
    public AjaxResult deptOptions(SysDept dept)
    {
        if (!canViewAllGpsTrack()) {
            SysDept selfDept = deptMapper.selectDeptById(getLoginUser().getDeptId());
            return success(selfDept == null ? List.of() : List.of(selfDept));
        }
        dept.setStatus("0");
        return success(deptMapper.selectDeptList(dept));
    }

    /**
     * 批量上报GPS数据（移动端调用）
     */
    @Operation(summary = "批量上报GPS数据")
    @PostMapping("/batch-upload")
    public AjaxResult batchUpload(@RequestBody List<GpsTrack> list)
    {
        if (list == null || list.isEmpty()) {
            return AjaxResult.error("GPS数据为空");
        }
        Long userId = getUserId();
        for (GpsTrack item : list) {
            if (item.getEmployeeId() == null || !item.getEmployeeId().equals(userId)) {
                return AjaxResult.error("员工信息不匹配，禁止定位上传");
            }
        }
        Map<LocalDate, Boolean> dateGate = new HashMap<>();
        for (GpsTrack item : list) {
            LocalDate recordDate = resolveRecordDate(item);
            Boolean allowed = dateGate.get(recordDate);
            if (allowed == null) {
                allowed = hasAttendanceRecord(userId, recordDate);
                dateGate.put(recordDate, allowed);
            }
            if (!allowed) {
                return AjaxResult.error("当前日期无考勤记录，禁止定位上传");
            }
        }
        return toAjax(gpsTrackService.batchInsertGpsTrack(list));
    }

    /**
     * 获取当前工作时间配置
     */
    @Operation(summary = "获取工作时间配置")
    @GetMapping("/work-time")
    public AjaxResult getWorkTime()
    {
        LocalTime workStart = getWorkStartTime();
        LocalTime workEnd = getWorkEndTime();
        LocalTime morningEnd = getConfigTime("am_end_time", "11:30:00");
        LocalTime afternoonStart = getConfigTime("pm_start_time", "13:30:00");
        return AjaxResult.success()
            .put("workStart", workStart.toString())
            .put("workEnd", workEnd.toString())
            .put("morningEnd", morningEnd.toString())
            .put("afternoonStart", afternoonStart.toString());
    }

    /**
     * 删除GPS轨迹数据
     */
    @Operation(summary = "删除GPS轨迹")
    @PreAuthorize("@ss.hasPermi('system:gps:realtime')")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(gpsTrackService.deleteGpsTrackByIds(ids));
    }

    /**
     * 判断当前是否在工作时间内
     * 工作时间：上班时间-11:30 和 13:30-下班时间
     */
    private boolean isWorkingTime() {
        LocalTime now = AttendanceUtils.toMinute(LocalTime.now());
        LocalTime workStart = getWorkStartTime();
        LocalTime workEnd = getWorkEndTime();
        LocalTime morningEnd = getConfigTime("am_end_time", "11:30:00");
        LocalTime afternoonStart = getConfigTime("pm_start_time", "13:30:00");

        return (!now.isBefore(workStart) && !now.isAfter(morningEnd)) ||
               (!now.isBefore(afternoonStart) && !now.isAfter(workEnd));
    }

    /**
     * 判断当前是否在上班前（上班时间开始前）
     */
    private boolean isBeforeWorkStart() {
        LocalTime now = AttendanceUtils.toMinute(LocalTime.now());
        LocalTime workStart = getWorkStartTime();
        return now.isBefore(workStart);
    }

    private LocalDate resolveRecordDate(GpsTrack track) {
        if (track != null && track.getRecordTime() != null) {
            return track.getRecordTime().toInstant()
                .atZone(ZoneId.systemDefault()).toLocalDate();
        }
        return LocalDate.now();
    }

    private boolean hasAttendanceRecord(Long employeeId, LocalDate date) {
        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(employeeId);
        String day = date.format(DateTimeFormatter.ISO_LOCAL_DATE);
        query.setBeginClockTime(day);
        query.setEndClockTime(day);
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(query);
        return list != null && !list.isEmpty();
    }

    private boolean canViewAllGpsTrack() {
        return getLoginUser().getUser().isAdmin()
            || isAdminDept()
            || SecurityUtils.hasRole("general_manager")
            || SecurityUtils.hasRole("admin_manager");
    }

    private boolean isAdminDept() {
        Long deptId = getLoginUser().getDeptId();
        if (deptId == null) {
            return false;
        }
        if (deptId == 101L) {
            return true;
        }
        SysDept dept = deptMapper.selectDeptById(deptId);
        if (dept == null || dept.getAncestors() == null) {
            return false;
        }
        for (String ancestor : dept.getAncestors().split(",")) {
            if ("101".equals(ancestor.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取当前季节的上班时间
     */
    private LocalTime getWorkStartTime() {
        int month = LocalDate.now().getMonthValue();
        boolean isSummer = month >= 5 && month <= 9;
        String configKey = isSummer ? "summer_work_start_time" : "winter_work_start_time";
        String timeStr = attendanceConfigService.getConfigValueByKey(configKey);
        if (timeStr != null) {
            timeStr = timeStr.replace("\"", "");
            return LocalTime.parse(timeStr);
        }
        return LocalTime.of(9, 0);
    }

    /**
     * 获取下班时间
     */
    private LocalTime getWorkEndTime() {
        String timeStr = attendanceConfigService.getConfigValueByKey("work_end_time");
        if (timeStr != null) {
            timeStr = timeStr.replace("\"", "");
            return LocalTime.parse(timeStr);
        }
        return LocalTime.of(17, 30);
    }

    private LocalTime getConfigTime(String key, String fallback) {
        String timeStr = attendanceConfigService.getConfigValueByKey(key);
        if (timeStr == null || timeStr.trim().isEmpty()) {
            timeStr = fallback;
        } else {
            timeStr = timeStr.trim().replaceAll("^\"|\"$", "");
        }
        if (timeStr.length() == 5) {
            timeStr = timeStr + ":00";
        }
        return LocalTime.parse(timeStr);
    }

    /**
     * 判断是否在查询今天的轨迹
     */
    private boolean isQueryingToday(GpsTrack gpsTrack) {
        if (gpsTrack.getParams() == null) return false;

        String beginTime = (String) gpsTrack.getParams().get("beginRecordTime");
        if (beginTime == null || beginTime.isEmpty()) return false;

        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        return beginTime.startsWith(today);
    }
}
