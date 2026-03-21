package com.ruoyi.web.controller.system;

import java.util.HashMap;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.IOperationCompanyProfileService;

/**
 * 企业画像补全Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/operation/profile")
public class OperationCompanyProfileController extends BaseController
{
    private final IOperationCompanyProfileService operationCompanyProfileService;

    public OperationCompanyProfileController(IOperationCompanyProfileService operationCompanyProfileService)
    {
        this.operationCompanyProfileService = operationCompanyProfileService;
    }

    /**
     * 执行企业主体识别
     */
    @PreAuthorize("@ss.hasPermi('operation:profile:query')")
    @PostMapping("/recognize/run")
    public AjaxResult runRecognize(@RequestParam(defaultValue = "200") Integer limit)
    {
        return success(operationCompanyProfileService.runCompanyRecognize(limit, SecurityUtils.getUsername()));
    }

    /**
     * 最近企业画像
     */
    @PreAuthorize("@ss.hasPermi('operation:profile:query')")
    @GetMapping("/list")
    public AjaxResult list(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationCompanyProfileService.listRecentProfiles(limit));
    }

    /**
     * 企业画像统计
     */
    @PreAuthorize("@ss.hasPermi('operation:profile:query')")
    @GetMapping("/stats")
    public AjaxResult stats()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("profileCount", operationCompanyProfileService.countProfiles());
        data.put("thirdSyncSuccess", operationCompanyProfileService.countThirdSyncSuccess());
        data.put("thirdSyncFailed", operationCompanyProfileService.countThirdSyncFailed());
        return success(data);
    }

    /**
     * 第三方企业信息接口鉴权校验
     */
    @PreAuthorize("@ss.hasPermi('operation:profile:query')")
    @RateLimiter(count = 10, time = 60, limitType = LimitType.IP)
    @PostMapping("/third/auth/check")
    public AjaxResult checkThirdAuth(@RequestParam String accessToken)
    {
        boolean passed = operationCompanyProfileService.verifyThirdApiAuth(accessToken);
        return success(passed);
    }

    /**
     * 第三方企业信息拉取（工商信息，风险信息可选）
     */
    @PreAuthorize("@ss.hasPermi('operation:profile:query')")
    @RateLimiter(count = 5, time = 60, limitType = LimitType.IP)
    @PostMapping("/third/sync/run")
    public AjaxResult runThirdSync(@RequestParam(defaultValue = "100") Integer limit,
        @RequestParam(defaultValue = "false") Boolean includeRisk,
        @RequestParam String accessToken)
    {
        return success(operationCompanyProfileService.runThirdInfoSync(limit, includeRisk, accessToken,
            SecurityUtils.getUsername()));
    }

    /**
     * 企业画像聚合卡片
     */
    @PreAuthorize("@ss.hasPermi('operation:profile:query')")
    @GetMapping("/aggregate/card")
    public AjaxResult aggregateCard(@RequestParam(required = false) Long profileId)
    {
        return success(operationCompanyProfileService.getProfileAggregateCard(profileId));
    }

    /**
     * 企业标签体系统计
     */
    @PreAuthorize("@ss.hasPermi('operation:profile:query')")
    @GetMapping("/aggregate/tags")
    public AjaxResult aggregateTags(@RequestParam(defaultValue = "200") Integer limit)
    {
        return success(operationCompanyProfileService.getProfileTagSummary(limit));
    }
}
