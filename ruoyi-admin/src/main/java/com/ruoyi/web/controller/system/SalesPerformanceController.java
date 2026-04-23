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
    /**
     * 除菜单分配的 system:sales:* 外，招商部主管/员工、总经理也可调用接口；
     * 谁能看哪些人、改哪些目标由 {@link ISalesPerformanceService} 再限制。
     * <p>注意：{@code @PreAuthorize} 的 SpEL 不能引用本类静态常量，角色列表须写在注解字面量中。</p>
     */
    @Autowired
    private ISalesPerformanceService salesPerformanceService;

    @PreAuthorize("@ss.hasPermi('system:sales:list') or @ss.hasAnyRoles('sales_manager,sales_staff,general_manager')")
    @GetMapping("/data")
    public AjaxResult getData(@RequestParam Integer year, @RequestParam String targetType) {
        List<Map<String, Object>> data = salesPerformanceService.getSalesPerformanceData(year, targetType);
        return AjaxResult.success(data);
    }

    @PreAuthorize("@ss.hasPermi('system:sales:list') or @ss.hasAnyRoles('sales_manager,sales_staff,general_manager')")
    @GetMapping("/users")
    public AjaxResult getUsers() {
        List<Map<String, Object>> users = salesPerformanceService.getMarketingDeptUsers();
        return AjaxResult.success(users);
    }

    @PreAuthorize("@ss.hasPermi('system:sales:list') or @ss.hasAnyRoles('sales_manager,general_manager')")
    @GetMapping("/overview")
    public AjaxResult getOverview(@RequestParam(required = false) Integer year) {
        return AjaxResult.success(salesPerformanceService.getMarketingOverview(year));
    }

    @PreAuthorize("@ss.hasPermi('system:sales:edit') or @ss.hasAnyRoles('sales_manager,sales_staff,general_manager')")
    @PostMapping("/target")
    public AjaxResult saveTarget(@RequestBody SalesTarget salesTarget) {
        return toAjax(salesPerformanceService.saveSalesTarget(salesTarget));
    }

    @PreAuthorize("@ss.hasPermi('system:sales:remove') or @ss.hasAnyRoles('sales_manager,sales_staff,general_manager')")
    @DeleteMapping("/target/{targetId}")
    public AjaxResult deleteTarget(@PathVariable Long targetId) {
        return toAjax(salesPerformanceService.deleteSalesTarget(targetId));
    }
}
