package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.TodoTask;
import java.util.List;

/**
 * 待办任务Mapper接口
 *
 * @author ruoyi
 * @date 2026-03-06
 */
public interface TodoTaskMapper
{
    public List<TodoTask> selectTodoTaskList(TodoTask todoTask);
    public TodoTask selectTodoTaskById(Long id);
    public int insertTodoTask(TodoTask todoTask);
    public int updateTodoTask(TodoTask todoTask);
    public int deleteTodoTaskById(Long id);
    public int deleteTodoTaskByBusinessId(Long businessId, String businessType);
    public int countUnreadByUserId(Long userId);
    public int markAsReadByUserIdAndBusiness(Long userId, String businessType, Long businessId);
    public TodoTask selectByUserIdAndBusiness(Long userId, String businessType, Long businessId);
}
