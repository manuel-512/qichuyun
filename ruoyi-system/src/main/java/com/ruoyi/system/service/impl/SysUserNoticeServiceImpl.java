package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.mapper.SysUserNoticeMapper;
import com.ruoyi.system.service.ISysUserNoticeService;

@Service
public class SysUserNoticeServiceImpl implements ISysUserNoticeService
{
    @Autowired
    private SysUserNoticeMapper userNoticeMapper;

    @Override
    public int insertUserNotice(SysUserNotice notice)
    {
        notice.setCreateTime(DateUtils.getNowDate());
        return userNoticeMapper.insertUserNotice(notice);
    }

    @Override
    public List<SysUserNotice> selectUserNoticeList(SysUserNotice notice)
    {
        return userNoticeMapper.selectUserNoticeList(notice);
    }

    @Override
    public int markAsRead(Long noticeId, Long userId)
    {
        SysUserNotice notice = new SysUserNotice();
        notice.setNoticeId(noticeId);
        notice.setUserId(userId);
        notice.setStatus("1");
        return userNoticeMapper.updateUserNotice(notice);
    }

    @Override
    public int markAllAsRead(Long userId)
    {
        return userNoticeMapper.markAllAsRead(userId);
    }

    @Override
    public int selectUnreadCount(Long userId)
    {
        return userNoticeMapper.selectUnreadCount(userId);
    }

    @Override
    public int deleteByIds(Long userId, Long[] noticeIds)
    {
        return userNoticeMapper.deleteByUserAndIds(userId, noticeIds);
    }
}
