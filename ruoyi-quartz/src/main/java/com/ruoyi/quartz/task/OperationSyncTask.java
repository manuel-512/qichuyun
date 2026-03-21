package com.ruoyi.quartz.task;

import org.springframework.stereotype.Component;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.service.IOperationChannelAccountService;

/**
 * 运营渠道同步定时任务
 *
 * invokeTarget 示例：
 * 1) operationSyncTask.syncContent()
 * 2) operationSyncTask.syncInteraction()
 * 3) operationSyncTask.syncStats()
 *
 * @author 阿然
 */
@Component("operationSyncTask")
public class OperationSyncTask
{
    public void syncContent()
    {
        syncByScope("content");
    }

    public void syncInteraction()
    {
        syncByScope("interaction");
    }

    public void syncStats()
    {
        syncByScope("stats");
    }

    private void syncByScope(String scope)
    {
        IOperationChannelAccountService service = SpringUtils.getBean(IOperationChannelAccountService.class);
        try
        {
            service.syncAuthorizedAccountsByScope(scope);
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
    }
}
