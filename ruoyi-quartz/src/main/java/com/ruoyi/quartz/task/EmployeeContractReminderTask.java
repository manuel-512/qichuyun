package com.ruoyi.quartz.task;

import com.ruoyi.common.utils.spring.SpringUtils;
import org.springframework.stereotype.Component;

/**
 * 员工劳动合同到期提醒任务
 */
@Component("employeeContractReminderTask")
public class EmployeeContractReminderTask
{
    public void execute()
    {
        Object service = SpringUtils.getBean("employeeContractServiceImpl");
        try
        {
            service.getClass().getMethod("executeExpiryReminder").invoke(service);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
