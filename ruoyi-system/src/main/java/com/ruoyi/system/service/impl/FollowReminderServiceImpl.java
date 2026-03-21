package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.ISysUserNoticeService;

/**
 * 跟进提醒服务
 * 检测超过指定天数未跟进的客户，发送站内通知给负责人
 *
 * @author 阿然
 */
@Service("followReminderServiceImpl")
public class FollowReminderServiceImpl
{
    private static final Logger log = LoggerFactory.getLogger(FollowReminderServiceImpl.class);

    /** 默认超期天数 */
    private static final int DEFAULT_OVERDUE_DAYS = 7;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    /**
     * 执行跟进提醒任务
     */
    public void executeReminder()
    {
        executeReminder(DEFAULT_OVERDUE_DAYS);
    }

    /**
     * 执行跟进提醒任务（可指定天数）
     */
    public void executeReminder(int days)
    {
        log.info("【跟进提醒】开始检测超过{}天未跟进的客户...", days);

        // 1. 查询超期未跟进的客户
        List<CustomerInfo> overdueList = customerInfoMapper.selectOverdueCustomers(days);
        if (overdueList == null || overdueList.isEmpty())
        {
            log.info("【跟进提醒】没有超期未跟进的客户，任务结束");
            return;
        }
        log.info("【跟进提醒】共发现{}个超期未跟进的客户", overdueList.size());

        // 2. 按负责人分组
        Map<Long, List<CustomerInfo>> ownerMap = new HashMap<>();
        for (CustomerInfo customer : overdueList)
        {
            Long ownerId = customer.getOwnerId();
            if (ownerId != null)
            {
                ownerMap.computeIfAbsent(ownerId, k -> new ArrayList<>()).add(customer);
            }
        }

        // 3. 为每个负责人发送站内通知
        int noticeCount = 0;
        for (Map.Entry<Long, List<CustomerInfo>> entry : ownerMap.entrySet())
        {
            Long ownerId = entry.getKey();
            List<CustomerInfo> customers = entry.getValue();
            try
            {
                sendReminderNotice(ownerId, customers, days);
                noticeCount++;
            }
            catch (Exception e)
            {
                log.error("【跟进提醒】给负责人[]发送通知失败", ownerId, e);
            }
        }

        log.info("【跟进提醒】任务完成，共发送{}条提醒通知", noticeCount);
    }

    /**
     * 发送提醒通知
     */
    private void sendReminderNotice(Long ownerId, List<CustomerInfo> customers, int days)
    {
        // 构建通知内容
        StringBuilder content = new StringBuilder();
        content.append("您有以下客户超过").append(days).append("天未跟进，请及时处理：\n\n");
        for (int i = 0; i < customers.size(); i++)
        {
            CustomerInfo c = customers.get(i);
            content.append(i + 1).append(". ").append(c.getCustomerName());
            if (c.getContactPerson() != null)
            {
                content.append("（联系人：").append(c.getContactPerson()).append("）");
            }
            if (c.getLastFollowTime() != null)
            {
                content.append(" - 上次跟进：").append(com.ruoyi.common.utils.DateUtils.parseDateToStr("yyyy-MM-dd", c.getLastFollowTime()));
            }
            else
            {
                content.append(" - 从未跟进");
            }
            content.append("\n");
        }

        SysUserNotice notice = new SysUserNotice();
        notice.setUserId(ownerId);
        notice.setTitle("客户跟进提醒 - " + customers.size() + "个客户待跟进");
        notice.setContent(content.toString());
        notice.setType("1"); // 1=通知
        notice.setStatus("0"); // 0=未读

        userNoticeService.insertUserNotice(notice);
        log.info("【跟进提醒】已向负责人[{}]发送通知，涉及{}个客户", ownerId, customers.size());
    }
}
