package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.DayOffRequest;
import com.ruoyi.system.domain.vo.DayOffQuotaSummary;
import com.ruoyi.system.service.IDayOffRequestService;

/**
 * 调休申请Controller
 *
 * 权限矩阵：
 * - 所有角色均可查看（管理角色看全部，其他角色只看自己）
 * - 安排/审批/删除：超级管理员(1)、总经理(2)、行政部主管(3)、行政部员工(4)
 *
 * @author 伊甸
 * @date 2026-02-27
 */
@RestController
@RequestMapping("/system/dayoff")
public class DayOffRequestController extends BaseController
{
    @Autowired
    private IDayOffRequestService dayOffRequestService;

    /** 管理角色（可查看全部、安排/审批/删除） */
    private static final Set<Long> ADMIN_ROLE_IDS = Set.of(1L, 2L, 3L, 4L);

    /** 总经理角色（>=3天调休审批） */
    private static final Set<Long> GM_ROLE_IDS = Set.of(1L, 2L);

    private Set<Long> getCurrentRoleIds()
    {
        return SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .map(role -> role.getRoleId()).collect(Collectors.toSet());
    }

    private boolean isAdmin(Set<Long> roleIds)
    {
        return roleIds.stream().anyMatch(ADMIN_ROLE_IDS::contains);
    }

    /** 查询调休申请列表（非管理角色只能看自己的） */
    @PreAuthorize("@ss.hasPermi('system:dayoff:list')")
    @GetMapping("/list")
    public TableDataInfo list(DayOffRequest dayOffRequest)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            dayOffRequest.setEmployeeId(SecurityUtils.getUserId());
        }
        startPage();
        List<DayOffRequest> list = dayOffRequestService.selectDayOffRequestList(dayOffRequest);
        return getDataTable(list);
    }

    /** 导出调休申请列表（非管理角色只导出自己的） */
    @PreAuthorize("@ss.hasPermi('system:dayoff:export')")
    @Log(title = "调休申请", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(DayOffRequest dayOffRequest, jakarta.servlet.http.HttpServletResponse response)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            dayOffRequest.setEmployeeId(SecurityUtils.getUserId());
        }
        List<DayOffRequest> list = dayOffRequestService.selectDayOffRequestList(dayOffRequest);
        ExcelUtil<DayOffRequest> util = new ExcelUtil<>(DayOffRequest.class);
        util.exportExcel(response, list, "调休申请数据");
    }

    /** 获取调休申请详细信息 */
    @PreAuthorize("@ss.hasPermi('system:dayoff:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(dayOffRequestService.selectDayOffRequestById(id));
    }

    /** 获取当前用户调休额度（月度汇总） */
    @PreAuthorize("@ss.hasPermi('system:dayoff:list')")
    @GetMapping("/quota")
    public AjaxResult getQuota(@RequestParam(value = "month", required = false) String month)
    {
        YearMonth yearMonth = YearMonth.now();
        if (StringUtils.isNotEmpty(month)) {
            try {
                yearMonth = YearMonth.parse(month);
            } catch (DateTimeParseException ex) {
                return AjaxResult.error("月份格式错误，示例：2026-04");
            }
        }
        DayOffQuotaSummary summary = dayOffRequestService.getMonthlyQuotaSummary(SecurityUtils.getUserId(), yearMonth);
        return success(summary);
    }

    /** 员工提交调休申请 */
    @PreAuthorize("@ss.hasPermi('system:dayoff:add')")
    @Log(title = "调休申请", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody DayOffRequest dayOffRequest)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            // 非管理角色：强制使用当前用户信息，防止伪造
            var user = SecurityUtils.getLoginUser().getUser();
            dayOffRequest.setEmployeeId(user.getUserId());
            dayOffRequest.setEmployeeName(user.getNickName());
            dayOffRequest.setDeptId(user.getDeptId());
            dayOffRequest.setDeptName(user.getDept() != null ? user.getDept().getDeptName() : "");
        }
        dayOffRequest.setApplyType(1);
        dayOffRequest.setStatus(0);
        return toAjax(dayOffRequestService.insertDayOffRequest(dayOffRequest));
    }

    /** 管理员直接安排调休（免审批） */
    @PreAuthorize("@ss.hasPermi('system:dayoff:add')")
    @Log(title = "调休安排", businessType = BusinessType.INSERT)
    @PostMapping("/assign")
    public AjaxResult assign(@RequestBody DayOffRequest dayOffRequest)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            return error("您没有权限安排调休");
        }
        return toAjax(dayOffRequestService.assignDayOff(dayOffRequest));
    }

    /** 审批通过（<3天行政部可批，>=3天仅总经理可批） */
    @PreAuthorize("@ss.hasPermi('system:dayoff:edit')")
    @Log(title = "调休审批", businessType = BusinessType.UPDATE)
    @PutMapping("/approve/{id}")
    public AjaxResult approve(@PathVariable Long id, @RequestBody(required = false) DayOffRequest request)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            return error("您没有权限审批调休申请");
        }
        // 根据天数判断审批权限
        DayOffRequest dayOff = dayOffRequestService.selectDayOffRequestById(id);
        if (dayOff != null && dayOff.getDayOffDays() != null
            && dayOff.getDayOffDays().doubleValue() >= 3.0
            && roleIds.stream().noneMatch(GM_ROLE_IDS::contains))
        {
            return error("调休>=3天需要总经理审批");
        }
        String remark = request != null ? request.getApproveRemark() : null;
        return toAjax(dayOffRequestService.approve(id, remark));
    }

    /** 审批拒绝 */
    @PreAuthorize("@ss.hasPermi('system:dayoff:edit')")
    @Log(title = "调休审批", businessType = BusinessType.UPDATE)
    @PutMapping("/reject/{id}")
    public AjaxResult reject(@PathVariable Long id, @RequestBody(required = false) DayOffRequest request)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            return error("您没有权限审批调休申请");
        }
        String remark = request != null ? request.getApproveRemark() : null;
        return toAjax(dayOffRequestService.reject(id, remark));
    }

    /** 删除调休申请 */
    @PreAuthorize("@ss.hasPermi('system:dayoff:remove')")
    @Log(title = "调休申请", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        Set<Long> roleIds = getCurrentRoleIds();
        if (!isAdmin(roleIds))
        {
            return error("您没有权限删除调休申请");
        }
        return toAjax(dayOffRequestService.deleteDayOffRequestByIds(ids));
    }

    /** 员工撤销调休申请（仅待审批状态可撤销） */
    @PreAuthorize("@ss.hasPermi('system:dayoff:edit')")
    @Log(title = "调休撤销", businessType = BusinessType.UPDATE)
    @PutMapping("/cancel/{id}")
    public AjaxResult cancel(@PathVariable Long id)
    {
        return toAjax(dayOffRequestService.cancel(id));
    }
}
