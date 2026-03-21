package com.ruoyi.web.controller.system;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.IOperationAttributionService;

/**
 * 转化归因报表Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/operation/attribution")
public class OperationAttributionController extends BaseController
{
    private final IOperationAttributionService operationAttributionService;

    public OperationAttributionController(IOperationAttributionService operationAttributionService)
    {
        this.operationAttributionService = operationAttributionService;
    }

    /**
     * 首触归因
     */
    @PreAuthorize("@ss.hasPermi('operation:attribution:query')")
    @GetMapping("/firstTouch")
    public AjaxResult firstTouch(@RequestParam(defaultValue = "6") Integer months)
    {
        return success(operationAttributionService.getFirstTouchAttribution(months));
    }

    /**
     * 末触归因
     */
    @PreAuthorize("@ss.hasPermi('operation:attribution:query')")
    @GetMapping("/lastTouch")
    public AjaxResult lastTouch(@RequestParam(defaultValue = "6") Integer months)
    {
        return success(operationAttributionService.getLastTouchAttribution(months));
    }

    /**
     * 多触点（线性）归因
     */
    @PreAuthorize("@ss.hasPermi('operation:attribution:query')")
    @GetMapping("/multiTouch")
    public AjaxResult multiTouch(@RequestParam(defaultValue = "6") Integer months)
    {
        return success(operationAttributionService.getMultiTouchAttribution(months));
    }

    /**
     * 渠道转化时长
     */
    @PreAuthorize("@ss.hasPermi('operation:attribution:query')")
    @GetMapping("/channelDuration")
    public AjaxResult channelDuration(@RequestParam(defaultValue = "6") Integer months)
    {
        return success(operationAttributionService.getChannelConversionDuration(months));
    }

    /**
     * 渠道成交贡献
     */
    @PreAuthorize("@ss.hasPermi('operation:attribution:query')")
    @GetMapping("/channelContribution")
    public AjaxResult channelContribution(@RequestParam(defaultValue = "6") Integer months)
    {
        return success(operationAttributionService.getChannelDealContribution(months));
    }

    /**
     * 人员转化效率
     */
    @PreAuthorize("@ss.hasPermi('operation:attribution:query')")
    @GetMapping("/staffEfficiency")
    public AjaxResult staffEfficiency(@RequestParam(defaultValue = "6") Integer months)
    {
        return success(operationAttributionService.getStaffConversionEfficiency(months));
    }

    /**
     * 周/月复盘模板
     */
    @PreAuthorize("@ss.hasPermi('operation:attribution:query')")
    @GetMapping("/reviewTemplate")
    public AjaxResult reviewTemplate()
    {
        return success(operationAttributionService.getReviewTemplate());
    }
}
