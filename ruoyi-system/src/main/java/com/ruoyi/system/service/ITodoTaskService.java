package com.ruoyi.system.service;

import com.ruoyi.system.domain.TodoTask;
import java.util.List;

/**
 * 待办任务Service接口
 *
 * @author ruoyi
 * @date 2026-03-06
 */
public interface ITodoTaskService
{
    public List<TodoTask> selectTodoTaskList(TodoTask todoTask);
    public int insertTodoTask(TodoTask todoTask);
    public int updateTodoTask(TodoTask todoTask);
    public int deleteTodoTaskById(Long id);
    public int deleteTodoTaskByBusinessId(Long businessId, String businessType);

    /**
     * 创建审批待办任务
     */
    public void createApprovalTodo(Long approverId, String approverName, String businessType,
                                   Long businessId, String title, String content);

    /**
     * 完成待办任务
     */
    public void completeTodo(Long businessId, String businessType);

    /**
     * 获取用户未读待办数量
     */
    public int getUnreadCount(Long userId);

    /**
     * 标记待办为已读
     */
    public void markAsRead(Long userId, String businessType, Long businessId);
    public void markAllAsRead(Long userId, String businessType);

    /**
     * 完成当前用户的业务待办，保留记录但不再进入仪表盘待办列表。
     */
    public int completeUserTodo(Long userId, String businessType, Long businessId);

    /**
     * 创建或更新待办任务（用于定时提醒）
     */
    public void createOrUpdateTodo(Long userId, String userName, String businessType, Long businessId, String title, String content);
}
