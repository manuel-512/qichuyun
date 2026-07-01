package com.ruoyi.quartz.task;

import com.ruoyi.common.utils.spring.SpringUtils;
import org.springframework.stereotype.Component;

/**
 * 客户AI分析定时任务
 * 定时筛选需要更新的客户AI等级分析；跟进AI与通话AI仅在内容生成时分析，不再定时重算
 *
 * @author 阿然
 */
@Component("customerAiTask")
public class CustomerAiTask
{
    /**
     * 兼容现有 sys_job 调用目标：customerAiTask.updateLevelDays()
     */
    public void updateLevelDays()
    {
        refreshWeeklyLevelAnalyses();
    }

    /**
     * 兼容旧任务名，实际执行客户AI等级增量刷新
     */
    public void refreshDailyAnalyses()
    {
        refreshWeeklyLevelAnalyses();
    }

    /**
     * Incremental refresh for due customer AI level analyses only.
     */
    public void refreshWeeklyLevelAnalyses()
    {
        Object service = SpringUtils.getBean("customerAiServiceImpl");
        try
        {
            service.getClass().getMethod("refreshWeeklyLevelAnalyses").invoke(service);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
