package com.ruoyi.web.controller.system;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.MakeupClockApplication;
import com.ruoyi.system.service.IMakeupClockApplicationService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 补卡申请Controller
 *
 * 权限矩阵：
 * - 查看：审批角色(1–4)看全员，其余只看本人
 * - 审批：超管、总经理、行政部主管/员工
 * - 导出：仅超管、总经理、行政部（菜单权限 system:makeup:export）
 * - 修改/删除：审批角色可操作他人；普通员工仅可改删本人且待审批的单据
 * - 新增：除总经理外需打卡人员（总经理不打卡；超管可新增便于测试）
 *
 * @author 伊甸
 * @date 2026-02-20
 */
@RestController
@RequestMapping("/system/makeup")
public class MakeupClockApplicationController extends BaseController
{
    @Autowired
    private IMakeupClockApplicationService makeupClockApplicationService;

    @Autowired
    private com.ruoyi.system.mapper.AttendanceRecordMapper attendanceRecordMapper;

    /** 管理角色 */
    private static final Set<Long> ADMIN_ROLE_IDS = Set.of(1L, 2L, 3L, 4L);

    private Set<Long> getCurrentRoleIds()
    {
        return SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .map(role -> role.getRoleId()).collect(Collectors.toSet());
    }

    private boolean isAdmin(Set<Long> roleIds)
    {
        return roleIds.stream().anyMatch(ADMIN_ROLE_IDS::contains);
    }

    /** 查询补卡申请列表（非管理角色只能看自己的） */
    @PreAuthorize("@ss.hasPermi('system:makeup:list')")
    @GetMapping("/list")
    public TableDataInfo list(MakeupClockApplication makeupClockApplication)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            makeupClockApplication.setEmployeeId(SecurityUtils.getUserId());
        }
        startPage();
        List<MakeupClockApplication> list = makeupClockApplicationService.selectMakeupClockApplicationList(makeupClockApplication);
        return getDataTable(list);
    }

    /** 导出补卡申请列表（非管理角色只导出自己的） */
    @PreAuthorize("@ss.hasPermi('system:makeup:export')")
    @Log(title = "补卡申请", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, MakeupClockApplication makeupClockApplication)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            makeupClockApplication.setEmployeeId(SecurityUtils.getUserId());
        }
        List<MakeupClockApplication> list = makeupClockApplicationService.selectMakeupClockApplicationList(makeupClockApplication);
        ExcelUtil<MakeupClockApplication> util = new ExcelUtil<MakeupClockApplication>(MakeupClockApplication.class);
        util.exportExcel(response, list, "补卡申请数据");
    }

    /**
     * 获取补卡申请详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:makeup:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        MakeupClockApplication m = makeupClockApplicationService.selectMakeupClockApplicationById(id);
        if (m == null)
        {
            return error("补卡申请不存在");
        }
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds) && !m.getEmployeeId().equals(getUserId()))
        {
            return error("无权查看该补卡申请");
        }
        return success(m);
    }

    /**
     * 新增补卡申请
     */
    @PreAuthorize("@ss.hasPermi('system:makeup:add')")
    @Log(title = "补卡申请", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody MakeupClockApplication makeupClockApplication)
    {
        if (SecurityUtils.hasRole("general_manager") && !SecurityUtils.isAdmin()) {
            throw new ServiceException("总经理无需提交补卡申请");
        }
        return toAjax(makeupClockApplicationService.insertMakeupClockApplication(makeupClockApplication));
    }

    /**
     * 修改补卡申请
     */
    @PreAuthorize("@ss.hasPermi('system:makeup:edit')")
    @Log(title = "补卡申请", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody MakeupClockApplication makeupClockApplication)
    {
        return toAjax(makeupClockApplicationService.updateMakeupClockApplication(makeupClockApplication));
    }

    /**
     * 删除补卡申请
     */
    @PreAuthorize("@ss.hasPermi('system:makeup:remove')")
    @Log(title = "补卡申请", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(makeupClockApplicationService.deleteMakeupClockApplicationByIds(ids));
    }

    /**
     * 审批通过补卡申请
     */
    @PreAuthorize("@ss.hasPermi('system:makeup:approve')")
    @Log(title = "补卡审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve/{id}")
    public AjaxResult approve(@PathVariable Long id)
    {
        Long approverId = getUserId();
        return toAjax(makeupClockApplicationService.approveMakeupClockApplication(id, approverId));
    }

    /**
     * 审批拒绝补卡申请
     */
    @PreAuthorize("@ss.hasPermi('system:makeup:approve')")
    @Log(title = "补卡审批", businessType = BusinessType.UPDATE)
    @PutMapping("/reject/{id}")
    public AjaxResult reject(@PathVariable Long id, @RequestBody String rejectReason)
    {
        Long approverId = getUserId();
        return toAjax(makeupClockApplicationService.rejectMakeupClockApplication(id, approverId, rejectReason));
    }

    /** 查询当前用户近3天内有考勤异常的日期（供补卡日期选择器使用） */
    @PreAuthorize("@ss.hasPermi('system:makeup:add')")
    @GetMapping("/abnormalDates")
    public AjaxResult getAbnormalDates()
    {
        if (SecurityUtils.hasRole("general_manager") && !SecurityUtils.isAdmin()) {
            return success(Collections.emptyList());
        }
        Long employeeId = SecurityUtils.getUserId();
        List<String> dates = attendanceRecordMapper.selectAbnormalDates(employeeId);
        return success(dates);
    }

    /**
     * 可补卡异常槽位（日期+上班/下班），同一天可两条；已存在待审批同槽位的不返回
     */
    @PreAuthorize("@ss.hasPermi('system:makeup:add')")
    @GetMapping("/abnormalSlots")
    public AjaxResult abnormalSlots()
    {
        if (SecurityUtils.hasRole("general_manager") && !SecurityUtils.isAdmin()) {
            return success(Collections.emptyList());
        }
        Long employeeId = SecurityUtils.getUserId();
        return success(attendanceRecordMapper.selectAbnormalMakeupSlots(employeeId));
    }
}
