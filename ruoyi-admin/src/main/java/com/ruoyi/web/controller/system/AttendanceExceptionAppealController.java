package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Map;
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
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AttendanceExceptionAppeal;
import com.ruoyi.system.service.IAttendanceExceptionAppealService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 考勤异常申诉Controller
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@RestController
@RequestMapping("/system/appeal")
public class AttendanceExceptionAppealController extends BaseController
{
    @Autowired
    private IAttendanceExceptionAppealService attendanceExceptionAppealService;

    /**
     * 查询考勤异常申诉列表
     */
    @PreAuthorize("@ss.hasPermi('system:appeal:list')")
    @GetMapping("/list")
    public TableDataInfo list(AttendanceExceptionAppeal attendanceExceptionAppeal)
    {
        startPage();
        List<AttendanceExceptionAppeal> list = attendanceExceptionAppealService.selectAttendanceExceptionAppealList(attendanceExceptionAppeal);
        return getDataTable(list);
    }

    /**
     * 导出考勤异常申诉列表
     */
    @PreAuthorize("@ss.hasPermi('system:appeal:export')")
    @Log(title = "考勤异常申诉", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AttendanceExceptionAppeal attendanceExceptionAppeal)
    {
        List<AttendanceExceptionAppeal> list = attendanceExceptionAppealService.selectAttendanceExceptionAppealList(attendanceExceptionAppeal);
        ExcelUtil<AttendanceExceptionAppeal> util = new ExcelUtil<AttendanceExceptionAppeal>(AttendanceExceptionAppeal.class);
        util.exportExcel(response, list, "考勤异常申诉数据");
    }

    /**
     * 获取考勤异常申诉详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:appeal:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(attendanceExceptionAppealService.selectAttendanceExceptionAppealById(id));
    }

    /**
     * 新增考勤异常申诉
     */
    @PreAuthorize("@ss.hasPermi('system:appeal:add')")
    @Log(title = "考勤异常申诉", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AttendanceExceptionAppeal attendanceExceptionAppeal)
    {
        return toAjax(attendanceExceptionAppealService.insertAttendanceExceptionAppeal(attendanceExceptionAppeal));
    }

    /**
     * 修改考勤异常申诉
     */
    @PreAuthorize("@ss.hasPermi('system:appeal:edit')")
    @Log(title = "考勤异常申诉", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AttendanceExceptionAppeal attendanceExceptionAppeal)
    {
        return toAjax(attendanceExceptionAppealService.updateAttendanceExceptionAppeal(attendanceExceptionAppeal));
    }

    /**
     * 删除考勤异常申诉
     */
    @PreAuthorize("@ss.hasPermi('system:appeal:remove')")
    @Log(title = "考勤异常申诉", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(attendanceExceptionAppealService.deleteAttendanceExceptionAppealByIds(ids));
    }

    /**
     * 审批通过考勤异常申诉
     */
    @PreAuthorize("@ss.hasPermi('system:appeal:approve')")
    @Log(title = "考勤异常申诉审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve/{id}")
    public AjaxResult approve(@PathVariable Long id, @RequestBody Map<String, String> params)
    {
        Long approverId = SecurityUtils.getUserId();
        String approvalOpinion = params.get("approvalOpinion");
        return toAjax(attendanceExceptionAppealService.approveAppeal(id, approverId, approvalOpinion));
    }

    /**
     * 审批拒绝考勤异常申诉
     */
    @PreAuthorize("@ss.hasPermi('system:appeal:approve')")
    @Log(title = "考勤异常申诉审批", businessType = BusinessType.UPDATE)
    @PutMapping("/reject/{id}")
    public AjaxResult reject(@PathVariable Long id, @RequestBody Map<String, String> params)
    {
        Long approverId = SecurityUtils.getUserId();
        String approvalOpinion = params.get("approvalOpinion");
        return toAjax(attendanceExceptionAppealService.rejectAppeal(id, approverId, approvalOpinion));
    }
}
