package com.ruoyi.web.controller.system;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.IDashboardService;

/**
 * 仪表盘 Controller
 */
@RestController
@RequestMapping("/system/dashboard")
public class DashboardController extends BaseController
{
    @Autowired
    private IDashboardService dashboardService;

    /**
     * 获取仪表盘数据（根据当前登录用户角色自动适配）
     */
    @GetMapping
    public AjaxResult getDashboardData()
    {
        return success(dashboardService.getDashboardData());
    }

    /**
     * 获取待审批数量（轻量 API，用于 APP 轮询）
     */
    @GetMapping("/pending-count")
    public AjaxResult getPendingCount()
    {
        return success(dashboardService.getPendingCount());
    }

    /**
     * 获取按类型分类的待审批数量（用于 APP 轮询显示通知）
     */
    @GetMapping("/pending-count-by-type")
    public AjaxResult getPendingCountByType()
    {
        return success(dashboardService.getPendingCountByType());
    }

    /**
     * 标记消息已读
     */
    @PostMapping("/markRead")
    public AjaxResult markMessageRead(@RequestParam String type, @RequestParam Long id)
    {
        dashboardService.markMessageRead(type, id);
        return success();
    }

    /**
     * 按类型标记当前用户的所有该类型消息已读
     */
    @PostMapping("/markAllRead")
    public AjaxResult markTypeAllRead(@RequestParam String type)
    {
        dashboardService.markTypeAllRead(type);
        return success();
    }
}
