package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Map;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.system.domain.AttendanceTrackPoint;
import com.ruoyi.system.domain.AttendanceTrackSession;
import com.ruoyi.system.service.IAttendanceTrackService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/attendance-track")
public class AttendanceTrackController extends BaseController
{
    @Autowired
    private IAttendanceTrackService attendanceTrackService;

    @PostMapping("/start")
    public AjaxResult start(@RequestBody(required = false) AttendanceTrackSession request)
    {
        AttendanceTrackSession session = request == null ? new AttendanceTrackSession() : request;
        fillCurrentUser(session);
        return success(attendanceTrackService.startTodaySession(session));
    }

    @PostMapping("/{sessionId}/heartbeat")
    public AjaxResult heartbeat(@PathVariable Long sessionId, @RequestBody(required = false) AttendanceTrackPoint point)
    {
        AttendanceTrackPoint trackPoint = point == null ? new AttendanceTrackPoint() : point;
        trackPoint.setClientIp(IpUtils.getIpAddr());
        return success(attendanceTrackService.heartbeat(sessionId, getUserId(), trackPoint));
    }

    @PostMapping("/{sessionId}/close")
    public AjaxResult close(@PathVariable Long sessionId, @RequestBody(required = false) Map<String, Object> body)
    {
        return success(attendanceTrackService.closeSession(sessionId, getUserId(), remark(body)));
    }

    @PostMapping("/interrupt-scan")
    @PreAuthorize("@ss.hasPermi('system:gps:realtime') or @ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public AjaxResult interruptScan()
    {
        return toAjax(attendanceTrackService.markInterruptedSessions());
    }

    @GetMapping("/sessions")
    @PreAuthorize("@ss.hasPermi('system:gps:realtime') or @ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public TableDataInfo sessions(AttendanceTrackSession query)
    {
        if (!canViewAll()) {
            query.setEmployeeId(getUserId());
        }
        startPage();
        List<AttendanceTrackSession> list = attendanceTrackService.selectAttendanceTrackSessionList(query);
        return getDataTable(list);
    }

    @GetMapping("/sessions/{id}")
    @PreAuthorize("@ss.hasPermi('system:gps:realtime') or @ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public AjaxResult session(@PathVariable Long id)
    {
        AttendanceTrackSession session = attendanceTrackService.selectAttendanceTrackSessionById(id);
        if (session != null && !canViewAll() && !getUserId().equals(session.getEmployeeId())) {
            return AjaxResult.error("无权查看该轨迹会话");
        }
        return success(session);
    }

    @GetMapping("/points")
    @PreAuthorize("@ss.hasPermi('system:gps:realtime') or @ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public TableDataInfo points(AttendanceTrackPoint query)
    {
        if (!canViewAll()) {
            query.setEmployeeId(getUserId());
        }
        startPage();
        return getDataTable(attendanceTrackService.selectAttendanceTrackPointList(query));
    }

    @PutMapping("/sessions/{id}/process")
    @PreAuthorize("@ss.hasPermi('system:gps:realtime') or @ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public AjaxResult process(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body)
    {
        String status = body == null || body.get("processStatus") == null
            ? "processed" : StringUtils.left(String.valueOf(body.get("processStatus")), 32);
        return toAjax(attendanceTrackService.markProcessed(id, getUserId(), status, remark(body)));
    }

    private void fillCurrentUser(AttendanceTrackSession session)
    {
        session.setEmployeeId(getUserId());
        session.setEmployeeName(getLoginUser().getUser().getNickName());
        SysDept dept = getLoginUser().getUser().getDept();
        if (dept != null) {
            session.setDeptId(dept.getDeptId());
            session.setDeptName(dept.getDeptName());
        }
        if (StringUtils.isBlank(session.getSource())) {
            session.setSource("dingtalk_h5");
        }
    }

    private boolean canViewAll()
    {
        return getLoginUser().getUser().isAdmin()
            || SecurityUtils.hasRole("general_manager")
            || SecurityUtils.hasRole("admin_manager");
    }

    private String remark(Map<String, Object> body)
    {
        if (body == null || body.get("remark") == null) {
            return "";
        }
        return StringUtils.left(StringUtils.trimToEmpty(String.valueOf(body.get("remark"))), 500);
    }
}
