package com.ruoyi.system.service;

import com.ruoyi.system.domain.CustomerInfo;

/**
 * Customer reminder service for customer-related todos, notices, and app push.
 */
public interface ICustomerReminderService
{
    String TYPE_NEXT_FOLLOW = "customer_next_follow";
    String TYPE_OVERDUE_FOLLOW = "customer_overdue_follow";
    String TYPE_POOL_WARNING = "customer_pool_warning";
    String TYPE_POOL_ENTERED = "customer_pool_entered";
    String TYPE_ASSIGNED = "customer_assigned";
    String TYPE_AGENT_FOLLOW_TODO = "agent_follow_todo";

    void remindNextFollow(CustomerInfo customer);

    void remindOverdueFollow(CustomerInfo customer, int days);

    void remindPoolWarning(CustomerInfo customer, int daysBefore);

    void remindPoolEntered(CustomerInfo customer);

    void remindAssigned(CustomerInfo customer, Long userId, String userName, String actionName);

    void clearActiveFollowReminders(Long customerId);

    boolean isCustomerReminderType(String businessType);
}
