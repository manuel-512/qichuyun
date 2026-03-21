package com.ruoyi.system.service;

import java.util.Map;

/**
 * 仪表盘 Service 接口
 */
public interface IDashboardService
{
    /**
     * 获取仪表盘数据（根据当前用户角色自动适配）
     */
    Map<String, Object> getDashboardData();

    /**
     * 标记消息已读
     */
    void markMessageRead(String type, Long id);
}
