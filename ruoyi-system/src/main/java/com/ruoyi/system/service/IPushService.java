package com.ruoyi.system.service;

import java.util.Map;

/**
 * 推送服务接口
 */
public interface IPushService
{
    /**
     * 发送审批通知推送
     * @param userId 接收用户ID
     * @param title 推送标题
     * @param content 推送内容
     * @param payload 附加数据
     */
    boolean sendApprovalPush(Long userId, String title, String content, Map<String, Object> payload);
}