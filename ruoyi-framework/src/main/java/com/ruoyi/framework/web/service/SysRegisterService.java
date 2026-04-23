package com.ruoyi.framework.web.service;

import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.RegisterBody;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.user.CaptchaException;
import com.ruoyi.common.exception.user.CaptchaExpireException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.MessageUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.manager.AsyncManager;
import com.ruoyi.framework.manager.factory.AsyncFactory;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 注册校验方法
 * 
 * @author ruoyi
 */
@Component
public class SysRegisterService
{
    private static final Pattern ID_CARD_PATTERN = Pattern.compile(
        "^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[0-9Xx]$");

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysDeptService deptService;

    /**
     * 注册
     */
    public String register(RegisterBody registerBody)
    {
        String msg = "", username = registerBody.getUsername(), password = registerBody.getPassword();
        SysUser sysUser = new SysUser();
        sysUser.setUserName(username);

        // 验证码开关
        boolean captchaEnabled = configService.selectCaptchaEnabled();
        if (captchaEnabled)
        {
            validateCaptcha(username, registerBody.getCode(), registerBody.getUuid());
        }

        if (StringUtils.isEmpty(username))
        {
            msg = "用户名不能为空";
        }
        else if (StringUtils.isEmpty(password))
        {
            msg = "用户密码不能为空";
        }
        else if (username.length() < UserConstants.USERNAME_MIN_LENGTH
                || username.length() > UserConstants.USERNAME_MAX_LENGTH)
        {
            msg = "账户长度必须在2到20个字符之间";
        }
        else if (password.length() < UserConstants.PASSWORD_MIN_LENGTH
                || password.length() > UserConstants.PASSWORD_MAX_LENGTH)
        {
            msg = "密码长度必须在5到20个字符之间";
        }
        else if (StringUtils.isEmpty(registerBody.getRealName())
                || registerBody.getRealName().length() < 2
                || registerBody.getRealName().length() > 30)
        {
            msg = "真实姓名长度必须在2到30个字符之间";
        }
        else if (StringUtils.isEmpty(registerBody.getIdCard())
                || !ID_CARD_PATTERN.matcher(registerBody.getIdCard().trim()).matches())
        {
            msg = "身份证号格式不正确";
        }
        else if (StringUtils.isEmpty(registerBody.getPhonenumber())
                || !registerBody.getPhonenumber().matches("^1[3-9]\\d{9}$"))
        {
            msg = "手机号码格式不正确";
        }
        else if (registerBody.getDeptId() == null || registerBody.getDeptId() <= 0)
        {
            msg = "请选择所属部门";
        }
        else if (registerBody.getRoleId() == null || registerBody.getRoleId() <= 0)
        {
            msg = "请选择所属角色";
        }
        else if (!userService.checkUserNameUnique(sysUser))
        {
            msg = "保存用户'" + username + "'失败，注册账号已存在";
        }
        else
        {
            SysDept dept = deptService.selectDeptById(registerBody.getDeptId());
            if (dept == null || !"0".equals(dept.getStatus()))
            {
                msg = "所选部门无效或已停用";
            }
            else
            {
                SysRole role = roleService.selectRoleById(registerBody.getRoleId());
                if (role == null || !"0".equals(role.getStatus()))
                {
                    msg = "所选角色无效或已停用";
                }
                else if ("admin".equals(role.getRoleKey()))
                {
                    msg = "不允许自助注册为管理员角色";
                }
                else
                {
                    sysUser.setNickName(registerBody.getRealName().trim());
                    sysUser.setRealName(registerBody.getRealName().trim());
                    sysUser.setIdCard(registerBody.getIdCard().trim().toUpperCase());
                    sysUser.setPhonenumber(registerBody.getPhonenumber().trim());
                    sysUser.setDeptId(registerBody.getDeptId());
                    sysUser.setRoleIds(new Long[] { registerBody.getRoleId() });
                    if (StringUtils.isNotEmpty(registerBody.getEmail()))
                    {
                        sysUser.setEmail(registerBody.getEmail().trim());
                    }

                    sysUser.setPwdUpdateDate(DateUtils.getNowDate());
                    sysUser.setPassword(SecurityUtils.encryptPassword(password));
                    sysUser.setStatus("0");
                    sysUser.setDelFlag("0");

                    SysUser phoneCheck = new SysUser();
                    phoneCheck.setPhonenumber(sysUser.getPhonenumber());
                    if (!userService.checkPhoneUnique(phoneCheck))
                    {
                        msg = "手机号码已被使用";
                    }
                    else if (StringUtils.isNotEmpty(sysUser.getEmail()))
                    {
                        SysUser emailCheck = new SysUser();
                        emailCheck.setEmail(sysUser.getEmail());
                        if (!userService.checkEmailUnique(emailCheck))
                        {
                            msg = "邮箱已被使用";
                        }
                    }

                    if (StringUtils.isEmpty(msg))
                    {
                        SysUser idCheck = new SysUser();
                        idCheck.setIdCard(sysUser.getIdCard());
                        if (!userService.checkIdCardUnique(idCheck))
                        {
                            msg = "身份证号已被使用";
                        }
                    }

                    if (StringUtils.isEmpty(msg))
                    {
                        boolean regFlag = userService.registerUser(sysUser);
                        if (!regFlag)
                        {
                            msg = "注册失败,请联系系统管理人员";
                        }
                        else
                        {
                            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.REGISTER, MessageUtils.message("user.register.success")));
                        }
                    }
                }
            }
        }
        return msg;
    }

    /**
     * 校验验证码
     * 
     * @param username 用户名
     * @param code 验证码
     * @param uuid 唯一标识
     * @return 结果
     */
    public void validateCaptcha(String username, String code, String uuid)
    {
        String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.nvl(uuid, "");
        String captcha = redisCache.getCacheObject(verifyKey);
        redisCache.deleteObject(verifyKey);
        if (captcha == null)
        {
            throw new CaptchaExpireException();
        }
        if (!code.equalsIgnoreCase(captcha))
        {
            throw new CaptchaException();
        }
    }
}
