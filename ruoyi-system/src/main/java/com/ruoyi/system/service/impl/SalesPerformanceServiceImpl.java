package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.SalesTarget;
import com.ruoyi.system.domain.SalesRecord;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.mapper.SalesTargetMapper;
import com.ruoyi.system.mapper.SalesRecordMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISalesPerformanceService;
import com.ruoyi.common.utils.SecurityUtils;

@Service
public class SalesPerformanceServiceImpl implements ISalesPerformanceService
{
    @Autowired
    private SalesTargetMapper targetMapper;

    @Autowired
    private SalesRecordMapper recordMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Override
    public List<Map<String, Object>> getSalesPerformanceData(Integer year, String targetType) {
        initSalesTargetsForDept(year);

        SalesTarget query = new SalesTarget();
        query.setYear(year);

        // 招商部员工只能查看自己的数据
        SysUser currentUser = SecurityUtils.getLoginUser().getUser();
        if (currentUser.getDeptId() != null && currentUser.getDeptId().equals(102L) && !currentUser.isAdmin()) {
            query.setUserId(currentUser.getUserId());
        }

        List<SalesTarget> targets = targetMapper.selectSalesTargetList(query);

        List<Map<String, Object>> result = new ArrayList<>();
        for (SalesTarget target : targets) {
            Map<String, Object> data = new HashMap<>();
            data.put("targetId", target.getTargetId());
            data.put("userId", target.getUserId());
            data.put("userName", target.getUserName());

            // 根据 targetType 返回面积或金额数据
            if ("area".equals(targetType)) {
                data.put("q1Target", target.getQ1AreaTarget());
                data.put("q2Target", target.getQ2AreaTarget());
                data.put("q3Target", target.getQ3AreaTarget());
                data.put("q4Target", target.getQ4AreaTarget());
                data.put("annualTarget", target.getAnnualAreaTarget());
            } else {
                data.put("q1Target", target.getQ1AmountTarget());
                data.put("q2Target", target.getQ2AmountTarget());
                data.put("q3Target", target.getQ3AmountTarget());
                data.put("q4Target", target.getQ4AmountTarget());
                data.put("annualTarget", target.getAnnualAmountTarget());
            }

            SalesRecord recordQuery = new SalesRecord();
            recordQuery.setUserId(target.getUserId());
            recordQuery.setDealYear(year);
            List<SalesRecord> records = recordMapper.selectSalesRecordList(recordQuery);

            BigDecimal q1Actual = calcQuarterActual(records, 1, targetType);
            BigDecimal q2Actual = calcQuarterActual(records, 2, targetType);
            BigDecimal q3Actual = calcQuarterActual(records, 3, targetType);
            BigDecimal q4Actual = calcQuarterActual(records, 4, targetType);
            BigDecimal annualActual = q1Actual.add(q2Actual).add(q3Actual).add(q4Actual);

            data.put("q1Actual", q1Actual);
            data.put("q2Actual", q2Actual);
            data.put("q3Actual", q3Actual);
            data.put("q4Actual", q4Actual);
            data.put("annualActual", annualActual);

            BigDecimal q1Target = (BigDecimal) data.get("q1Target");
            BigDecimal q2Target = (BigDecimal) data.get("q2Target");
            BigDecimal q3Target = (BigDecimal) data.get("q3Target");
            BigDecimal q4Target = (BigDecimal) data.get("q4Target");
            BigDecimal annualTarget = (BigDecimal) data.get("annualTarget");

            data.put("q1Rate", calcRate(q1Actual, q1Target));
            data.put("q2Rate", calcRate(q2Actual, q2Target));
            data.put("q3Rate", calcRate(q3Actual, q3Target));
            data.put("q4Rate", calcRate(q4Actual, q4Target));
            data.put("annualRate", calcRate(annualActual, annualTarget));

            result.add(data);
        }
        return result;
    }

    private BigDecimal calcQuarterActual(List<SalesRecord> records, int quarter, String type) {
        return records.stream()
            .filter(r -> r.getDealQuarter().equals(quarter))
            .map(r -> "area".equals(type) ? r.getDealArea() : r.getDealAmount())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calcRate(BigDecimal actual, BigDecimal target) {
        if (target == null || target.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return actual.divide(target, 4, RoundingMode.HALF_UP).multiply(new BigDecimal(100));
    }

    @Override
    public int saveSalesTarget(SalesTarget salesTarget) {
        SysUser currentUser = SecurityUtils.getLoginUser().getUser();
        // 招商部员工只能修改自己的目标
        if (currentUser.getDeptId() != null && currentUser.getDeptId().equals(102L) && !currentUser.isAdmin()) {
            if (salesTarget.getUserId() == null || !salesTarget.getUserId().equals(currentUser.getUserId())) {
                salesTarget.setUserId(currentUser.getUserId());
                salesTarget.setUserName(currentUser.getNickName());
            }
        }

        if (salesTarget.getTargetId() != null) {
            return targetMapper.updateSalesTarget(salesTarget);
        }
        return targetMapper.insertSalesTarget(salesTarget);
    }

    @Override
    public int deleteSalesTarget(Long targetId) {
        return targetMapper.deleteSalesTargetById(targetId);
    }

    @Override
    public void initSalesTargetsForDept(Integer year) {
        SysUser userQuery = new SysUser();
        userQuery.setDeptId(102L);
        List<SysUser> users = userMapper.selectUserList(userQuery);

        for (SysUser user : users) {
            SalesTarget query = new SalesTarget();
            query.setUserId(user.getUserId());
            query.setYear(year);
            List<SalesTarget> existing = targetMapper.selectSalesTargetList(query);

            if (existing.isEmpty()) {
                SalesTarget target = new SalesTarget();
                target.setUserId(user.getUserId());
                target.setUserName(user.getNickName());
                target.setYear(year);
                target.setQ1AreaTarget(BigDecimal.ZERO);
                target.setQ2AreaTarget(BigDecimal.ZERO);
                target.setQ3AreaTarget(BigDecimal.ZERO);
                target.setQ4AreaTarget(BigDecimal.ZERO);
                target.setAnnualAreaTarget(BigDecimal.ZERO);
                target.setQ1AmountTarget(BigDecimal.ZERO);
                target.setQ2AmountTarget(BigDecimal.ZERO);
                target.setQ3AmountTarget(BigDecimal.ZERO);
                target.setQ4AmountTarget(BigDecimal.ZERO);
                target.setAnnualAmountTarget(BigDecimal.ZERO);
                targetMapper.insertSalesTarget(target);
            }
        }
    }

    @Override
    public List<Map<String, Object>> getMarketingDeptUsers() {
        SysUser userQuery = new SysUser();
        userQuery.setDeptId(102L);
        List<SysUser> users = userMapper.selectUserList(userQuery);

        List<Map<String, Object>> result = new ArrayList<>();
        for (SysUser user : users) {
            Map<String, Object> data = new HashMap<>();
            data.put("userId", user.getUserId());
            data.put("userName", user.getNickName());
            result.add(data);
        }
        return result;
    }
}
