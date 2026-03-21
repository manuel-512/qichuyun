package com.ruoyi.system.service.impl;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.mapper.DashboardMapper;
import com.ruoyi.system.service.IDashboardService;
import com.ruoyi.system.service.ITodoTaskService;
import com.ruoyi.system.domain.TodoTask;

/**
 * 仪表盘 Service 实现
 *
 * 权限矩阵（与补卡/调休/请假审批体系对齐）：
 * - 有审批权限(1,2,3,4): 全局视角，全公司待审批 + 全部客户统计
 * - 部门主管(5,7): 个人视角（无审批权），客户统计为部门级
 * - 普通员工(6,8,9): 个人视角，仅看自己申请 + 个人统计
 */
@Service
public class DashboardServiceImpl implements IDashboardService
{
    @Autowired
    private DashboardMapper dashboardMapper;

    @Autowired
    private ITodoTaskService todoTaskService;

    /** 拥有全公司审批权限的角色（超管+总经理+行政部主管+行政部员工） */
    private static final Set<Long> APPROVAL_ROLE_IDS = Set.of(1L, 2L, 3L, 4L);
    /** 部门主管角色（有部门级客户统计视角，但无审批权） */
    private static final Set<Long> DEPT_MANAGER_ROLE_IDS = Set.of(5L, 7L);

    @Override
    public Map<String, Object> getDashboardData()
    {
        SysUser user = SecurityUtils.getLoginUser().getUser();
        Long userId = user.getUserId();
        Long deptId = user.getDeptId();
        Set<Long> roleIds = user.getRoles().stream()
            .map(r -> r.getRoleId()).collect(Collectors.toSet());

        String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));

        // 审批权限判定（与补卡/调休/请假审批体系对齐）
        boolean hasApprovalAuth = roleIds.stream().anyMatch(APPROVAL_ROLE_IDS::contains);
        boolean isDeptManager = roleIds.stream().anyMatch(DEPT_MANAGER_ROLE_IDS::contains);

        // roleLevel 传给前端，控制"待审批/待处理"标签、"审批处理"快捷入口等UI展示
        String roleLevel = hasApprovalAuth ? "global" : "personal";

        // 客户统计范围（与审批权限解耦）：审批角色看全公司，部门主管看本部门，其他看个人
        String customerScope;
        if (hasApprovalAuth) {
            customerScope = "global";
        } else if (isDeptManager) {
            customerScope = "dept";
        } else {
            customerScope = "personal";
        }

        Map<String, Object> result = new HashMap<>();
        result.put("roleLevel", roleLevel);
        result.put("stats", buildStats(userId, deptId, currentMonth, roleLevel, customerScope));
        result.put("todoList", buildTodoList(userId, roleLevel));
        return result;
    }

    private Map<String, Object> buildStats(Long userId, Long deptId, String month, String roleLevel, String customerScope)
    {
        Map<String, Object> stats = new HashMap<>();

        // 本月出勤（始终查个人）
        double attendanceDays = dashboardMapper.selectAttendanceDays(userId, month);
        stats.put("attendanceDays", attendanceDays);

        // 客户总数（按 customerScope）
        int customerCount;
        if ("global".equals(customerScope)) {
            customerCount = dashboardMapper.selectCustomerCountAll();
        } else if ("dept".equals(customerScope)) {
            customerCount = dashboardMapper.selectCustomerCountByDept(deptId);
        } else {
            customerCount = dashboardMapper.selectCustomerCountByOwner(userId);
        }
        stats.put("customerCount", customerCount);

        // 本月客户数（按 customerScope，与审批权限解耦）
        int monthlyCustomerCount;
        if ("global".equals(customerScope)) {
            monthlyCustomerCount = dashboardMapper.selectMonthlyCustomerCountAll(month);
        } else if ("dept".equals(customerScope)) {
            monthlyCustomerCount = dashboardMapper.selectMonthlyCustomerCountByDept(deptId, month);
        } else {
            monthlyCustomerCount = dashboardMapper.selectMonthlyCustomerCountByOwner(userId, month);
        }
        stats.put("monthlyCustomerCount", monthlyCustomerCount);

        // 成交客户数（仅个人）
        int dealCount = dashboardMapper.selectDealCustomerCount(userId);
        stats.put("dealCount", dealCount);

        // 成交客户总面积（仅个人）
        Double dealArea = dashboardMapper.selectDealCustomerArea(userId);
        stats.put("dealArea", dealArea != null ? dealArea : 0.0);

        // 待审批/待处理数量（按审批权限）
        int pendingCount;
        if ("global".equals(roleLevel)) {
            pendingCount = dashboardMapper.selectPendingCountAll(userId);
        } else {
            pendingCount = dashboardMapper.selectMyNotifyCount(userId);
        }
        stats.put("pendingCount", pendingCount);

        // 本月应发工资（始终查个人）
        Double salary = dashboardMapper.selectSalary(userId, month);
        stats.put("salary", salary != null ? salary : 0);

        return stats;
    }

    private List<Map<String, Object>> buildTodoList(Long userId, String roleLevel)
    {
        List<Map<String, Object>> allItems = new ArrayList<>();

        // 只返回审批结果通知，待审批任务不进消息中心
        List<Map<String, Object>> notifyList = dashboardMapper.selectMyNotifyList(userId);
        for (Map<String, Object> item : notifyList) {
            item.put("source", "notification");
            if (!item.containsKey("title")) {
                String type = (String) item.get("type");
                Object statusObj = item.get("status");
                if (statusObj != null) {
                    int status = ((Number) statusObj).intValue();
                    String result = status == 1 ? "已通过" : "已拒绝";
                    switch (type) {
                        case "leave":   item.put("title", "你的请假申请" + result); break;
                        case "makeup":  item.put("title", "你的补卡申请" + result); break;
                        case "dayoff":  item.put("title", "你的调休申请" + result); break;
                        default:        item.put("title", "你的申请" + result); break;
                    }
                }
            }
            // 如果时间为null，使用当前时间
            if (item.get("time") == null) {
                item.put("time", new Date());
            }
            allItems.add(item);
        }

        // 按类型分组统计
        Map<String, List<Map<String, Object>>> groupedByType = new HashMap<>();
        for (Map<String, Object> item : allItems) {
            String type = (String) item.get("type");
            groupedByType.computeIfAbsent(type, k -> new ArrayList<>()).add(item);
        }

        // 构建分组后的消息列表
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, List<Map<String, Object>>> entry : groupedByType.entrySet()) {
            String type = entry.getKey();
            List<Map<String, Object>> items = entry.getValue();

            Map<String, Object> grouped = new HashMap<>();
            grouped.put("type", type);
            grouped.put("count", items.size());

            // 计算未读数
            long unreadCount = items.stream().filter(item -> {
                Object isRead = item.get("isRead");
                return isRead == null || Boolean.FALSE.equals(isRead) || Integer.valueOf(0).equals(isRead);
            }).count();
            grouped.put("unreadCount", (int) unreadCount);

            // 使用最新的一条作为预览
            items.sort((a, b) -> {
                Object ta = a.get("time"), tb = b.get("time");
                if (ta == null || tb == null) return 0;
                return tb.toString().compareTo(ta.toString());
            });
            Map<String, Object> latest = items.get(0);

            String groupTitle;
            switch (type) {
                case "leave":  groupTitle = "请假申请审批通知"; break;
                case "makeup": groupTitle = "补卡申请审批通知"; break;
                case "dayoff": groupTitle = "调休申请审批通知"; break;
                default:       groupTitle = "系统通知"; break;
            }

            grouped.put("title", groupTitle);
            grouped.put("detail", latest.get("detail"));
            grouped.put("time", latest.get("time"));
            grouped.put("items", items);

            result.add(grouped);
        }

        // 按时间倒序
        result.sort((a, b) -> {
            Object ta = a.get("time"), tb = b.get("time");
            if (ta == null || tb == null) return 0;
            return tb.toString().compareTo(ta.toString());
        });

        return result;
    }

    @Override
    public void markMessageRead(String type, Long id)
    {
        Long userId = SecurityUtils.getUserId();
        switch (type) {
            case "leave":
                dashboardMapper.markLeaveRead(id, userId);
                break;
            case "makeup":
                dashboardMapper.markMakeupRead(id, userId);
                break;
            case "dayoff":
                dashboardMapper.markDayoffRead(id, userId);
                break;
        }
    }
}
