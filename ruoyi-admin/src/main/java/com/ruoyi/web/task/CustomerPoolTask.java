package com.ruoyi.web.task;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.ICustomerReminderService;
import com.ruoyi.system.service.IPoolConfigService;

/**
 * 客户公海池定时任务
 * 每日凌晨2点执行，检测超期未跟进客户并自动放入公海池
 *
 * @author 阿然
 */
@Component
public class CustomerPoolTask {

    private static final Logger log = LoggerFactory.getLogger(CustomerPoolTask.class);

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private IPoolConfigService poolConfigService;

    @Autowired
    private ICustomerReminderService customerReminderService;

    /**
     * 自动公海池定时任务 - 每日凌晨2点执行
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void autoMoveToPool() {
        log.info("========== 开始执行自动公海池定时任务 ==========");

        try {
            // 检查自动入池开关
            if (!poolConfigService.isAutoPoolEnabled()) {
                log.info("自动入池开关已关闭，跳过执行");
                return;
            }

            // 从数据库读取动态配置
            int poolDaysThreshold = poolConfigService.getConfigValueAsInt("pool_days_threshold", 30);
            int reminderDaysBefore = poolConfigService.getConfigValueAsInt("reminder_days_before", 3);
            int reminderDaysThreshold = poolDaysThreshold - reminderDaysBefore;

            log.info("当前配置: 入池阈值={}天, 提醒提前={}天", poolDaysThreshold, reminderDaysBefore);

            // 1. 处理超期客户 - 直接用SQL过滤，避免全表扫描
            List<CustomerInfo> overdueCustomers = customerInfoMapper.selectOverdueCustomers(poolDaysThreshold);
            int movedCount = 0;
            for (CustomerInfo customer : overdueCustomers) {
                customerInfoMapper.releaseCustomerToPool(customer.getId());
                customerReminderService.clearActiveFollowReminders(customer.getId());
                customerReminderService.remindPoolEntered(customer);
                movedCount++;
                log.info("[入池] 客户「{}」(ID:{}) 超过{}天未跟进，已自动进入公海池",
                    customer.getCustomerName(), customer.getId(), poolDaysThreshold);
            }

            // 2. 处理即将超期客户 - 发送提醒
            List<CustomerInfo> warningCustomers = customerInfoMapper.selectOverdueCustomers(reminderDaysThreshold);
            int reminderCount = 0;
            for (CustomerInfo customer : warningCustomers) {
                // 排除已经入池的（上面刚处理过的）
                if (customer.getIsInPool() != null && customer.getIsInPool() == 1) {
                    continue;
                }
                customerReminderService.remindPoolWarning(customer, reminderDaysBefore);
                reminderCount++;
                log.info("[提醒] 客户「{}」(ID:{}, 负责人:{}) 即将进入公海池，请尽快跟进",
                    customer.getCustomerName(), customer.getId(), customer.getOwnerName());
            }

            log.info("========== 定时任务执行完成: 移入公海池{}个, 发送提醒{}个 ==========", movedCount, reminderCount);

        } catch (Exception e) {
            log.error("自动公海池定时任务执行失败", e);
        }
    }
}
