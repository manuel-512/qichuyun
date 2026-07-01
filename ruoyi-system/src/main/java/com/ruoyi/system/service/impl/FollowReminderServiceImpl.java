package com.ruoyi.system.service.impl;

import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.ICustomerReminderService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Customer follow reminder service.
 */
@Service("followReminderServiceImpl")
public class FollowReminderServiceImpl
{
    private static final Logger log = LoggerFactory.getLogger(FollowReminderServiceImpl.class);

    private static final int DEFAULT_OVERDUE_DAYS = 7;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private ICustomerReminderService customerReminderService;

    public void executeReminder()
    {
        executeReminder(DEFAULT_OVERDUE_DAYS);
    }

    public void executeReminder(int days)
    {
        log.info("[CustomerReminder] start follow reminder, overdueDays={}", days);

        int nextFollowCount = remindDueNextFollow();
        int overdueCount = remindOverdueFollow(days);

        log.info("[CustomerReminder] finish follow reminder, nextFollow={}, overdue={}", nextFollowCount, overdueCount);
    }

    private int remindDueNextFollow()
    {
        List<CustomerInfo> customers = customerInfoMapper.selectDueNextFollowCustomers();
        if (customers == null || customers.isEmpty())
        {
            return 0;
        }
        for (CustomerInfo customer : customers)
        {
            customerReminderService.remindNextFollow(customer);
        }
        return customers.size();
    }

    private int remindOverdueFollow(int days)
    {
        List<CustomerInfo> customers = customerInfoMapper.selectOverdueCustomers(days);
        if (customers == null || customers.isEmpty())
        {
            return 0;
        }
        for (CustomerInfo customer : customers)
        {
            customerReminderService.remindOverdueFollow(customer, days);
        }
        return customers.size();
    }
}
