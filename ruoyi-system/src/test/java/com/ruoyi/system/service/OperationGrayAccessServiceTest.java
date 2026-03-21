package com.ruoyi.system.service;

import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.impl.OperationGrayAccessServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * 灰度访问控制测试（8.3.1）
 */
@ExtendWith(MockitoExtension.class)
class OperationGrayAccessServiceTest
{
    private static final String KEY_GRAY_ENABLED = "operation.gray.enabled";
    private static final String TEST_USER = "tester";

    @Mock
    private ISysConfigService sysConfigService;

    @Mock
    private SysUserMapper sysUserMapper;

    @InjectMocks
    private OperationGrayAccessServiceImpl operationGrayAccessService;

    @Test
    void testGrayDisabledWillPassDirectly()
    {
        when(sysConfigService.selectConfigByKey(KEY_GRAY_ENABLED)).thenReturn("0");
        assertDoesNotThrow(() -> operationGrayAccessService.checkAccess(TEST_USER));
    }

    @Test
    void testGrayEnabledAllowDeptCanPass()
    {
        when(sysConfigService.selectConfigByKey(KEY_GRAY_ENABLED)).thenReturn("1");
        when(sysConfigService.selectConfigByKey("operation.gray.allowDeptNames")).thenReturn("企宣部,市场部");
        when(sysUserMapper.selectUserByUserName(TEST_USER)).thenReturn(buildUser("企宣部"));

        assertDoesNotThrow(() -> operationGrayAccessService.checkAccess(TEST_USER));
    }

    @Test
    void testGrayEnabledDenyOtherDept()
    {
        when(sysConfigService.selectConfigByKey(KEY_GRAY_ENABLED)).thenReturn("true");
        when(sysConfigService.selectConfigByKey("operation.gray.allowDeptNames")).thenReturn("企宣部");
        when(sysUserMapper.selectUserByUserName(TEST_USER)).thenReturn(buildUser("销售部"));

        assertThrows(ServiceException.class, () -> operationGrayAccessService.checkAccess(TEST_USER));
    }

    private SysUser buildUser(String deptName)
    {
        SysDept dept = new SysDept();
        dept.setDeptName(deptName);
        SysUser user = new SysUser();
        user.setDept(dept);
        user.setUserName(TEST_USER);
        return user;
    }
}
