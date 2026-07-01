package com.ruoyi.web.controller.system;

import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.system.domain.AttendanceLocationRisk;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.dto.AttendanceLocationRiskRequest;
import com.ruoyi.system.service.IAttendanceLocationRiskService;

@RestController
@RequestMapping("/system/location-risk")
public class AttendanceLocationRiskController extends BaseController
{
    @Autowired
    private IAttendanceLocationRiskService attendanceLocationRiskService;

    @PreAuthorize("@ss.hasPermi('system:locationRisk:list') or @ss.hasPermi('system:record:list') or @ss.hasPermi('system:attendance:query') or @ss.hasPermi('system:attendance:export') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @GetMapping("/list")
    public TableDataInfo list(AttendanceLocationRisk query)
    {
        startPage();
        return getDataTable(attendanceLocationRiskService.selectAttendanceLocationRiskList(query));
    }

    @PostMapping("/report")
    public AjaxResult report(@RequestBody AttendanceLocationRiskRequest request)
    {
        if (request != null) {
            request.setClientIp(IpUtils.getIpAddr());
        }
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(getUserId());
        record.setEmployeeName(getLoginUser().getUser().getNickName());
        record.setClockTime(DateUtils.getNowDate());
        SysDept dept = getLoginUser().getUser().getDept();
        if (dept != null) {
            record.setDeptId(dept.getDeptId());
            record.setDeptName(dept.getDeptName());
        }
        record.setLocationRisk(request);
        return success(attendanceLocationRiskService.evaluateAndSave(record));
    }

    @PreAuthorize("@ss.hasPermi('system:locationRisk:query') or @ss.hasPermi('system:locationRisk:list') or @ss.hasPermi('system:attendance:query') or @ss.hasPermi('system:attendance:export') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(attendanceLocationRiskService.selectAttendanceLocationRiskById(id));
    }

    @PreAuthorize("@ss.hasPermi('system:locationRisk:edit') or @ss.hasPermi('system:record:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @PutMapping("/ignore/{id}")
    public AjaxResult ignore(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body)
    {
        return toAjax(attendanceLocationRiskService.markIgnored(id, getUserId(), remark(body)));
    }

    @PreAuthorize("@ss.hasPermi('system:locationRisk:edit') or @ss.hasPermi('system:record:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @PutMapping("/confirm/{id}")
    public AjaxResult confirm(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body)
    {
        return toAjax(attendanceLocationRiskService.markConfirmed(id, getUserId(), remark(body)));
    }

    @PreAuthorize("@ss.hasPermi('system:locationRisk:edit') or @ss.hasPermi('system:record:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @PutMapping("/pending/{id}")
    public AjaxResult pending(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body)
    {
        return toAjax(attendanceLocationRiskService.markPending(id, getUserId(), remark(body)));
    }

    @PreAuthorize("@ss.hasPermi('system:locationRisk:remove') or @ss.hasPermi('system:record:remove') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @Log(title = "定位风险", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(attendanceLocationRiskService.deleteAttendanceLocationRiskByIds(ids));
    }

    private String remark(Map<String, Object> body)
    {
        if (body == null || body.get("remark") == null) {
            return "";
        }
        return StringUtils.left(StringUtils.trimToEmpty(String.valueOf(body.get("remark"))), 500);
    }
}
