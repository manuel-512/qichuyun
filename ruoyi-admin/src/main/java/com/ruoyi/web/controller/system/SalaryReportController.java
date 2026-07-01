package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.salary.SalaryCalculation;
import com.ruoyi.system.service.ISalaryReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 工资报表Controller
 *
 * @author ruoyi
 */
@Tag(name = "工资报表")
@RestController
@RequestMapping("/salary/report")
public class SalaryReportController extends BaseController
{
    private static final Long FINANCE_DEPT_ID = 103L;
    private static final Set<String> SALARY_VIEW_ALL_ROLE_KEYS = Set.of("admin", "general_manager", "finance_manager", "finance_staff");

    @Autowired
    private ISalaryReportService salaryReportService;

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

    /** 个人工资报表 */
    @Operation(summary = "个人工资报表")
    @GetMapping("/personal/{employeeId}")
    public AjaxResult personalReport(@PathVariable Long employeeId)
    {
        if (!canViewAllSalary())
        {
            employeeId = getUserId();
        }
        return success(salaryReportService.personalReport(employeeId));
    }

    /** 部门工资报表 */
    @Operation(summary = "部门工资报表")
    @PreAuthorize("@ss.hasPermi('salary:report:list')")
    @GetMapping("/dept")
    public TableDataInfo deptReport(@RequestParam String deptName, @RequestParam String month)
    {
        if (!canViewAllSalary())
        {
            return getDataTable(List.of());
        }
        startPage();
        List<SalaryCalculation> list = salaryReportService.deptReport(deptName, month);
        return getDataTable(list);
    }

    /** 全公司工资报表 */
    @Operation(summary = "全公司工资报表")
    @PreAuthorize("@ss.hasPermi('salary:report:list')")
    @GetMapping("/company")
    public TableDataInfo companyReport(@RequestParam String month)
    {
        if (!canViewAllSalary())
        {
            return getDataTable(List.of());
        }
        startPage();
        List<SalaryCalculation> list = salaryReportService.companyReport(month);
        return getDataTable(list);
    }

    /** 全公司工资统计 */
    @Operation(summary = "全公司工资统计")
    @PreAuthorize("@ss.hasPermi('salary:report:list')")
    @GetMapping("/statistics/company")
    public AjaxResult companyStatistics(@RequestParam String month)
    {
        if (!canViewAllSalary())
        {
            return error("您没有权限查看全员薪资统计");
        }
        return success(salaryReportService.companyStatistics(month));
    }

    /** 部门工资统计 */
    @Operation(summary = "部门工资统计")
    @PreAuthorize("@ss.hasPermi('salary:report:list')")
    @GetMapping("/statistics/dept")
    public AjaxResult deptStatistics(@RequestParam String month)
    {
        if (!canViewAllSalary())
        {
            return error("您没有权限查看全员薪资统计");
        }
        return success(salaryReportService.deptStatistics(month));
    }

    /** 导出全公司工资报表 */
    @Operation(summary = "导出全公司工资报表")
    @PreAuthorize("@ss.hasPermi('salary:report:list')")
    @Log(title = "工资报表导出", businessType = BusinessType.EXPORT)
    @PostMapping("/company/export")
    public void exportCompany(HttpServletResponse response, @RequestParam String month)
    {
        if (!canViewAllSalary())
        {
            throw new RuntimeException("您没有权限导出全员薪资报表");
        }
        List<SalaryCalculation> list = salaryReportService.companyReport(month);
        ExcelUtil<SalaryCalculation> util = new ExcelUtil<>(SalaryCalculation.class);
        util.exportExcel(response, list, "工资报表");
    }
}
