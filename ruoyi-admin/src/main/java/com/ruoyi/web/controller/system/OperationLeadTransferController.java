package com.ruoyi.web.controller.system;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.IOperationGrayAccessService;
import com.ruoyi.system.service.IOperationLeadTransferService;

/**
 * 线索转客户Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/operation/transfer")
public class OperationLeadTransferController extends BaseController
{
    private final IOperationLeadTransferService operationLeadTransferService;
    private final IOperationGrayAccessService operationGrayAccessService;

    public OperationLeadTransferController(IOperationLeadTransferService operationLeadTransferService,
        IOperationGrayAccessService operationGrayAccessService)
    {
        this.operationLeadTransferService = operationLeadTransferService;
        this.operationGrayAccessService = operationGrayAccessService;
    }

    @ModelAttribute
    public void checkGrayAccess()
    {
        operationGrayAccessService.checkAccess(SecurityUtils.getUsername());
    }

    /**
     * 线索转客户预览
     */
    @PreAuthorize("@ss.hasPermi('operation:transfer:query')")
    @GetMapping("/preview")
    public AjaxResult preview(@RequestParam(defaultValue = "100") Integer limit)
    {
        return success(operationLeadTransferService.previewLeadTransfer(limit));
    }

    /**
     * 执行线索转客户
     */
    @PreAuthorize("@ss.hasPermi('operation:transfer:query')")
    @PostMapping("/run")
    public AjaxResult run(@RequestParam(defaultValue = "100") Integer limit,
        @RequestParam(defaultValue = "true") Boolean appendFollow,
        @RequestParam(defaultValue = "load") String assignStrategy)
    {
        return success(operationLeadTransferService.runLeadTransfer(limit, appendFollow, assignStrategy,
            SecurityUtils.getUserId(), SecurityUtils.getUsername()));
    }

    /**
     * 一键转客户（6.2.2）
     */
    @PreAuthorize("@ss.hasPermi('operation:transfer:query')")
    @PostMapping("/quickRun")
    public AjaxResult quickRun(@RequestParam Long profileId)
    {
        return success(operationLeadTransferService.runLeadTransferQuick(profileId, SecurityUtils.getUserId(),
            SecurityUtils.getUsername()));
    }

    /**
     * 入池审计日志（6.2.4）
     */
    @PreAuthorize("@ss.hasPermi('operation:transfer:query')")
    @GetMapping("/audit/list")
    public AjaxResult auditList(@RequestParam(defaultValue = "100") Integer limit)
    {
        return success(operationLeadTransferService.listRecentAuditLogs(limit));
    }
}
