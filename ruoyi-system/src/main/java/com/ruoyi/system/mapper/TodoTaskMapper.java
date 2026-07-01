package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.TodoTask;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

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
    public int deleteTodoTaskByBusinessId(@Param("businessId") Long businessId, @Param("businessType") String businessType);
    public int countUnreadByUserId(Long userId);
    public int markAsReadByUserIdAndBusiness(@Param("userId") Long userId, @Param("businessType") String businessType, @Param("businessId") Long businessId);
    public int markAllAsReadByUserIdAndBusinessType(@Param("userId") Long userId, @Param("businessType") String businessType);
    public int completeByUserIdAndBusiness(@Param("userId") Long userId, @Param("businessType") String businessType, @Param("businessId") Long businessId);
    public TodoTask selectByUserIdAndBusiness(@Param("userId") Long userId, @Param("businessType") String businessType, @Param("businessId") Long businessId);
    public Map<String, Object> selectClosureMetricsByUser(@Param("userId") Long userId, @Param("businessType") String businessType, @Param("beginTime") Date beginTime);
}
