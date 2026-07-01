package com.ruoyi.quartz.task;

import com.ruoyi.system.service.IParkEntryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 成交档案节点临期提醒定时任务
 */
@Component("parkEntryDeadlineReminderTask")
public class ParkEntryDeadlineReminderTask
{
    private static final Logger log = LoggerFactory.getLogger(ParkEntryDeadlineReminderTask.class);

    @Autowired
    private IParkEntryService parkEntryService;

    public void remindUpcomingDeadlines()
    {
        int notifiedCount = parkEntryService.remindUpcomingDeadlines();
        log.info("[成交档案临期提醒] 已处理通知 {} 条", notifiedCount);
    }
}
