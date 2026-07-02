package com.ruoyi.common.utils;

import com.ruoyi.common.core.domain.entity.SysRole;
import java.util.Map;

/**
 * Role helpers shared by registration and user-profile flows.
 */
public class RoleUtils
{
    private static final String ADMIN_ROLE_KEY = "admin";
    private static final String EMPLOYEE_ROLE_KEY = "employee";
    private static final String STAFF_ROLE_SUFFIX = "_staff";
    private static final Map<Long, String> DEPT_MANAGER_ROLE_KEYS = Map.of(
        100L, "general_manager",
        101L, "admin_manager",
        102L, "sales_manager",
        103L, "finance_manager",
        104L, "promo_manager"
    );

    public static boolean isEmployeeRole(SysRole role)
    {
        if (role == null)
        {
            return false;
        }
        String roleKey = StringUtils.trimToEmpty(role.getRoleKey());
        return EMPLOYEE_ROLE_KEY.equals(roleKey) || roleKey.endsWith(STAFF_ROLE_SUFFIX);
    }

    public static boolean isAssignableRole(SysRole role)
    {
        return role != null && !isEmployeeRole(role);
    }

    public static boolean isSelfRegisterRole(SysRole role)
    {
        if (role == null)
        {
            return false;
        }
        String roleKey = StringUtils.trimToEmpty(role.getRoleKey());
        return "0".equals(role.getStatus())
            && "0".equals(role.getDelFlag())
            && !ADMIN_ROLE_KEY.equals(roleKey)
            && !isEmployeeRole(role);
    }

    public static boolean matchesDept(Long deptId, SysRole role)
    {
        if (deptId == null || role == null)
        {
            return false;
        }
        String expectedRoleKey = DEPT_MANAGER_ROLE_KEYS.get(deptId);
        if (StringUtils.isEmpty(expectedRoleKey))
        {
            return true;
        }
        return expectedRoleKey.equals(StringUtils.trimToEmpty(role.getRoleKey()));
    }
}
