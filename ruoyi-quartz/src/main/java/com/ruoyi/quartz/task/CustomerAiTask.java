package com.ruoyi.quartz.task;

import com.ruoyi.common.utils.spring.SpringUtils;
import org.springframework.stereotype.Component;

/**
 * 客户AI分析定时任务
 * 每天自动更新客户等级天数
 *
 * @author 阿然
 */
@Component("customerAiTask")
public class CustomerAiTask
{
    /**
     * 更新所有客户的等级天数
     */
    public void updateLevelDays()
    {
        Object service = SpringUtils.getBean("customerAiServiceImpl");
        try
        {
            service.getClass().getMethod("updateAllLevelDays").invoke(service);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
