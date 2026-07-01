package com.ruoyi.system.service;

import java.util.List;
import java.util.Set;
import com.ruoyi.common.core.domain.entity.SysUser;

/**
 * Defines users who participate in attendance business.
 */
public interface IAttendanceParticipantService
{
    boolean isGeneralManager(SysUser user);

    boolean isAttendanceParticipant(SysUser user);

    boolean isAttendanceParticipant(Long userId);

    List<SysUser> filterAttendanceParticipants(List<SysUser> users);

    Set<Long> selectAttendanceParticipantIds(Long deptId);
}
