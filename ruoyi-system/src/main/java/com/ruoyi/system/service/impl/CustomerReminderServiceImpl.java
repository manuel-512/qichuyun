package com.ruoyi.system.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.mapper.TodoTaskMapper;
import com.ruoyi.system.service.ICustomerReminderService;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.ITodoTaskService;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Creates customer reminders in one place so Web, App message center, and App push stay consistent.
 */
@Service
public class CustomerReminderServiceImpl implements ICustomerReminderService
{
    private static final int NOTICE_TITLE_MAX = 100;
    private static final int TODO_TITLE_MAX = 200;
    private static final int CONTENT_MAX = 500;

    private static final Set<String> CUSTOMER_TYPES = new HashSet<>();

    static
    {
        CUSTOMER_TYPES.add(TYPE_NEXT_FOLLOW);
        CUSTOMER_TYPES.add(TYPE_OVERDUE_FOLLOW);
        CUSTOMER_TYPES.add(TYPE_POOL_WARNING);
        CUSTOMER_TYPES.add(TYPE_POOL_ENTERED);
        CUSTOMER_TYPES.add(TYPE_ASSIGNED);
        CUSTOMER_TYPES.add(TYPE_AGENT_FOLLOW_TODO);
    }

    @Autowired
    private TodoTaskMapper todoTaskMapper;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired(required = false)
    private IPushNotificationService pushNotificationService;

    @Override
    public void remindNextFollow(CustomerInfo customer)
    {
        if (!hasOwner(customer))
        {
            return;
        }
        String dateText = customer.getNextFollowTime() == null ? "" : DateUtils.parseDateToStr("yyyy-MM-dd", customer.getNextFollowTime());
        String title = "客户下次跟进提醒";
        String content = String.format("客户「%s」已到下次跟进时间%s，请及时跟进并更新记录。",
            safeCustomerName(customer), dateText.length() > 0 ? "（" + dateText + "）" : "");
        createOrUpdate(customer.getOwnerId(), customer.getOwnerName(), TYPE_NEXT_FOLLOW, customer.getId(), title, content, 2);
    }

    @Override
    public void remindOverdueFollow(CustomerInfo customer, int days)
    {
        if (!hasOwner(customer))
        {
            return;
        }
        String title = "客户超期未跟进提醒";
        String content = String.format("客户「%s」已超过%d天未跟进，请及时联系客户并补充跟进记录。",
            safeCustomerName(customer), days);
        createOrUpdate(customer.getOwnerId(), customer.getOwnerName(), TYPE_OVERDUE_FOLLOW, customer.getId(), title, content, 2);
    }

    @Override
    public void remindPoolWarning(CustomerInfo customer, int daysBefore)
    {
        if (!hasOwner(customer))
        {
            return;
        }
        String title = "客户即将进入公海池";
        String content = String.format("客户「%s」预计%d天后进入公海池，请尽快完成有效跟进。",
            safeCustomerName(customer), daysBefore);
        createOrUpdate(customer.getOwnerId(), customer.getOwnerName(), TYPE_POOL_WARNING, customer.getId(), title, content, 3);
    }

    @Override
    public void remindPoolEntered(CustomerInfo customer)
    {
        if (!hasOwner(customer))
        {
            return;
        }
        String title = "客户已进入公海池";
        String content = String.format("客户「%s」因长期未跟进已进入公海池，请关注客户归属变化。",
            safeCustomerName(customer));
        createOrUpdate(customer.getOwnerId(), customer.getOwnerName(), TYPE_POOL_ENTERED, customer.getId(), title, content, 1);
    }

    @Override
    public void remindAssigned(CustomerInfo customer, Long userId, String userName, String actionName)
    {
        if (customer == null || customer.getId() == null || userId == null)
        {
            return;
        }
        String title = "客户分配提醒";
        String content = String.format("客户「%s」已%s给你，请在24小时内完成首次跟进。",
            safeCustomerName(customer), isBlank(actionName) ? "分配" : actionName);
        createOrUpdate(userId, userName, TYPE_ASSIGNED, customer.getId(), title, content, 2);
    }

    @Override
    public void clearActiveFollowReminders(Long customerId)
    {
        if (customerId == null)
        {
            return;
        }
        todoTaskService.deleteTodoTaskByBusinessId(customerId, TYPE_NEXT_FOLLOW);
        todoTaskService.deleteTodoTaskByBusinessId(customerId, TYPE_OVERDUE_FOLLOW);
        todoTaskService.deleteTodoTaskByBusinessId(customerId, TYPE_POOL_WARNING);
    }

    @Override
    public boolean isCustomerReminderType(String businessType)
    {
        return businessType != null && CUSTOMER_TYPES.contains(businessType);
    }

    private void createOrUpdate(Long userId, String userName, String businessType, Long businessId, String title, String content, int priority)
    {
        if (userId == null || businessId == null || businessType == null)
        {
            return;
        }

        Date now = new Date();
        String safeTitle = truncate(title, TODO_TITLE_MAX);
        String safeContent = truncate(content, CONTENT_MAX);
        TodoTask existing = todoTaskMapper.selectByUserIdAndBusiness(userId, businessType, businessId);
        boolean shouldNotify = existing == null || !isSameDay(existing.getLastRemindTime(), now);

        if (existing != null)
        {
            existing.setTitle(safeTitle);
            existing.setContent(safeContent);
            existing.setStatus(0);
            existing.setPriority(priority);
            existing.setIsRead(0);
            existing.setLastRemindTime(now);
            todoTaskMapper.updateTodoTask(existing);
        }
        else
        {
            TodoTask todo = new TodoTask();
            todo.setUserId(userId);
            todo.setUserName(userName);
            todo.setTitle(safeTitle);
            todo.setContent(safeContent);
            todo.setBusinessType(businessType);
            todo.setBusinessId(businessId);
            todo.setStatus(0);
            todo.setPriority(priority);
            todo.setIsRead(0);
            todo.setLastRemindTime(now);
            todoTaskMapper.insertTodoTask(todo);
        }

        if (shouldNotify)
        {
            insertNotice(userId, safeTitle, safeContent);
            sendPush(userId, safeTitle, safeContent, businessType, businessId);
        }
    }

    private void insertNotice(Long userId, String title, String content)
    {
        SysUserNotice notice = new SysUserNotice();
        notice.setUserId(userId);
        notice.setTitle(truncate(title, NOTICE_TITLE_MAX));
        notice.setContent(truncate(content, CONTENT_MAX));
        notice.setType("1");
        notice.setStatus("0");
        userNoticeService.insertUserNotice(notice);
    }

    private void sendPush(Long userId, String title, String content, String businessType, Long customerId)
    {
        if (pushNotificationService == null)
        {
            return;
        }
        JSONObject payload = new JSONObject();
        payload.put("type", "customer");
        payload.put("action", "reminder");
        payload.put("businessType", businessType);
        payload.put("reminderType", businessType);
        payload.put("businessId", customerId);
        payload.put("customerId", customerId);
        pushNotificationService.sendPushToUser(userId, title, content, payload.toJSONString());
    }

    private boolean hasOwner(CustomerInfo customer)
    {
        return customer != null && customer.getId() != null && customer.getOwnerId() != null;
    }

    private String safeCustomerName(CustomerInfo customer)
    {
        if (customer == null || isBlank(customer.getCustomerName()))
        {
            return "未命名客户";
        }
        return customer.getCustomerName().trim();
    }

    private boolean isSameDay(Date a, Date b)
    {
        if (a == null || b == null)
        {
            return false;
        }
        Calendar ca = Calendar.getInstance();
        ca.setTime(a);
        Calendar cb = Calendar.getInstance();
        cb.setTime(b);
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR)
            && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR);
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }

    private String truncate(String value, int max)
    {
        if (value == null)
        {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
