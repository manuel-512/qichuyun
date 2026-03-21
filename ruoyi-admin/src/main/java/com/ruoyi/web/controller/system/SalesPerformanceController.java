package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.domain.SalesTarget;
import com.ruoyi.system.service.ISalesPerformanceService;

@RestController
@RequestMapping("/system/sales/performance")
public class SalesPerformanceController extends BaseController
{
    @Autowired
    private ISalesPerformanceService salesPerformanceService;

    @PreAuthorize("@ss.hasPermi('system:sales:list')")
    @GetMapping("/data")
    public AjaxResult getData(@RequestParam Integer year, @RequestParam String targetType) {
        List<Map<String, Object>> data = salesPerformanceService.getSalesPerformanceData(year, targetType);
        return AjaxResult.success(data);
    }

    @PreAuthorize("@ss.hasPermi('system:sales:list')")
    @GetMapping("/users")
    public AjaxResult getUsers() {
        List<Map<String, Object>> users = salesPerformanceService.getMarketingDeptUsers();
        return AjaxResult.success(users);
    }

    @PreAuthorize("@ss.hasPermi('system:sales:edit')")
    @PostMapping("/target")
    public AjaxResult saveTarget(@RequestBody SalesTarget salesTarget) {
        return toAjax(salesPerformanceService.saveSalesTarget(salesTarget));
    }

    @PreAuthorize("@ss.hasPermi('system:sales:remove')")
    @DeleteMapping("/target/{targetId}")
    public AjaxResult deleteTarget(@PathVariable Long targetId) {
        return toAjax(salesPerformanceService.deleteSalesTarget(targetId));
    }
}
