package com.ruoyi.system.service.impl;

import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.mapper.TodoTaskMapper;
import com.ruoyi.system.service.ITodoTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.Date;
import java.util.List;

/**
 * 待办任务Service业务层处理
 *
 * @author ruoyi
 * @date 2026-03-06
 */
@Service
public class TodoTaskServiceImpl implements ITodoTaskService
{
    @Autowired
    private TodoTaskMapper todoTaskMapper;

    @Override
    public List<TodoTask> selectTodoTaskList(TodoTask todoTask)
    {
        return todoTaskMapper.selectTodoTaskList(todoTask);
    }

    @Override
    public int insertTodoTask(TodoTask todoTask)
    {
        return todoTaskMapper.insertTodoTask(todoTask);
    }

    @Override
    public int updateTodoTask(TodoTask todoTask)
    {
        return todoTaskMapper.updateTodoTask(todoTask);
    }

    @Override
    public int deleteTodoTaskById(Long id)
    {
        return todoTaskMapper.deleteTodoTaskById(id);
    }

    @Override
    public int deleteTodoTaskByBusinessId(Long businessId, String businessType)
    {
        return todoTaskMapper.deleteTodoTaskByBusinessId(businessId, businessType);
    }

    @Override
    public void createApprovalTodo(Long approverId, String approverName, String businessType,
                                   Long businessId, String title, String content)
    {
        TodoTask todo = new TodoTask();
        todo.setUserId(approverId);
        todo.setUserName(approverName);
        todo.setTitle(title);
        todo.setContent(content);
        todo.setBusinessType(businessType);
        todo.setBusinessId(businessId);
        todo.setStatus(0);
        todo.setPriority(1);
        todo.setIsRead(0);
        todo.setLastRemindTime(new Date());
        todoTaskMapper.insertTodoTask(todo);
    }

    @Override
    public void completeTodo(Long businessId, String businessType)
    {
        todoTaskMapper.deleteTodoTaskByBusinessId(businessId, businessType);
    }

    @Override
    public int getUnreadCount(Long userId)
    {
        return todoTaskMapper.countUnreadByUserId(userId);
    }

    @Override
    public void markAsRead(Long userId, String businessType, Long businessId)
    {
        todoTaskMapper.markAsReadByUserIdAndBusiness(userId, businessType, businessId);
    }

    @Override
    public void markAllAsRead(Long userId, String businessType)
    {
        todoTaskMapper.markAllAsReadByUserIdAndBusinessType(userId, businessType);
    }

    @Override
    public int completeUserTodo(Long userId, String businessType, Long businessId)
    {
        if (userId == null || businessType == null || businessId == null)
        {
            return 0;
        }
        return todoTaskMapper.completeByUserIdAndBusiness(userId, businessType, businessId);
    }

    @Override
    public void createOrUpdateTodo(Long userId, String userName, String businessType, Long businessId, String title, String content)
    {
        TodoTask existingTodo = todoTaskMapper.selectByUserIdAndBusiness(userId, businessType, businessId);
        if (existingTodo != null) {
            existingTodo.setIsRead(0);
            existingTodo.setLastRemindTime(new Date());
            todoTaskMapper.updateTodoTask(existingTodo);
        } else {
            TodoTask todo = new TodoTask();
            todo.setUserId(userId);
            todo.setUserName(userName);
            todo.setTitle(title);
            todo.setContent(content);
            todo.setBusinessType(businessType);
            todo.setBusinessId(businessId);
            todo.setStatus(0);
            todo.setPriority(1);
            todo.setIsRead(0);
            todo.setLastRemindTime(new Date());
            todoTaskMapper.insertTodoTask(todo);
        }
    }
}
