package com.ruoyi.system.service.impl;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IOperationGrayAccessService;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 运营模块灰度访问控制Service实现
 */
@Service
public class OperationGrayAccessServiceImpl implements IOperationGrayAccessService
{
    private static final String KEY_GRAY_ENABLED = "operation.gray.enabled";
    private static final String KEY_ALLOW_DEPT_NAMES = "operation.gray.allowDeptNames";
    private static final String DEFAULT_ALLOW_DEPT_NAMES = "企宣部";

    private final ISysConfigService sysConfigService;
    private final SysUserMapper sysUserMapper;

    public OperationGrayAccessServiceImpl(ISysConfigService sysConfigService, SysUserMapper sysUserMapper)
    {
        this.sysConfigService = sysConfigService;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public void checkAccess(String username)
    {
        if (StringUtils.isBlank(username))
        {
            return;
        }

        if (!isGrayEnabled())
        {
            return;
        }

        SysUser user = sysUserMapper.selectUserByUserName(username);
        if (user == null || user.getDept() == null || StringUtils.isBlank(user.getDept().getDeptName()))
        {
            throw new ServiceException("灰度校验失败：当前账号未配置部门信息");
        }

        String deptName = user.getDept().getDeptName().trim();
        List<String> allowList = resolveAllowDeptNames();
        boolean matched = allowList.stream().anyMatch(item -> item.equals(deptName));
        if (!matched)
        {
            throw new ServiceException("当前灰度阶段仅允许以下部门试运行：" + String.join("、", allowList));
        }
    }

    private boolean isGrayEnabled()
    {
        String grayEnabled = sysConfigService.selectConfigByKey(KEY_GRAY_ENABLED);
        if (StringUtils.isBlank(grayEnabled))
        {
            return false;
        }
        String normalized = grayEnabled.trim().toLowerCase();
        return "1".equals(normalized) || "true".equals(normalized) || "y".equals(normalized);
    }

    private List<String> resolveAllowDeptNames()
    {
        String configValue = sysConfigService.selectConfigByKey(KEY_ALLOW_DEPT_NAMES);
        String value = StringUtils.isBlank(configValue) ? DEFAULT_ALLOW_DEPT_NAMES : configValue;
        return Arrays.stream(value.split("[,，;；]"))
            .map(String::trim)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .collect(Collectors.toList());
    }
}
