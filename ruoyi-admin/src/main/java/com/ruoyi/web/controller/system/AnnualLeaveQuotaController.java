package com.ruoyi.web.controller.system;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AnnualLeaveQuota;
import com.ruoyi.system.service.IAnnualLeaveQuotaService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 年假额度Controller
 *
 * @author 伊甸
 * @date 2026-03-09
 */
@RestController
@RequestMapping("/system/annualLeave")
public class AnnualLeaveQuotaController extends BaseController
{
    @Autowired
    private IAnnualLeaveQuotaService annualLeaveQuotaService;

    @Autowired
    private ISysUserService userService;

    /**
     * 获取当前用户的年假额度
     */
    @GetMapping("/quota/{year}")
    public AjaxResult getQuota(@PathVariable Integer year)
    {
        SysUser user = userService.selectUserById(SecurityUtils.getUserId());
        AnnualLeaveQuota quota = annualLeaveQuotaService.getOrInitQuota(
            user.getUserId(), user.getNickName(), year);
        return success(quota);
    }

    /**
     * 批量初始化年假额度
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:edit')")
    @PostMapping("/batchInit/{year}")
    public AjaxResult batchInit(@PathVariable Integer year)
    {
        int count = annualLeaveQuotaService.batchInitQuota(year);
        return success("成功初始化" + count + "名员工的年假额度");
    }

    /**
     * 批量更新年假总天数
     */
    @PreAuthorize("@ss.hasPermi('system:attendance:edit')")
    @PostMapping("/batchUpdate/{year}")
    public AjaxResult batchUpdate(@PathVariable Integer year)
    {
        int count = annualLeaveQuotaService.batchUpdateTotalDays(year);
        return success("成功更新" + count + "名员工的年假总天数");
    }
}
