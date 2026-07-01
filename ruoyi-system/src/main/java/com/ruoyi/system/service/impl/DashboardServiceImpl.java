package com.ruoyi.system.service.impl;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.mapper.DashboardMapper;
import com.ruoyi.system.service.ICustomerReminderService;
import com.ruoyi.system.service.IDashboardService;
import com.ruoyi.system.service.IParkEntryService;
import com.ruoyi.system.service.ITodoTaskService;
import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * 仪表盘 Service 实现
 *
 * 权限矩阵（与补卡/调休/请假审批体系对齐）：
 * - 有审批权限(1,2,3): 全局视角，全公司待审批 + 全部客户统计
 * - 部门主管(5,7): 个人视角（无审批权），客户统计与客户列表权限保持一致
 * - 其他角色: 个人视角，仅看自己申请 + 个人统计
 */
@Service
public class DashboardServiceImpl implements IDashboardService
{
    private static final Logger log = LoggerFactory.getLogger(DashboardServiceImpl.class);
    @Autowired
    private DashboardMapper dashboardMapper;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private ICustomerReminderService customerReminderService;

    @Autowired
    private IParkEntryService parkEntryService;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    /** 拥有全公司审批权限的角色（超管+总经理+行政部主管） */
    private static final Set<Long> APPROVAL_ROLE_IDS = Set.of(1L, 2L, 3L);

    @Override
    public Map<String, Object> getDashboardData()
    {
        log.info("=== getDashboardData 开始 ===");
        SysUser user = SecurityUtils.getLoginUser().getUser();
        Long userId = user.getUserId();
        Long deptId = user.getDeptId();
        Set<Long> roleIds = user.getRoles().stream()
            .map(r -> r.getRoleId()).collect(Collectors.toSet());

        log.info("用户ID: {}, 部门ID: {}, 角色: {}", userId, deptId, roleIds);

        String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));

        // 审批权限判定（与补卡/调休/请假审批体系对齐）
        boolean hasApprovalAuth = roleIds.stream().anyMatch(APPROVAL_ROLE_IDS::contains);
        log.info("hasApprovalAuth: {}", hasApprovalAuth);

        // roleLevel 传给前端，控制"待审批/待处理"标签、"审批处理"快捷入口等UI展示
        String roleLevel = hasApprovalAuth ? "global" : "personal";
        log.info("roleLevel: {}", roleLevel);

        // 客户统计范围与客户列表权限保持一致：超管/总经理/行政主管看全量，其余仅看本人客户。
        String customerScope = customerVisibilityHelper.hasGlobalCustomerDataScope() ? "global" : "personal";

        Map<String, Object> result = new HashMap<>();
        result.put("roleLevel", roleLevel);
        result.put("stats", buildStats(userId, deptId, currentMonth, roleLevel, customerScope));
        result.put("todoList", buildTodoList(userId, roleLevel));
        
        log.info("=== getDashboardData 结束 === roleLevel={}, todoList={}", roleLevel, result.get("todoList"));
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

        // 成交客户数（与 customerScope 保持一致）
        int dealCount;
        if ("global".equals(customerScope)) {
            dealCount = dashboardMapper.selectDealCustomerCountAll();
        } else if ("dept".equals(customerScope)) {
            dealCount = dashboardMapper.selectDealCustomerCountByDept(deptId);
        } else {
            dealCount = dashboardMapper.selectDealCustomerCount(userId);
        }
        stats.put("dealCount", dealCount);

        // 成交客户总面积（与 customerScope 保持一致）
        Double dealArea;
        if ("global".equals(customerScope)) {
            dealArea = dashboardMapper.selectDealCustomerAreaAll();
        } else if ("dept".equals(customerScope)) {
            dealArea = dashboardMapper.selectDealCustomerAreaByDept(deptId);
        } else {
            dealArea = dashboardMapper.selectDealCustomerArea(userId);
        }
        stats.put("dealArea", dealArea != null ? dealArea : 0.0);

        // 待审批/待处理数量（与 todoList 口径保持一致）
        int pendingCount;
        if ("global".equals(roleLevel)) {
            // 审批人角色：仅统计待审批数量（status = 0）
            pendingCount = dashboardMapper.selectPendingCountAll(userId, shouldHideGeneralManagerApproval());
        } else {
            // 非全局审批角色：只统计自己的未读通知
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
        log.info("=== buildTodoList 开始 === userId={}, roleLevel={}", userId, roleLevel);
        
        List<Map<String, Object>> allItems = new ArrayList<>();

        if ("global".equals(roleLevel)) {
            log.info("用户是审批人，查询待审批列表");
            // 审批人：显示待审批列表（status = 0）
            List<Map<String, Object>> pendingList = dashboardMapper.selectPendingListAll(userId, shouldHideGeneralManagerApproval());
            log.info("待审批列表查询结果: {} 条", pendingList.size());
            for (Map<String, Object> item : pendingList) {
                item.put("source", "pending");
                String type = (String) item.get("type");
                switch (type) {
                    case "leave":   item.put("title", "请假申请待审批"); break;
                    case "makeup":  item.put("title", "补卡申请待审批"); break;
                    case "dayoff":  item.put("title", "调休申请待审批"); break;
                    default:        item.put("title", "申请待审批"); break;
                }
                allItems.add(item);
            }
        } else {
            log.info("用户是非全局审批角色，查询审批结果通知");
            // 非全局审批角色：显示审批结果通知（status = 1,2）
            List<Map<String, Object>> notifyList = dashboardMapper.selectMyNotifyList(userId);
            log.info("审批结果通知查询结果: {} 条", notifyList.size());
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
                if (item.get("time") == null) {
                    item.put("time", new Date());
                }
                allItems.add(item);
            }
        }

        addBusinessTodoItems(allItems, userId);

        log.info("allItems 数量: {}", allItems.size());
        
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

            // 计算未读数（待审批默认未读，审批结果按实际状态）
            long unreadCount;
            if ("global".equals(roleLevel)
                    && !customerReminderService.isCustomerReminderType(type)
                    && !parkEntryService.isParkEntryReminderType(type)) {
                unreadCount = items.size(); // 待审批全部视为未读
            } else {
                unreadCount = items.stream().filter(item -> {
                    Object isRead = item.get("isRead");
                    if (isRead == null) return true;
                    if (Boolean.FALSE.equals(isRead)) return true;
                    // 处理数值类型：Long, Integer, Short 等都为0时视为未读
                    if (isRead instanceof Number) {
                        return ((Number) isRead).intValue() == 0;
                    }
                    return false;
                }).count();
            }
            grouped.put("unreadCount", (int) unreadCount);

            // 使用最新的一条作为预览
            items.sort((a, b) -> {
                Object ta = a.get("time"), tb = b.get("time");
                if (ta == null || tb == null) return 0;
                return tb.toString().compareTo(ta.toString());
            });
            Map<String, Object> latest = items.get(0);

            String groupTitle;
            if ("global".equals(roleLevel)) {
                // 审批人视角
                switch (type) {
                    case "leave":  groupTitle = "请假申请待审批"; break;
                    case "makeup": groupTitle = "补卡申请待审批"; break;
                    case "dayoff": groupTitle = "调休申请待审批"; break;
                    default:       groupTitle = "待审批事项"; break;
                }
            } else {
                // 非全局审批角色视角
                switch (type) {
                    case "leave":  groupTitle = "请假申请审批通知"; break;
                    case "makeup": groupTitle = "补卡申请审批通知"; break;
                    case "dayoff": groupTitle = "调休申请审批通知"; break;
                    default:       groupTitle = "系统通知"; break;
                }
            }

            if (customerReminderService.isCustomerReminderType(type) || parkEntryService.isParkEntryReminderType(type)) {
                Object latestTitle = latest.get("title");
                groupTitle = latestTitle == null
                        ? (parkEntryService.isParkEntryReminderType(type) ? "成交档案提醒" : "客户提醒")
                        : latestTitle.toString();
            }

            grouped.put("title", groupTitle);
            grouped.put("id", latest.get("id"));
            grouped.put("businessId", latest.get("businessId"));
            grouped.put("customerId", latest.get("customerId"));
            grouped.put("parkEntryOrderId", latest.get("parkEntryOrderId"));
            grouped.put("todoId", latest.get("todoId"));
            grouped.put("detail", latest.get("detail"));
            grouped.put("content", latest.get("content"));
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

        log.info("=== buildTodoList 结束 result={}", result);
        return result;
    }

    private void addBusinessTodoItems(List<Map<String, Object>> allItems, Long userId)
    {
        TodoTask query = new TodoTask();
        query.setUserId(userId);
        query.setStatus(0);
        List<TodoTask> todos = todoTaskService.selectTodoTaskList(query);
        if (todos == null || todos.isEmpty()) {
            return;
        }
        for (TodoTask todo : todos) {
            boolean customerReminder = customerReminderService.isCustomerReminderType(todo.getBusinessType());
            boolean parkEntryReminder = parkEntryService.isParkEntryReminderType(todo.getBusinessType());
            if (!customerReminder && !parkEntryReminder) {
                continue;
            }
            Map<String, Object> item = new HashMap<>();
            item.put("source", customerReminder ? "customer" : "parkEntry");
            item.put("type", todo.getBusinessType());
            item.put("id", todo.getBusinessId());
            item.put("todoId", todo.getId());
            item.put("businessId", todo.getBusinessId());
            if (customerReminder) {
                item.put("customerId", todo.getBusinessId());
            }
            if (parkEntryReminder) {
                item.put("parkEntryOrderId", todo.getBusinessId());
            }
            item.put("title", todo.getTitle());
            item.put("detail", todo.getContent());
            item.put("content", todo.getContent());
            item.put("time", todo.getLastRemindTime() != null ? todo.getLastRemindTime() : todo.getCreateTime());
            item.put("isRead", todo.getIsRead());
            allItems.add(item);
        }
    }

    @Override
    public int getPendingCount()
    {
        SysUser user = SecurityUtils.getLoginUser().getUser();
        Long userId = user.getUserId();
        Set<Long> roleIds = user.getRoles().stream()
            .map(r -> r.getRoleId()).collect(Collectors.toSet());
        
        boolean hasApprovalAuth = roleIds.stream().anyMatch(APPROVAL_ROLE_IDS::contains);
        
        if (hasApprovalAuth) {
            return dashboardMapper.selectPendingCountAll(userId, shouldHideGeneralManagerApproval(user));
        }
        return 0;
    }

    @Override
    public Map<String, Object> getPendingCountByType()
    {
        Map<String, Object> result = new HashMap<>();
        
        // 待审批数量（按类型）
        Map<String, Integer> pending = new HashMap<>();
        pending.put("leave", 0);
        pending.put("makeup", 0);
        pending.put("dayoff", 0);
        
        // 审批结果未读数量
        int approvedUnread = 0;
        
        SysUser user = SecurityUtils.getLoginUser().getUser();
        Long userId = user.getUserId();
        Set<Long> roleIds = user.getRoles().stream()
            .map(r -> r.getRoleId()).collect(Collectors.toSet());
        
        boolean hasApprovalAuth = roleIds.stream().anyMatch(APPROVAL_ROLE_IDS::contains);
        
        if (hasApprovalAuth) {
            // 审批人：查询待审批数量
            List<Map<String, Object>> pendingList = dashboardMapper.selectPendingListAll(userId, shouldHideGeneralManagerApproval(user));
            for (Map<String, Object> item : pendingList) {
                String type = (String) item.get("type");
                if (type != null && pending.containsKey(type)) {
                    pending.put(type, pending.get(type) + 1);
                }
            }
            result.put("pending", pending);
            result.put("approved", 0);
        } else {
            // 非全局审批角色：查询审批结果未读数量
            List<Map<String, Object>> notifyList = dashboardMapper.selectMyNotifyList(userId);
            for (Map<String, Object> item : notifyList) {
                Object isRead = item.get("isRead");
                boolean unread = isRead == null || Boolean.FALSE.equals(isRead) 
                    || (isRead instanceof Number && ((Number) isRead).intValue() == 0);
                if (unread) {
                    approvedUnread++;
                }
            }
            result.put("pending", pending);
            result.put("approved", approvedUnread);
        }
        
        log.info("[getPendingCountByType] 返回: pending={}, approved={}", result.get("pending"), result.get("approved"));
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
            default:
                if (customerReminderService.isCustomerReminderType(type) || parkEntryService.isParkEntryReminderType(type)) {
                    todoTaskService.markAsRead(userId, type, id);
                }
        }
    }

    @Override
    public void markTypeAllRead(String type)
    {
        Long userId = SecurityUtils.getUserId();
        switch (type) {
            case "leave":
                dashboardMapper.markAllLeaveRead(userId);
                break;
            case "makeup":
                dashboardMapper.markAllMakeupRead(userId);
                break;
            case "dayoff":
                dashboardMapper.markAllDayoffRead(userId);
                break;
            default:
                if (customerReminderService.isCustomerReminderType(type) || parkEntryService.isParkEntryReminderType(type)) {
                    todoTaskService.markAllAsRead(userId, type);
                }
        }
    }

    private boolean shouldHideGeneralManagerApproval()
    {
        return shouldHideGeneralManagerApproval(SecurityUtils.getLoginUser().getUser());
    }

    private boolean shouldHideGeneralManagerApproval(SysUser user)
    {
        return hasRole(user, "admin_manager")
            && !hasRole(user, "admin")
            && !hasRole(user, "general_manager");
    }

    private boolean hasRole(SysUser user, String roleKey)
    {
        return user != null && user.getRoles() != null
            && user.getRoles().stream().anyMatch(role -> roleKey.equals(role.getRoleKey()));
    }
}
