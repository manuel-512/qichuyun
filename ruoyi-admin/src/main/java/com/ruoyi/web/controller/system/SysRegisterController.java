package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.RegisterBody;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.utils.RoleUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.web.service.SysRegisterService;
import com.ruoyi.system.mapper.SysDeptMapper;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysDeptService;

/**
 * 注册验证
 * 
 * @author ruoyi
 */
@RestController
public class SysRegisterController extends BaseController
{
    @Autowired
    private SysRegisterService registerService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private ISysDeptService deptService;

    @Autowired
    private SysRoleMapper roleMapper;

    @PostMapping("/register")
    @RateLimiter(key = "register", time = 60, count = 5, limitType = LimitType.IP)
    public AjaxResult register(@RequestBody RegisterBody user)
    {
        if (!("true".equals(configService.selectConfigByKey("sys.account.registerUser"))))
        {
            return error("当前系统没有开启注册功能！");
        }
        String msg = registerService.register(user);
        return StringUtils.isEmpty(msg) ? success() : error(msg);
    }

    /**
     * 部门树（注册页匿名可选部门）
     */
    @GetMapping("/register/deptTree")
    public AjaxResult registerDeptTree()
    {
        SysDept dept = new SysDept();
        dept.setStatus("0");
        List<SysDept> depts = deptMapper.selectDeptList(dept);
        List<TreeSelect> tree = deptService.buildDeptTreeSelect(depts);
        return success(tree);
    }

    /**
     * 角色列表（注册页匿名可选角色，排除管理员）
     */
    @GetMapping("/register/roleList")
    public AjaxResult registerRoleList()
    {
        SysRole role = new SysRole();
        role.setStatus("0");
        List<SysRole> list = roleMapper.selectRoleList(role);
        List<SysRole> filtered = list.stream()
            .filter(RoleUtils::isSelfRegisterRole)
            .collect(Collectors.toList());
        return success(filtered);
    }
}
