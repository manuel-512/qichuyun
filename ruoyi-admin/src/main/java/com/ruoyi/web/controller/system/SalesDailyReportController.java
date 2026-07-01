package com.ruoyi.web.controller.system;

import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.domain.SalesDailyReport;
import com.ruoyi.system.service.ISalesDailyReportService;

/**
 * 招商日报 Controller
 */
@RestController
@RequestMapping("/system/salesDailyReport")
public class SalesDailyReportController extends BaseController
{
    @Autowired
    private ISalesDailyReportService salesDailyReportService;

    @GetMapping("/today")
    public AjaxResult today(@RequestParam(value = "date", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") Date date)
    {
        return success(salesDailyReportService.getTodayReport(date));
    }

    @PostMapping("/save")
    public AjaxResult save(@RequestBody SalesDailyReport report)
    {
        return success(salesDailyReportService.saveReport(report));
    }

    @PostMapping("/submit")
    public AjaxResult submit(@RequestBody SalesDailyReport report)
    {
        return success(salesDailyReportService.submitReport(report));
    }

    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(salesDailyReportService.selectReportById(id));
    }

    @GetMapping("/dashboard")
    public AjaxResult dashboard(@RequestParam(value = "date", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") Date date)
    {
        return success(salesDailyReportService.getDashboard(date));
    }

    @GetMapping("/wechat-text")
    public AjaxResult wechatText(@RequestParam(value = "reportId", required = false) Long reportId,
            @RequestParam(value = "date", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") Date date)
    {
        return success(salesDailyReportService.getWechatText(reportId, date));
    }
}
