package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.salary.SalaryCalculation;
import com.ruoyi.system.service.ISalaryCalculationService;
import com.ruoyi.web.service.SalaryRealtimeService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 工资计算Controller
 *
 * @author ruoyi
 */
@Tag(name = "工资计算管理")
@RestController
@RequestMapping("/salary/calculation")
public class SalaryCalculationController extends BaseController
{
    private static final Long FINANCE_DEPT_ID = 103L;
    private static final Set<String> SALARY_VIEW_ALL_ROLE_KEYS = Set.of("admin", "general_manager", "finance_manager", "finance_staff");

    @Autowired
    private ISalaryCalculationService salaryCalculationService;

    @Autowired
    private SalaryRealtimeService salaryRealtimeService;

    private boolean canViewAllSalary()
    {
        if (SecurityUtils.isAdmin(SecurityUtils.getUserId()))
        {
            return true;
        }
        if (FINANCE_DEPT_ID.equals(SecurityUtils.getDeptId()))
        {
            return true;
        }
        List<SysRole> roles = SecurityUtils.getLoginUser().getUser().getRoles();
        if (roles == null)
        {
            return false;
        }
        Set<String> roleKeys = roles.stream()
            .map(SysRole::getRoleKey)
            .filter(key -> key != null && !key.isEmpty())
            .collect(Collectors.toSet());
        return roleKeys.stream().anyMatch(SALARY_VIEW_ALL_ROLE_KEYS::contains);
    }

    /** 查询工资列表 */
    @Operation(summary = "查询工资列表")
    @PreAuthorize("@ss.hasPermi('salary:calculation:list')")
    @GetMapping("/list")
    public TableDataInfo list(SalaryCalculation query)
    {
        startPage();
        List<SalaryCalculation> list = salaryCalculationService.selectSalaryCalculationList(query);
        return getDataTable(list);
    }

    /** 订阅工资实时更新事件 */
    @Operation(summary = "订阅工资实时更新事件")
    @PreAuthorize("@ss.hasPermi('salary:calculation:list')")
    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(@RequestParam(required = false) String month)
    {
        return salaryRealtimeService.subscribe(month);
    }

    /** 获取工资详情 */
    @Operation(summary = "获取工资详情")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        SalaryCalculation salary = salaryCalculationService.selectSalaryCalculationById(id);
        if (salary != null && !canViewAllSalary() && !getUserId().equals(salary.getEmployeeId()))
        {
            return error("您没有权限查看该员工薪资");
        }
        return success(salary);
    }

    /** 计算单个员工工资 */
    @Operation(summary = "计算单个员工工资")
    @PreAuthorize("@ss.hasPermi('salary:calculation:calculate')")
    @Log(title = "工资计算", businessType = BusinessType.INSERT)
    @PostMapping("/calculate")
    public AjaxResult calculate(@RequestParam Long employeeId, @RequestParam String month)
    {
        SalaryCalculation salary = salaryCalculationService.calculateSalary(employeeId, month);
        salaryRealtimeService.publishSalaryChanged(salary.getEmployeeId(), salary.getEmployeeName(), salary.getMonth(), true);
        return success(salary);
    }

    /** 批量计算全公司工资 */
    @Operation(summary = "批量计算全公司工资")
    @PreAuthorize("@ss.hasPermi('salary:calculation:calculate')")
    @Log(title = "批量工资计算", businessType = BusinessType.INSERT)
    @PostMapping("/batchCalculate")
    public AjaxResult batchCalculate(@RequestParam String month)
    {
        int count = salaryCalculationService.batchCalculateSalary(month);
        salaryRealtimeService.publishSalaryChanged(0L, "", month, count > 0);
        return success("成功计算 " + count + " 人工资");
    }

    /** 重新计算工资 */
    @Operation(summary = "重新计算工资")
    @PreAuthorize("@ss.hasPermi('salary:calculation:calculate')")
    @Log(title = "重新计算工资", businessType = BusinessType.UPDATE)
    @PostMapping("/recalculate/{id}")
    public AjaxResult recalculate(@PathVariable Long id)
    {
        SalaryCalculation salary = salaryCalculationService.recalculateSalary(id);
        salaryRealtimeService.publishSalaryChanged(salary.getEmployeeId(), salary.getEmployeeName(), salary.getMonth(), true);
        return success(salary);
    }

    /** 导出工资数据 */
    @Operation(summary = "导出工资数据")
    @PreAuthorize("@ss.hasPermi('salary:calculation:export')")
    @Log(title = "工资数据导出", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, SalaryCalculation query)
    {
        List<SalaryCalculation> list = salaryCalculationService.selectSalaryCalculationList(query);
        ExcelUtil<SalaryCalculation> util = new ExcelUtil<>(SalaryCalculation.class);
        util.exportExcel(response, list, "工资数据");
    }

    /** 删除工资记录 */
    @Operation(summary = "删除工资记录")
    @PreAuthorize("@ss.hasPermi('salary:calculation:remove')")
    @Log(title = "删除工资记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        int rows = salaryCalculationService.deleteSalaryCalculationByIds(ids);
        salaryRealtimeService.publishSalaryChanged(0L, "", "", rows > 0);
        return toAjax(rows);
    }
}
