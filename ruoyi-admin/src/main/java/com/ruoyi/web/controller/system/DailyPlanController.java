package com.ruoyi.web.controller.system;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.web.domain.DailyPlan;
import com.ruoyi.web.service.IDailyPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

/**
 * 今日计划Controller
 */
@RestController
@RequestMapping("/system/dailyPlan")
public class DailyPlanController extends BaseController {
    @Autowired
    private IDailyPlanService dailyPlanService;

    @GetMapping("/list")
    public AjaxResult list() {
        DailyPlan dailyPlan = new DailyPlan();
        Long userId = SecurityUtils.getUserId();
        dailyPlan.setUserId(userId);
        dailyPlan.setPlanDate(new Date());

        System.out.println("=== 今日计划查询 ===");
        System.out.println("当前用户ID: " + userId);
        System.out.println("查询日期: " + dailyPlan.getPlanDate());

        List<DailyPlan> list = dailyPlanService.selectDailyPlanList(dailyPlan);
        System.out.println("查询结果数量: " + list.size());

        return success(list);
    }

    @PostMapping
    public AjaxResult add(@RequestBody DailyPlan dailyPlan) {
        dailyPlan.setUserId(SecurityUtils.getUserId());
        dailyPlan.setPlanDate(new Date());
        return toAjax(dailyPlanService.insertDailyPlan(dailyPlan));
    }

    @PutMapping
    public AjaxResult edit(@RequestBody DailyPlan dailyPlan) {
        return toAjax(dailyPlanService.updateDailyPlan(dailyPlan));
    }

    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        return toAjax(dailyPlanService.deleteDailyPlanById(id));
    }
}
