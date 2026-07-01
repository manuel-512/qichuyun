package com.ruoyi.system.service.impl;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IAttendanceParticipantService;
import com.ruoyi.system.service.ISysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Central attendance participant filter.
 */
@Service
public class AttendanceParticipantServiceImpl implements IAttendanceParticipantService
{
    private static final String GENERAL_MANAGER_ROLE_KEY = "general_manager";

    @Autowired
    private ISysUserService userService;

    @Autowired
    private SysUserMapper userMapper;

    @Override
    public boolean isGeneralManager(SysUser user)
    {
        if (hasGeneralManagerRole(user)) {
            return true;
        }
        if (user == null || user.getUserId() == null) {
            return false;
        }
        return hasGeneralManagerRole(userService.selectUserById(user.getUserId()));
    }

    @Override
    public boolean isAttendanceParticipant(SysUser user)
    {
        return user != null
            && user.getUserId() != null
            && "0".equals(user.getStatus())
            && !isGeneralManager(user);
    }

    @Override
    public boolean isAttendanceParticipant(Long userId)
    {
        if (userId == null) {
            return false;
        }
        return isAttendanceParticipant(userService.selectUserById(userId));
    }

    @Override
    public List<SysUser> filterAttendanceParticipants(List<SysUser> users)
    {
        if (users == null || users.isEmpty()) {
            return Collections.emptyList();
        }
        return users.stream()
            .filter(this::isAttendanceParticipant)
            .collect(Collectors.toList());
    }

    @Override
    public Set<Long> selectAttendanceParticipantIds(Long deptId)
    {
        SysUser query = new SysUser();
        query.setStatus("0");
        if (deptId != null) {
            query.setDeptId(deptId);
        }
        return filterAttendanceParticipants(userMapper.selectUserList(query)).stream()
            .map(SysUser::getUserId)
            .collect(Collectors.toSet());
    }

    private boolean hasGeneralManagerRole(SysUser user)
    {
        return user != null && user.getRoles() != null
            && user.getRoles().stream()
                .map(SysRole::getRoleKey)
                .anyMatch(GENERAL_MANAGER_ROLE_KEY::equals);
    }
}
