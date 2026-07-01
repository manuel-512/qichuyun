package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.salary.SalaryRules;
import com.ruoyi.system.service.ISalaryRulesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 工资规则配置Controller
 *
 * @author ruoyi
 */
@Tag(name = "工资规则配置")
@RestController
@RequestMapping("/salary/rules")
public class SalaryRulesController extends BaseController
{
    @Autowired
    private ISalaryRulesService salaryRulesService;

    /** 查询工资规则列表 */
    @Operation(summary = "查询工资规则列表")
    @PreAuthorize("@ss.hasPermi('salary:rules:list')")
    @GetMapping("/list")
    public TableDataInfo list(SalaryRules salaryRules)
    {
        startPage();
        List<SalaryRules> list = salaryRulesService.selectSalaryRulesList(salaryRules);
        return getDataTable(list);
    }

    /** 获取工资规则详情 */
    @Operation(summary = "获取工资规则详情")
    @PreAuthorize("@ss.hasPermi('salary:rules:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(salaryRulesService.selectSalaryRulesById(id));
    }

    /** 获取默认规则 */
    @Operation(summary = "获取默认规则")
    @PreAuthorize("@ss.hasPermi('salary:rules:query')")
    @GetMapping("/default")
    public AjaxResult getDefault()
    {
        return success(salaryRulesService.selectDefaultRules());
    }

    /** 新增工资规则 */
    @Operation(summary = "新增工资规则")
    @PreAuthorize("@ss.hasPermi('salary:rules:add')")
    @Log(title = "工资规则配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody SalaryRules salaryRules)
    {
        return toAjax(salaryRulesService.insertSalaryRules(salaryRules));
    }

    /** 修改工资规则 */
    @Operation(summary = "修改工资规则")
    @PreAuthorize("@ss.hasPermi('salary:rules:edit')")
    @Log(title = "工资规则配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody SalaryRules salaryRules)
    {
        return toAjax(salaryRulesService.updateSalaryRules(salaryRules));
    }

    /** 删除工资规则 */
    @Operation(summary = "删除工资规则")
    @PreAuthorize("@ss.hasPermi('salary:rules:remove')")
    @Log(title = "工资规则配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(salaryRulesService.deleteSalaryRulesByIds(ids));
    }
}
