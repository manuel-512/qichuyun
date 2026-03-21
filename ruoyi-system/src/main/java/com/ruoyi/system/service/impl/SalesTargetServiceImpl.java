package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.SalesTargetMapper;
import com.ruoyi.system.domain.SalesTarget;
import com.ruoyi.system.service.ISalesTargetService;

/**
 * 销售目标Service实现
 */
@Service
public class SalesTargetServiceImpl implements ISalesTargetService
{
    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerFollowRecordMapper customerFollowRecordMapper;

    @Autowired
    private SalesTargetMapper salesTargetMapper;

    @Override
    public Map<String, Object> getTargetCompletion()
    {
        String userName = SecurityUtils.getUsername();
        Long userId = SecurityUtils.getUserId();
        LocalDate now = LocalDate.now();
        int year = now.getYear();
        int quarter = (now.getMonthValue() - 1) / 3 + 1;

        SalesTarget target = new SalesTarget();
        target.setUserId(userId);
        target.setYear(year);
        java.util.List<SalesTarget> targets = salesTargetMapper.selectSalesTargetList(target);

        Map<String, Object> result = new HashMap<>();

        if (targets.isEmpty()) {
            result.put("quarterlyCompletion", 0);
            result.put("annualCompletion", 0);
            result.put("quarterlyDealArea", BigDecimal.ZERO);
            result.put("quarterlyTarget", BigDecimal.ZERO);
            result.put("annualDealArea", BigDecimal.ZERO);
            result.put("annualTarget", BigDecimal.ZERO);
            return result;
        }

        SalesTarget userTarget = targets.get(0);
        BigDecimal quarterlyDealArea = customerInfoMapper.sumQuarterlyDealArea(userName, year, quarter);
        BigDecimal annualDealArea = customerInfoMapper.sumAnnualDealArea(userName, year);

        BigDecimal quarterlyTarget = getQuarterTarget(userTarget, quarter);
        BigDecimal annualTarget = userTarget.getAnnualAreaTarget();

        result.put("quarterlyDealArea", quarterlyDealArea);
        result.put("quarterlyTarget", quarterlyTarget);
        result.put("annualDealArea", annualDealArea);
        result.put("annualTarget", annualTarget);
        result.put("quarterlyCompletion", calculateCompletion(quarterlyDealArea, quarterlyTarget));
        result.put("annualCompletion", calculateCompletion(annualDealArea, annualTarget));

        // 活动完成率
        int totalCustomers = customerInfoMapper.countOwnedCustomers(userId);
        int phoneFollowedCount = customerFollowRecordMapper.countPhoneFollowedCustomers(userId, year);
        int visitFollowedCount = customerFollowRecordMapper.countVisitFollowedCustomers(userId, year);

        result.put("totalCustomers", totalCustomers);
        result.put("phoneFollowedCount", phoneFollowedCount);
        result.put("visitFollowedCount", visitFollowedCount);
        result.put("phoneCompletion", calculateActivityCompletion(phoneFollowedCount, totalCustomers));
        result.put("visitCompletion", calculateActivityCompletion(visitFollowedCount, totalCustomers));

        return result;
    }

    private BigDecimal getQuarterTarget(SalesTarget target, int quarter) {
        switch (quarter) {
            case 1: return target.getQ1AreaTarget();
            case 2: return target.getQ2AreaTarget();
            case 3: return target.getQ3AreaTarget();
            case 4: return target.getQ4AreaTarget();
            default: return BigDecimal.ZERO;
        }
    }

    private double calculateCompletion(BigDecimal dealArea, BigDecimal targetArea) {
        if (targetArea == null || targetArea.compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        return dealArea.divide(targetArea, 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .doubleValue();
    }

    private double calculateActivityCompletion(int completed, int total) {
        if (total == 0) {
            return 0;
        }
        return (double) completed / total * 100;
    }
}
