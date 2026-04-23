package com.ruoyi.web.controller.publicity;

import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.publicity.ConversionFunnel;
import com.ruoyi.system.domain.publicity.DouyinAnalysisOverview;
import com.ruoyi.system.service.IDouyinAccountService;
import com.ruoyi.system.service.IDouyinAnalysisService;

@RestController
@RequestMapping("/publicity/douyin/analysis")
public class DouyinAnalysisController extends BaseController {

    @Autowired
    private IDouyinAnalysisService analysisService;

    @Autowired
    private IDouyinAccountService accountService;

    @PreAuthorize("@ss.hasPermi('publicity:douyin:analysis:overview')")
    @GetMapping("/overview")
    public AjaxResult overview(@RequestParam("accountId") Long accountId) {
        DouyinAnalysisOverview overview = analysisService.getOverview(accountId);
        return AjaxResult.success(overview);
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:analysis:funnel')")
    @GetMapping("/funnel")
    public AjaxResult funnel(@RequestParam("accountId") Long accountId,
                             @RequestParam(value = "beginDate", required = false) String beginDate,
                             @RequestParam(value = "endDate", required = false) String endDate) {
        Date begin = DateUtils.parseDate(beginDate);
        Date end = DateUtils.parseDate(endDate);
        ConversionFunnel funnel = analysisService.getConversion(accountId, begin, end);
        return AjaxResult.success(funnel);
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:analysis:sync')")
    @PostMapping("/sync")
    public AjaxResult sync(@RequestParam("accountId") Long accountId) {
        accountService.syncAccountProfile(accountId);
        return AjaxResult.success(analysisService.syncAll(accountId));
    }
}
