package com.ruoyi.system.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.service.ITodoTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * 待办任务Controller
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/todo")
public class TodoTaskController extends BaseController
{
    @Autowired
    private ITodoTaskService todoTaskService;

    /**
     * 查询待办任务列表
     */
    @GetMapping("/list")
    public TableDataInfo list(TodoTask todoTask)
    {
        startPage();
        todoTask.setUserId(getUserId());
        List<TodoTask> list = todoTaskService.selectTodoTaskList(todoTask);
        return getDataTable(list);
    }

    /**
     * 获取未读待办数量
     */
    @GetMapping("/unreadCount")
    public AjaxResult getUnreadCount()
    {
        int count = todoTaskService.getUnreadCount(getUserId());
        return success(count);
    }

    /**
     * 标记待办为已读
     */
    @PutMapping("/markRead")
    public AjaxResult markAsRead(@RequestBody TodoTask todoTask)
    {
        todoTaskService.markAsRead(getUserId(), todoTask.getBusinessType(), todoTask.getBusinessId());
        return success();
    }

    /**
     * 删除待办任务
     */
    @PreAuthorize("@ss.hasPermi('system:todo:remove')")
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id)
    {
        return toAjax(todoTaskService.deleteTodoTaskById(id));
    }
}
