package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.service.ISysUserNoticeService;

@RestController
@RequestMapping("/system/userNotice")
public class SysUserNoticeController extends BaseController
{
    @Autowired
    private ISysUserNoticeService userNoticeService;

    @GetMapping("/list")
    public TableDataInfo list(SysUserNotice notice)
    {
        notice.setUserId(SecurityUtils.getUserId());
        startPage();
        List<SysUserNotice> list = userNoticeService.selectUserNoticeList(notice);
        return getDataTable(list);
    }

    @GetMapping("/unreadCount")
    public AjaxResult unreadCount()
    {
        Long userId = SecurityUtils.getUserId();
        return AjaxResult.success(userNoticeService.selectUnreadCount(userId));
    }

    @PutMapping("/read/{noticeId}")
    public AjaxResult markAsRead(@PathVariable Long noticeId)
    {
        Long userId = SecurityUtils.getUserId();
        return toAjax(userNoticeService.markAsRead(noticeId, userId));
    }

    @PutMapping("/readAll")
    public AjaxResult markAllAsRead()
    {
        Long userId = SecurityUtils.getUserId();
        return toAjax(userNoticeService.markAllAsRead(userId));
    }

    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        Long userId = SecurityUtils.getUserId();
        return toAjax(userNoticeService.deleteByIds(userId, ids));
    }
}
