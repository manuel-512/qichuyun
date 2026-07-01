package com.ruoyi.quartz.task;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 今日计划清理定时任务
 * 每天零点删除所有人前一天的今日计划
 *
 * @author 阿然
 */
@Component("dailyPlanCleanupTask")
public class DailyPlanCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(DailyPlanCleanupTask.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 删除所有人的昨日计划
     */
    public void cleanupYesterdayPlans() {
        log.info("========== 开始执行昨日计划清理定时任务 ==========");

        try {
            int deletedCount = jdbcTemplate.update("DELETE FROM daily_plan WHERE plan_date = DATE_SUB(CURDATE(), INTERVAL 1 DAY)");
            log.info("========== 昨日计划清理完成，共删除 {} 条记录 ==========", deletedCount);
        } catch (Exception e) {
            log.error("昨日计划清理定时任务执行失败", e);
        }
    }
}
