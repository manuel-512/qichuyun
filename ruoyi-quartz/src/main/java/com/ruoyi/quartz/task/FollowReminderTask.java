package com.ruoyi.quartz.task;

import com.ruoyi.common.utils.spring.SpringUtils;
import org.springframework.stereotype.Component;

/**
 * 客户跟进提醒定时任务
 * 检测超过7天未跟进的客户，发送站内通知提醒负责人
 *
 * @author 阿然
 */
@Component("followReminderTask")
public class FollowReminderTask
{
    /**
     * 执行跟进提醒（默认7天）
     */
    public void execute()
    {
        Object service = SpringUtils.getBean("followReminderServiceImpl");
        try
        {
            service.getClass().getMethod("executeReminder").invoke(service);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }

    /**
     * 执行跟进提醒（可指定天数）
     */
    public void execute(int days)
    {
        Object service = SpringUtils.getBean("followReminderServiceImpl");
        try
        {
            service.getClass().getMethod("executeReminder", int.class).invoke(service, days);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
