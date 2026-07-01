package com.ruoyi.web.mapper;

import com.ruoyi.web.domain.DailyPlan;
import java.util.List;

/**
 * 今日计划Mapper接口
 */
public interface DailyPlanMapper {
    List<DailyPlan> selectDailyPlanList(DailyPlan dailyPlan);

    int insertDailyPlan(DailyPlan dailyPlan);

    int updateDailyPlan(DailyPlan dailyPlan);

    int deleteDailyPlanById(Long id);

    int deleteByPlanDate();
}
