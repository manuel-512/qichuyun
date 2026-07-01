package com.ruoyi.system.service;

import java.util.Map;

/**
 * 销售目标Service接口
 */
public interface ISalesTargetService
{
    /**
     * 获取当前用户的目标完成率
     */
    Map<String, Object> getTargetCompletion();
}
