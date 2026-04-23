package com.ruoyi.system.service.helper;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.CustomerArchive;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.ISysUserService;

/**
 * 客户数据可见范围：与请假等模块一致，超级管理员、总经理、行政部（主管/员工）看全部；
 * 其余人员仅可看：本人引入、本人负责、招商专员为自己、或引入人与自己同部门的客户及其跟进。
 */
@Component
public class CustomerVisibilityHelper {

    @Autowired
    private ISysUserService userService;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    public boolean hasGlobalCustomerDataScope() {
        if (SecurityUtils.isAdmin()) {
            return true;
        }
        List<SysRole> roles = SecurityUtils.getLoginUser().getUser().getRoles();
        if (roles == null) {
            return false;
        }
        for (SysRole r : roles) {
            String k = r.getRoleKey();
            if (Constants.SUPER_ADMIN.equals(k) || "general_manager".equals(k)
                || "admin_manager".equals(k) || "admin_staff".equals(k)) {
                return true;
            }
        }
        return false;
    }

    public void applyScopedCustomerFilter(CustomerInfo customerInfo) {
        if (hasGlobalCustomerDataScope()) {
            return;
        }
        putScopeParams(customerInfo.getParams());
    }

    public void applyScopedCustomerFilter(CustomerFollowRecord record) {
        if (hasGlobalCustomerDataScope()) {
            return;
        }
        putScopeParams(record.getParams());
    }

    private void putScopeParams(Map<String, Object> p) {
        p.put("customerScopeRestricted", Boolean.TRUE);
        p.put("scopeUsername", SecurityUtils.getUsername());
        p.put("scopeUserId", SecurityUtils.getUserId());
        p.put("scopeUserIdStr", String.valueOf(SecurityUtils.getUserId()));
        Long deptId = SecurityUtils.getDeptId();
        p.put("scopeDeptId", deptId != null ? deptId : -1L);
    }

    public boolean canAccessCustomer(CustomerInfo ci) {
        if (ci == null) {
            return false;
        }
        if (hasGlobalCustomerDataScope()) {
            return true;
        }
        String un = SecurityUtils.getUsername();
        Long uid = SecurityUtils.getUserId();
        Long deptId = SecurityUtils.getDeptId();
        if (StringUtils.isNotEmpty(un) && un.equals(ci.getCreateBy())) {
            return true;
        }
        if (uid != null && uid.equals(ci.getOwnerId())) {
            return true;
        }
        if (StringUtils.isNotEmpty(ci.getFollower())) {
            if (ci.getFollower().equals(un) || ci.getFollower().equals(String.valueOf(uid))) {
                return true;
            }
        }
        if (StringUtils.isNotEmpty(ci.getCreateBy()) && deptId != null) {
            SysUser intro = userService.selectUserByUserName(ci.getCreateBy());
            if (intro != null && deptId.equals(intro.getDeptId())) {
                return true;
            }
        }
        return false;
    }

    public boolean canAccessCustomerId(Long customerId) {
        if (customerId == null) {
            return false;
        }
        CustomerInfo ci = customerInfoMapper.selectCustomerInfoById(customerId);
        return canAccessCustomer(ci);
    }

    /**
     * 客户档案：与全局客户角色一致；非全局用户仅可查看、维护 upload_by 为当前登录账号的记录。
     */
    public void applyArchiveScopedFilter(CustomerArchive archive) {
        if (hasGlobalCustomerDataScope()) {
            return;
        }
        archive.getParams().put("archiveScopeRestricted", Boolean.TRUE);
        archive.getParams().put("archiveScopeUploadBy", SecurityUtils.getUsername());
    }

    public boolean canAccessArchive(CustomerArchive a) {
        if (a == null) {
            return false;
        }
        if (hasGlobalCustomerDataScope()) {
            return true;
        }
        String un = SecurityUtils.getUsername();
        return StringUtils.isNotEmpty(un) && un.equals(a.getUploadBy());
    }
}
