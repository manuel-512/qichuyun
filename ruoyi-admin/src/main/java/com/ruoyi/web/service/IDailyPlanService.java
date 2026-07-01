package com.ruoyi.web.service;

import com.ruoyi.web.domain.DailyPlan;
import java.util.List;

/**
 * 今日计划Service接口
 */
public interface IDailyPlanService {
    List<DailyPlan> selectDailyPlanList(DailyPlan dailyPlan);

    int insertDailyPlan(DailyPlan dailyPlan);

    int updateDailyPlan(DailyPlan dailyPlan);

    int deleteDailyPlanById(Long id);

    int deleteByPlanDate();
}
