package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.SysUserNotice;

public interface SysUserNoticeMapper
{
    public int insertUserNotice(SysUserNotice notice);

    public List<SysUserNotice> selectUserNoticeList(SysUserNotice notice);

    public int updateUserNotice(SysUserNotice notice);

    public int markAllAsRead(Long userId);

    public int selectUnreadCount(Long userId);

    public int deleteByUserAndIds(@Param("userId") Long userId, @Param("noticeIds") Long[] noticeIds);
}
