package com.ruoyi.web.controller.system;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.IOperationGrayAccessService;
import com.ruoyi.system.service.IOperationDashboardService;

/**
 * 运营驾驶舱Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/operation/dashboard")
public class OperationDashboardController extends BaseController
{
    private final IOperationDashboardService operationDashboardService;
    private final IOperationGrayAccessService operationGrayAccessService;

    public OperationDashboardController(IOperationDashboardService operationDashboardService,
        IOperationGrayAccessService operationGrayAccessService)
    {
        this.operationDashboardService = operationDashboardService;
        this.operationGrayAccessService = operationGrayAccessService;
    }

    @ModelAttribute
    public void checkGrayAccess()
    {
        operationGrayAccessService.checkAccess(SecurityUtils.getUsername());
    }

    /**
     * 总览卡片数据
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/overview")
    public AjaxResult overview()
    {
        return success(operationDashboardService.getOverview());
    }

    /**
     * 渠道趋势折线数据
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/trend")
    public AjaxResult trend()
    {
        return success(operationDashboardService.getChannelTrend());
    }

    /**
     * 内容热度排行榜
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/hotContents")
    public AjaxResult hotContents(@RequestParam(defaultValue = "10") Integer limit)
    {
        return success(operationDashboardService.getHotContents(limit));
    }

    /**
     * 互动峰值时段
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/peakHours")
    public AjaxResult peakHours()
    {
        return success(operationDashboardService.getPeakHourStats());
    }

    /**
     * 渠道转化漏斗
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/funnel")
    public AjaxResult funnel()
    {
        return success(operationDashboardService.getFunnelData());
    }

    /**
     * 渠道贡献占比与ROI
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/channelRoi")
    public AjaxResult channelRoi()
    {
        return success(operationDashboardService.getChannelRoiData());
    }

    /**
     * 线索实时看板
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/leadRealtime")
    public AjaxResult leadRealtime(@RequestParam(defaultValue = "20") Integer limit)
    {
        return success(operationDashboardService.getRealtimeLeads(limit));
    }

    /**
     * 高意向与超时预警汇总
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/leadAlerts")
    public AjaxResult leadAlerts()
    {
        return success(operationDashboardService.getLeadAlertSummary());
    }

    /**
     * 人员处理时效排行
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/staffTimeliness")
    public AjaxResult staffTimeliness(@RequestParam(defaultValue = "10") Integer limit)
    {
        return success(operationDashboardService.getStaffTimelinessRanking(limit));
    }

    /**
     * 跟进转化排行
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/staffFollowupConversion")
    public AjaxResult staffFollowupConversion(@RequestParam(defaultValue = "10") Integer limit)
    {
        return success(operationDashboardService.getStaffFollowupConversionRanking(limit));
    }

    /**
     * 有效线索贡献排行
     */
    @PreAuthorize("@ss.hasPermi('operation:dashboard:list')")
    @GetMapping("/staffLeadContribution")
    public AjaxResult staffLeadContribution(@RequestParam(defaultValue = "10") Integer limit)
    {
        return success(operationDashboardService.getStaffLeadContributionRanking(limit));
    }
}
