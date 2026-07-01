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
     * 获取待审批数量（轻量 API，用于 APP 轮询）
     */
    int getPendingCount();

    /**
     * 获取按类型分类的待审批数量和审批结果未读数量
     * 返回结构：{ "pending": { "leave": 0, "makeup": 0, "dayoff": 0 }, "approved": 0 }
     */
    Map<String, Object> getPendingCountByType();

    /**
     * 标记消息已读
     */
    void markMessageRead(String type, Long id);

    /**
     * 按类型标记当前用户的所有该类型消息已读
     * @param type 消息类型：leave, makeup, dayoff
     */
    void markTypeAllRead(String type);
}
