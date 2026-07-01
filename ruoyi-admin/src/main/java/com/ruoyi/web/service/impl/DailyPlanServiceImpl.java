package com.ruoyi.web.service.impl;

import com.ruoyi.web.domain.DailyPlan;
import com.ruoyi.web.mapper.DailyPlanMapper;
import com.ruoyi.web.service.IDailyPlanService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 今日计划Service业务层处理
 */
@Service
public class DailyPlanServiceImpl implements IDailyPlanService {
    @Autowired
    private DailyPlanMapper dailyPlanMapper;

    @Override
    public List<DailyPlan> selectDailyPlanList(DailyPlan dailyPlan) {
        return dailyPlanMapper.selectDailyPlanList(dailyPlan);
    }

    @Override
    public int insertDailyPlan(DailyPlan dailyPlan) {
        return dailyPlanMapper.insertDailyPlan(dailyPlan);
    }

    @Override
    public int updateDailyPlan(DailyPlan dailyPlan) {
        return dailyPlanMapper.updateDailyPlan(dailyPlan);
    }

    @Override
    public int deleteDailyPlanById(Long id) {
        return dailyPlanMapper.deleteDailyPlanById(id);
    }

    @Override
    public int deleteByPlanDate() {
        return dailyPlanMapper.deleteByPlanDate();
    }
}
