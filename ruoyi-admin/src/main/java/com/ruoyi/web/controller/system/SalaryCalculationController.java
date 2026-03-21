package com.ruoyi.web.controller.system;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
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
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.salary.SalaryCalculation;
import com.ruoyi.system.service.ISalaryCalculationService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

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
    @Autowired
    private ISalaryCalculationService salaryCalculationService;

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

    /** 获取工资详情 */
    @Operation(summary = "获取工资详情")
    @PreAuthorize("@ss.hasPermi('salary:calculation:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(salaryCalculationService.selectSalaryCalculationById(id));
    }

    /** 计算单个员工工资 */
    @Operation(summary = "计算单个员工工资")
    @PreAuthorize("@ss.hasPermi('salary:calculation:calculate')")
    @Log(title = "工资计算", businessType = BusinessType.INSERT)
    @PostMapping("/calculate")
    public AjaxResult calculate(@RequestParam Long employeeId, @RequestParam String month)
    {
        return success(salaryCalculationService.calculateSalary(employeeId, month));
    }

    /** 批量计算全公司工资 */
    @Operation(summary = "批量计算全公司工资")
    @PreAuthorize("@ss.hasPermi('salary:calculation:calculate')")
    @Log(title = "批量工资计算", businessType = BusinessType.INSERT)
    @PostMapping("/batchCalculate")
    public AjaxResult batchCalculate(@RequestParam String month)
    {
        int count = salaryCalculationService.batchCalculateSalary(month);
        return success("成功计算 " + count + " 人工资");
    }

    /** 重新计算工资 */
    @Operation(summary = "重新计算工资")
    @PreAuthorize("@ss.hasPermi('salary:calculation:calculate')")
    @Log(title = "重新计算工资", businessType = BusinessType.UPDATE)
    @PostMapping("/recalculate/{id}")
    public AjaxResult recalculate(@PathVariable Long id)
    {
        return success(salaryCalculationService.recalculateSalary(id));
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
        return toAjax(salaryCalculationService.deleteSalaryCalculationByIds(ids));
    }
}
