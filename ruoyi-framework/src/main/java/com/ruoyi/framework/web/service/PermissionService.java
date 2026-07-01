package com.ruoyi.framework.web.service;

import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.security.context.PermissionContextHolder;

/**
 * RuoYi首创 自定义权限实现，ss取自SpringSecurity首字母
 * 
 * @author ruoyi
 */
@Service("ss")
public class PermissionService
{
    private static final Long ADMIN_DEPT_ID = 101L;
    private static final Long SALES_DEPT_ID = 102L;
    private static final Long FINANCE_DEPT_ID = 103L;
    private static final String ROLE_GENERAL_MANAGER = "general_manager";
    private static final String ROLE_ADMIN_MANAGER = "admin_manager";

    /**
     * 验证用户是否具备某权限
     * 
     * @param permission 权限字符串
     * @return 用户是否具备某权限
     */
    public boolean hasPermi(String permission)
    {
        if (StringUtils.isEmpty(permission))
        {
            return false;
        }
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (StringUtils.isNull(loginUser) || CollectionUtils.isEmpty(loginUser.getPermissions()))
        {
            return false;
        }
        PermissionContextHolder.setContext(permission);
        return hasPermissions(loginUser.getPermissions(), permission);
    }

    /**
     * 验证用户是否不具备某权限，与 hasPermi逻辑相反
     *
     * @param permission 权限字符串
     * @return 用户是否不具备某权限
     */
    public boolean lacksPermi(String permission)
    {
        return hasPermi(permission) != true;
    }

    /**
     * 验证用户是否具有以下任意一个权限
     *
     * @param permissions 以 PERMISSION_DELIMITER 为分隔符的权限列表
     * @return 用户是否具有以下任意一个权限
     */
    public boolean hasAnyPermi(String permissions)
    {
        if (StringUtils.isEmpty(permissions))
        {
            return false;
        }
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (StringUtils.isNull(loginUser) || CollectionUtils.isEmpty(loginUser.getPermissions()))
        {
            return false;
        }
        PermissionContextHolder.setContext(permissions);
        Set<String> authorities = loginUser.getPermissions();
        for (String permission : permissions.split(Constants.PERMISSION_DELIMITER))
        {
            if (permission != null && hasPermissions(authorities, permission))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断用户是否拥有某个角色
     * 
     * @param role 角色字符串
     * @return 用户是否具备某角色
     */
    public boolean hasRole(String role)
    {
        if (StringUtils.isEmpty(role))
        {
            return false;
        }
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (StringUtils.isNull(loginUser) || CollectionUtils.isEmpty(loginUser.getUser().getRoles()))
        {
            return false;
        }
        for (SysRole sysRole : loginUser.getUser().getRoles())
        {
            String roleKey = sysRole.getRoleKey();
            if (Constants.SUPER_ADMIN.equals(roleKey) || roleKey.equals(StringUtils.trim(role)))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 验证用户是否不具备某角色，与 isRole逻辑相反。
     *
     * @param role 角色名称
     * @return 用户是否不具备某角色
     */
    public boolean lacksRole(String role)
    {
        return hasRole(role) != true;
    }

    /**
     * 验证用户是否具有以下任意一个角色
     *
     * @param roles 以 ROLE_DELIMITER 为分隔符的角色列表
     * @return 用户是否具有以下任意一个角色
     */
    public boolean hasAnyRoles(String roles)
    {
        if (StringUtils.isEmpty(roles))
        {
            return false;
        }
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (StringUtils.isNull(loginUser) || CollectionUtils.isEmpty(loginUser.getUser().getRoles()))
        {
            return false;
        }
        for (String role : roles.split(Constants.ROLE_DELIMITER))
        {
            if (hasRole(role))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 成交档案访问范围：超级管理员、总经理、招商部、财务部。
     */
    public boolean hasParkEntryAccess()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        return isAdmin(loginUser) || isGeneralManager(loginUser) || isSalesDept(loginUser) || isFinanceDept(loginUser);
    }

    /**
     * 员工档案访问范围：超级管理员、总经理、行政部。
     */
    public boolean hasEmployeeProfileAccess()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        return isAdmin(loginUser) || isGeneralManager(loginUser) || isAdminDept(loginUser);
    }

    /**
     * 成交客户创建范围：超级管理员、招商部。
     */
    public boolean hasParkEntryCreate()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        return isAdmin(loginUser) || isSalesDept(loginUser);
    }

    /**
     * 成交档案办理范围：超级管理员、招商部、财务部；总经理仅查看。
     */
    public boolean hasParkEntryOperate()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        return isAdmin(loginUser) || isSalesDept(loginUser) || isFinanceDept(loginUser);
    }

    /**
     * 判断是否包含权限
     * 
     * @param permissions 权限列表
     * @param permission 权限字符串
     * @return 用户是否具备某权限
     */
    public boolean hasSalesControlView()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        return isAdmin(loginUser) || isSalesDept(loginUser) || hasPermi("system:building:list");
    }

    public boolean hasSalesControlEdit()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        return isAdmin(loginUser) || isSalesDept(loginUser)
                || hasPermi("system:building:edit") || hasPermi("system:building:import");
    }

    private boolean hasPermissions(Set<String> permissions, String permission)
    {
        return permissions.contains(Constants.ALL_PERMISSION) || permissions.contains(StringUtils.trim(permission));
    }

    private boolean isAdmin(LoginUser loginUser)
    {
        return loginUser != null && SecurityUtils.isAdmin(loginUser.getUserId());
    }

    private boolean isSalesDept(LoginUser loginUser)
    {
        return loginUser != null && SALES_DEPT_ID.equals(loginUser.getDeptId());
    }

    private boolean isFinanceDept(LoginUser loginUser)
    {
        return loginUser != null && FINANCE_DEPT_ID.equals(loginUser.getDeptId());
    }

    private boolean isAdminDept(LoginUser loginUser)
    {
        if (loginUser == null)
        {
            return false;
        }
        if (ADMIN_DEPT_ID.equals(loginUser.getDeptId()))
        {
            return true;
        }
        if (loginUser.getUser() == null || CollectionUtils.isEmpty(loginUser.getUser().getRoles()))
        {
            return false;
        }
        for (SysRole role : loginUser.getUser().getRoles())
        {
            if (ROLE_ADMIN_MANAGER.equals(role.getRoleKey()))
            {
                return true;
            }
        }
        return false;
    }

    private boolean isGeneralManager(LoginUser loginUser)
    {
        if (loginUser == null || loginUser.getUser() == null || CollectionUtils.isEmpty(loginUser.getUser().getRoles()))
        {
            return false;
        }
        for (SysRole role : loginUser.getUser().getRoles())
        {
            if (ROLE_GENERAL_MANAGER.equals(role.getRoleKey()))
            {
                return true;
            }
        }
        return false;
    }
}
