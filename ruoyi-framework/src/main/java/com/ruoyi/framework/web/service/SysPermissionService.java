package com.ruoyi.framework.web.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.ISysRoleService;

/**
 * 用户权限处理
 * 
 * @author ruoyi
 */
@Component
public class SysPermissionService
{
    private static final Long ADMIN_DEPT_ID = 101L;
    private static final Long SALES_DEPT_ID = 102L;
    private static final Long FINANCE_DEPT_ID = 103L;
    private static final String ROLE_GENERAL_MANAGER = "general_manager";
    private static final String ROLE_ADMIN_MANAGER = "admin_manager";
    private static final String PERM_PARK_ENTRY_LIST = "system:parkEntry:list";
    private static final String PERM_PARK_ENTRY_QUERY = "system:parkEntry:query";
    private static final String PERM_PARK_ENTRY_ADD = "system:parkEntry:add";
    private static final String PERM_PARK_ENTRY_EDIT = "system:parkEntry:edit";
    private static final String PERM_PARK_ENTRY_EXPORT = "system:parkEntry:export";
    private static final String PERM_PARK_ENTRY_STEP = "system:parkEntry:step";
    private static final String PERM_EMPLOYEE_LIST = "system:employee:list";
    private static final String PERM_EMPLOYEE_QUERY = "system:employee:query";
    private static final String PERM_EMPLOYEE_ADD = "system:employee:add";
    private static final String PERM_EMPLOYEE_EDIT = "system:employee:edit";
    private static final String PERM_EMPLOYEE_REMOVE = "system:employee:remove";
    private static final String PERM_EMPLOYEE_EXPORT = "system:employee:export";

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysMenuService menuService;

    /**
     * 获取角色数据权限
     * 
     * @param user 用户信息
     * @return 角色权限信息
     */
    public Set<String> getRolePermission(SysUser user)
    {
        Set<String> roles = new HashSet<String>();
        // 管理员拥有所有权限
        if (user.isAdmin())
        {
            roles.add(Constants.SUPER_ADMIN);
        }
        else
        {
            roles.addAll(roleService.selectRolePermissionByUserId(user.getUserId()));
        }
        return roles;
    }

    /**
     * 获取菜单数据权限
     * 
     * @param user 用户信息
     * @return 菜单权限信息
     */
    public Set<String> getMenuPermission(SysUser user)
    {
        Set<String> perms = new HashSet<String>();
        // 管理员拥有所有权限
        if (user.isAdmin())
        {
            perms.add(Constants.ALL_PERMISSION);
        }
        else
        {
            List<SysRole> roles = user.getRoles();
            if (!CollectionUtils.isEmpty(roles))
            {
                // 多角色设置permissions属性，以便数据权限匹配权限
                for (SysRole role : roles)
                {
                    if (StringUtils.equals(role.getStatus(), UserConstants.ROLE_NORMAL) && !role.isAdmin())
                    {
                        Set<String> rolePerms = menuService.selectMenuPermsByRoleId(role.getRoleId());
                        role.setPermissions(rolePerms);
                        perms.addAll(rolePerms);
                    }
                }
            }
            else
            {
                perms.addAll(menuService.selectMenuPermsByUserId(user.getUserId()));
            }
            perms.removeIf(perm -> perm != null && perm.startsWith("system:parkEntry:"));
            appendParkEntryPerms(user, perms);
            perms.removeIf(perm -> perm != null && perm.startsWith("system:employee:"));
            appendEmployeeProfilePerms(user, perms);
        }
        return perms;
    }

    private void appendParkEntryPerms(SysUser user, Set<String> perms)
    {
        if (isGeneralManager(user))
        {
            perms.add(PERM_PARK_ENTRY_LIST);
            perms.add(PERM_PARK_ENTRY_QUERY);
            perms.add(PERM_PARK_ENTRY_EXPORT);
            return;
        }
        if (SALES_DEPT_ID.equals(user.getDeptId()))
        {
            perms.add(PERM_PARK_ENTRY_LIST);
            perms.add(PERM_PARK_ENTRY_QUERY);
            perms.add(PERM_PARK_ENTRY_ADD);
            perms.add(PERM_PARK_ENTRY_EDIT);
            perms.add(PERM_PARK_ENTRY_STEP);
            return;
        }
        if (FINANCE_DEPT_ID.equals(user.getDeptId()))
        {
            perms.add(PERM_PARK_ENTRY_LIST);
            perms.add(PERM_PARK_ENTRY_QUERY);
            perms.add(PERM_PARK_ENTRY_EDIT);
            perms.add(PERM_PARK_ENTRY_STEP);
            perms.add(PERM_PARK_ENTRY_EXPORT);
        }
    }

    private void appendEmployeeProfilePerms(SysUser user, Set<String> perms)
    {
        if (!hasEmployeeProfileAccess(user))
        {
            return;
        }
        perms.add(PERM_EMPLOYEE_LIST);
        perms.add(PERM_EMPLOYEE_QUERY);
        perms.add(PERM_EMPLOYEE_ADD);
        perms.add(PERM_EMPLOYEE_EDIT);
        perms.add(PERM_EMPLOYEE_REMOVE);
        perms.add(PERM_EMPLOYEE_EXPORT);
    }

    private boolean hasEmployeeProfileAccess(SysUser user)
    {
        return isGeneralManager(user) || isAdminDept(user);
    }

    private boolean isAdminDept(SysUser user)
    {
        if (user == null)
        {
            return false;
        }
        if (ADMIN_DEPT_ID.equals(user.getDeptId()))
        {
            return true;
        }
        if (CollectionUtils.isEmpty(user.getRoles()))
        {
            return false;
        }
        for (SysRole role : user.getRoles())
        {
            if (ROLE_ADMIN_MANAGER.equals(role.getRoleKey()))
            {
                return true;
            }
        }
        return false;
    }

    private boolean isGeneralManager(SysUser user)
    {
        if (user == null || CollectionUtils.isEmpty(user.getRoles()))
        {
            return false;
        }
        for (SysRole role : user.getRoles())
        {
            if (ROLE_GENERAL_MANAGER.equals(role.getRoleKey()))
            {
                return true;
            }
        }
        return false;
    }
}
