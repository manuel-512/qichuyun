package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.SalesTarget;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.SalesTargetMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISalesPerformanceService;

/**
 * 销售业绩：超管、总经理可看招商部全员；招商部主管/员工仅本人；其他部门无数据且不可维护。
 */
@Service
public class SalesPerformanceServiceImpl implements ISalesPerformanceService {

    /** 招商部部门ID（与初始化目标、用户列表一致） */
    private static final Long MARKETING_DEPT_ID = 102L;

    @Autowired
    private SalesTargetMapper targetMapper;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerFollowRecordMapper customerFollowRecordMapper;

    @Autowired
    private SysUserMapper userMapper;

    private boolean canViewAllMarketingTargets() {
        return SecurityUtils.isAdmin()
            || SecurityUtils.hasRole(Constants.SUPER_ADMIN)
            || SecurityUtils.hasRole("general_manager");
    }

    private boolean isMarketingDeptMember(SysUser user) {
        return user != null
            && user.getDeptId() != null
            && MARKETING_DEPT_ID.equals(user.getDeptId())
            && "0".equals(user.getStatus());
    }

    private List<SysUser> activeMarketingDeptUsers() {
        SysUser userQuery = new SysUser();
        userQuery.setDeptId(MARKETING_DEPT_ID);
        userQuery.setStatus("0");
        return userMapper.selectUserList(userQuery);
    }

    private Set<Long> marketingDeptUserIds() {
        return activeMarketingDeptUsers().stream()
            .map(SysUser::getUserId)
            .collect(Collectors.toCollection(HashSet::new));
    }

    private boolean isMarketingDeptUserId(Long userId) {
        if (userId == null) {
            return false;
        }
        SysUser u = userMapper.selectUserById(userId);
        return u != null && isMarketingDeptMember(u);
    }

    @Override
    public List<Map<String, Object>> getSalesPerformanceData(Integer year, String targetType) {
        SysUser currentUser = SecurityUtils.getLoginUser().getUser();
        boolean global = canViewAllMarketingTargets();
        boolean marketing = isMarketingDeptMember(currentUser);

        if (!global && !marketing) {
            return Collections.emptyList();
        }

        initSalesTargetsForDept(year);
        List<SalesTarget> targets = loadTargets(year, global ? null : currentUser.getUserId(), global);

        List<Map<String, Object>> result = new ArrayList<>();
        for (SalesTarget target : targets) {
            result.add(buildTargetPerformanceData(target, year, targetType));
        }
        return result;
    }

    @Override
    public Map<String, Object> getMarketingOverview(Integer year) {
        if (!canViewAllMarketingTargets()) {
            return Collections.emptyMap();
        }

        int targetYear = year != null ? year : LocalDate.now().getYear();
        int currentQuarter = (LocalDate.now().getMonthValue() - 1) / 3 + 1;

        initSalesTargetsForDept(targetYear);
        List<SalesTarget> targets = loadTargets(targetYear, null, true);

        List<Map<String, Object>> members = new ArrayList<>();
        BigDecimal quarterlyTargetTotal = BigDecimal.ZERO;
        BigDecimal quarterlyActualTotal = BigDecimal.ZERO;
        BigDecimal annualTargetTotal = BigDecimal.ZERO;
        BigDecimal annualActualTotal = BigDecimal.ZERO;
        int totalCustomers = 0;
        int phoneFollowedCount = 0;
        int visitFollowedCount = 0;

        for (SalesTarget target : targets) {
            Map<String, Object> member = buildMarketingMemberOverview(target, targetYear, currentQuarter);
            members.add(member);

            quarterlyTargetTotal = quarterlyTargetTotal.add(asBigDecimal(member.get("quarterlyTarget")));
            quarterlyActualTotal = quarterlyActualTotal.add(asBigDecimal(member.get("quarterlyActual")));
            annualTargetTotal = annualTargetTotal.add(asBigDecimal(member.get("annualTarget")));
            annualActualTotal = annualActualTotal.add(asBigDecimal(member.get("annualActual")));
            totalCustomers += ((Number) member.get("totalCustomers")).intValue();
            phoneFollowedCount += ((Number) member.get("phoneFollowedCount")).intValue();
            visitFollowedCount += ((Number) member.get("visitFollowedCount")).intValue();
        }

        members.sort((left, right) -> {
            int byAnnualRate = asBigDecimal(right.get("annualCompletion")).compareTo(asBigDecimal(left.get("annualCompletion")));
            if (byAnnualRate != 0) {
                return byAnnualRate;
            }
            int byAnnualActual = asBigDecimal(right.get("annualActual")).compareTo(asBigDecimal(left.get("annualActual")));
            if (byAnnualActual != 0) {
                return byAnnualActual;
            }
            return String.valueOf(left.get("userName")).compareTo(String.valueOf(right.get("userName")));
        });

        Map<String, Object> summary = new HashMap<>();
        summary.put("memberCount", members.size());
        summary.put("quarter", currentQuarter);
        summary.put("quarterlyTarget", quarterlyTargetTotal);
        summary.put("quarterlyActual", quarterlyActualTotal);
        summary.put("quarterlyCompletion", calcRate(quarterlyActualTotal, quarterlyTargetTotal));
        summary.put("annualTarget", annualTargetTotal);
        summary.put("annualActual", annualActualTotal);
        summary.put("annualCompletion", calcRate(annualActualTotal, annualTargetTotal));
        summary.put("totalCustomers", totalCustomers);
        summary.put("phoneFollowedCount", phoneFollowedCount);
        summary.put("visitFollowedCount", visitFollowedCount);
        summary.put("phoneCompletion", calcActivityRate(phoneFollowedCount, totalCustomers));
        summary.put("visitCompletion", calcActivityRate(visitFollowedCount, totalCustomers));

        Map<String, Object> result = new HashMap<>();
        result.put("year", targetYear);
        result.put("quarter", currentQuarter);
        result.put("summary", summary);
        result.put("members", members);
        return result;
    }

    private List<SalesTarget> loadTargets(Integer year, Long userId, boolean global) {
        SalesTarget query = new SalesTarget();
        query.setYear(year);
        if (userId != null) {
            query.setUserId(userId);
        }

        List<SalesTarget> targets = targetMapper.selectSalesTargetList(query);
        if (!global) {
            return targets;
        }
        Set<Long> allowed = marketingDeptUserIds();
        Map<Long, String> displayNames = activeMarketingDeptUsers().stream()
            .collect(Collectors.toMap(SysUser::getUserId, SysUser::getNickName, (left, right) -> left));
        return targets.stream()
            .filter(t -> t.getUserId() != null && allowed.contains(t.getUserId()))
            .peek(t -> t.setUserName(displayNames.getOrDefault(t.getUserId(), t.getUserName())))
            .collect(Collectors.toList());
    }

    private Map<String, Object> buildTargetPerformanceData(SalesTarget target, Integer year, String targetType) {
        Map<String, Object> data = new HashMap<>();
        data.put("targetId", target.getTargetId());
        data.put("userId", target.getUserId());
        data.put("userName", getCurrentUserName(target));

        if ("area".equals(targetType)) {
            data.put("q1Target", safeDecimal(target.getQ1AreaTarget()));
            data.put("q2Target", safeDecimal(target.getQ2AreaTarget()));
            data.put("q3Target", safeDecimal(target.getQ3AreaTarget()));
            data.put("q4Target", safeDecimal(target.getQ4AreaTarget()));
            data.put("annualTarget", safeDecimal(target.getAnnualAreaTarget()));
        } else {
            data.put("q1Target", safeDecimal(target.getQ1AmountTarget()));
            data.put("q2Target", safeDecimal(target.getQ2AmountTarget()));
            data.put("q3Target", safeDecimal(target.getQ3AmountTarget()));
            data.put("q4Target", safeDecimal(target.getQ4AmountTarget()));
            data.put("annualTarget", safeDecimal(target.getAnnualAmountTarget()));
        }

        String metric = "area".equals(targetType) ? "area" : "amount";
        BigDecimal q1Actual = sumDealMetric(target.getUserId(), year, 1, metric);
        BigDecimal q2Actual = sumDealMetric(target.getUserId(), year, 2, metric);
        BigDecimal q3Actual = sumDealMetric(target.getUserId(), year, 3, metric);
        BigDecimal q4Actual = sumDealMetric(target.getUserId(), year, 4, metric);
        BigDecimal annualActual = q1Actual.add(q2Actual).add(q3Actual).add(q4Actual);

        data.put("q1Actual", q1Actual);
        data.put("q2Actual", q2Actual);
        data.put("q3Actual", q3Actual);
        data.put("q4Actual", q4Actual);
        data.put("annualActual", annualActual);

        BigDecimal q1Target = asBigDecimal(data.get("q1Target"));
        BigDecimal q2Target = asBigDecimal(data.get("q2Target"));
        BigDecimal q3Target = asBigDecimal(data.get("q3Target"));
        BigDecimal q4Target = asBigDecimal(data.get("q4Target"));
        BigDecimal annualTarget = asBigDecimal(data.get("annualTarget"));

        data.put("q1Rate", calcRate(q1Actual, q1Target));
        data.put("q2Rate", calcRate(q2Actual, q2Target));
        data.put("q3Rate", calcRate(q3Actual, q3Target));
        data.put("q4Rate", calcRate(q4Actual, q4Target));
        data.put("annualRate", calcRate(annualActual, annualTarget));
        return data;
    }

    private Map<String, Object> buildMarketingMemberOverview(SalesTarget target, int year, int quarter) {
        Map<String, Object> row = new HashMap<>();
        Long userId = target.getUserId();
        int ownedCustomers = customerInfoMapper.countOwnedCustomers(userId);
        int phoneCount = customerFollowRecordMapper.countPhoneFollowedCustomers(userId, year);
        int visitCount = customerFollowRecordMapper.countVisitFollowedCustomers(userId, year);

        BigDecimal q1Actual = sumDealMetric(userId, year, 1, "area");
        BigDecimal q2Actual = sumDealMetric(userId, year, 2, "area");
        BigDecimal q3Actual = sumDealMetric(userId, year, 3, "area");
        BigDecimal q4Actual = sumDealMetric(userId, year, 4, "area");
        BigDecimal annualActual = q1Actual.add(q2Actual).add(q3Actual).add(q4Actual);
        BigDecimal quarterlyActual = quarter == 1 ? q1Actual : quarter == 2 ? q2Actual : quarter == 3 ? q3Actual : q4Actual;
        BigDecimal quarterlyTarget = quarter == 1 ? safeDecimal(target.getQ1AreaTarget()) : quarter == 2 ? safeDecimal(target.getQ2AreaTarget()) : quarter == 3 ? safeDecimal(target.getQ3AreaTarget()) : safeDecimal(target.getQ4AreaTarget());
        BigDecimal annualTarget = safeDecimal(target.getAnnualAreaTarget());

        row.put("userId", userId);
        row.put("userName", getCurrentUserName(target));
        row.put("quarterlyTarget", quarterlyTarget);
        row.put("quarterlyActual", quarterlyActual);
        row.put("quarterlyCompletion", calcRate(quarterlyActual, quarterlyTarget));
        row.put("annualTarget", annualTarget);
        row.put("annualActual", annualActual);
        row.put("annualCompletion", calcRate(annualActual, annualTarget));
        row.put("totalCustomers", ownedCustomers);
        row.put("phoneFollowedCount", phoneCount);
        row.put("visitFollowedCount", visitCount);
        row.put("phoneCompletion", calcActivityRate(phoneCount, ownedCustomers));
        row.put("visitCompletion", calcActivityRate(visitCount, ownedCustomers));
        return row;
    }

    private BigDecimal sumDealMetric(Long ownerId, int year, int quarter, String metric) {
        if (ownerId == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal v = customerInfoMapper.sumClosedCustomerMetricByOwnerYearQuarter(ownerId, year, quarter, metric);
        return v != null ? v : BigDecimal.ZERO;
    }

    private BigDecimal calcRate(BigDecimal actual, BigDecimal target) {
        if (target == null || target.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return actual.divide(target, 4, RoundingMode.HALF_UP).multiply(new BigDecimal(100));
    }

    private BigDecimal calcActivityRate(int actual, int total) {
        if (total <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(actual)
            .divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
            .multiply(new BigDecimal(100));
    }

    private BigDecimal safeDecimal(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        if (value == null) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private String getCurrentUserName(SalesTarget target) {
        if (target == null || target.getUserId() == null) {
            return target == null ? "" : target.getUserName();
        }
        SysUser user = userMapper.selectUserById(target.getUserId());
        if (user != null && user.getNickName() != null && !user.getNickName().isEmpty()) {
            return user.getNickName();
        }
        return target.getUserName();
    }

    private SysUser requireActiveMarketingUser(Long userId) {
        SysUser user = userMapper.selectUserById(userId);
        if (!isMarketingDeptMember(user)) {
            throw new ServiceException("销售目标只能关联启用状态的招商部人员");
        }
        return user;
    }

    private SalesTarget findTargetByUserYear(Long userId, Integer year) {
        if (userId == null || year == null) {
            return null;
        }
        SalesTarget query = new SalesTarget();
        query.setUserId(userId);
        query.setYear(year);
        List<SalesTarget> existing = targetMapper.selectSalesTargetList(query);
        return existing.isEmpty() ? null : existing.get(0);
    }

    @Override
    public int saveSalesTarget(SalesTarget salesTarget) {
        SysUser currentUser = SecurityUtils.getLoginUser().getUser();
        boolean global = canViewAllMarketingTargets();
        boolean marketing = isMarketingDeptMember(currentUser);

        if (!global && !marketing) {
            throw new ServiceException("无权维护销售目标");
        }

        if (!global) {
            salesTarget.setUserId(currentUser.getUserId());
            salesTarget.setUserName(currentUser.getNickName());
            if (salesTarget.getTargetId() != null) {
                SalesTarget existing = targetMapper.selectSalesTargetById(salesTarget.getTargetId());
                if (existing == null || !existing.getUserId().equals(currentUser.getUserId())) {
                    throw new ServiceException("无权修改该销售目标");
                }
            }
        } else {
            SysUser targetUser = requireActiveMarketingUser(salesTarget.getUserId());
            salesTarget.setUserName(targetUser.getNickName());
            if (salesTarget.getTargetId() != null) {
                SalesTarget existing = targetMapper.selectSalesTargetById(salesTarget.getTargetId());
                if (existing == null || !isMarketingDeptUserId(existing.getUserId())) {
                    throw new ServiceException("无权操作该记录");
                }
            }
        }

        if (salesTarget.getTargetId() != null) {
            return targetMapper.updateSalesTarget(salesTarget);
        }
        SalesTarget existing = findTargetByUserYear(salesTarget.getUserId(), salesTarget.getYear());
        if (existing != null) {
            salesTarget.setTargetId(existing.getTargetId());
            return targetMapper.updateSalesTarget(salesTarget);
        }
        return targetMapper.insertSalesTarget(salesTarget);
    }

    @Override
    public int deleteSalesTarget(Long targetId) {
        SalesTarget t = targetMapper.selectSalesTargetById(targetId);
        if (t == null) {
            return 0;
        }
        SysUser currentUser = SecurityUtils.getLoginUser().getUser();
        boolean global = canViewAllMarketingTargets();
        boolean marketing = isMarketingDeptMember(currentUser);

        if (!global && !marketing) {
            throw new ServiceException("无权删除销售目标");
        }
        if (global) {
            if (!isMarketingDeptUserId(t.getUserId())) {
                throw new ServiceException("只能删除招商部人员的业绩目标");
            }
        } else {
            if (!t.getUserId().equals(currentUser.getUserId())) {
                throw new ServiceException("只能删除本人的销售目标");
            }
        }
        return targetMapper.deleteSalesTargetById(targetId);
    }

    @Override
    public void initSalesTargetsForDept(Integer year) {
        List<SysUser> users = activeMarketingDeptUsers();

        for (SysUser user : users) {
            SalesTarget q = new SalesTarget();
            q.setUserId(user.getUserId());
            q.setYear(year);
            List<SalesTarget> existing = targetMapper.selectSalesTargetList(q);

            if (!existing.isEmpty()) {
                SalesTarget current = existing.get(0);
                if (user.getNickName() != null && !user.getNickName().equals(current.getUserName())) {
                    current.setUserName(user.getNickName());
                    targetMapper.updateSalesTarget(current);
                }
            } else {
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
        SysUser currentUser = SecurityUtils.getLoginUser().getUser();
        boolean global = canViewAllMarketingTargets();
        boolean marketing = isMarketingDeptMember(currentUser);

        if (!global && !marketing) {
            return Collections.emptyList();
        }

        List<SysUser> users;
        if (global) {
            users = activeMarketingDeptUsers();
        } else {
            users = Collections.singletonList(currentUser);
        }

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
