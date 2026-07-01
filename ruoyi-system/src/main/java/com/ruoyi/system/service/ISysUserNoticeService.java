package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.SysUserNotice;

public interface ISysUserNoticeService
{
    public int insertUserNotice(SysUserNotice notice);

    public List<SysUserNotice> selectUserNoticeList(SysUserNotice notice);

    public int markAsRead(Long noticeId, Long userId);

    public int markAllAsRead(Long userId);

    public int selectUnreadCount(Long userId);

    public int deleteByIds(Long userId, Long[] noticeIds);
}
