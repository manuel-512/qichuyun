package com.ruoyi.system.service;

/**
 * 推送通知Service接口
 *
 * @author ruoyi
 */
public interface IPushNotificationService
{
    /**
     * 发送推送通知给指定用户
     *
     * @param userId 用户ID
     * @param title 通知标题
     * @param content 通知内容
     * @param extras 额外数据（用于跳转等）
     */
    void sendPushToUser(Long userId, String title, String content, String extras);

    /**
     * 发送审批待办推送
     */
    void sendApprovalPush(Long approverId, String applicantName, String businessType);

    /**
     * 发送审批结果推送
     */
    void sendApprovalResultPush(Long applicantId, String result, String businessType);

    /**
     * 发送审批结果推送（带payload，用于跳转）
     */
    void sendApprovalResultPush(Long applicantId, String result, String businessType, Long noticeId, Long businessId);
}
