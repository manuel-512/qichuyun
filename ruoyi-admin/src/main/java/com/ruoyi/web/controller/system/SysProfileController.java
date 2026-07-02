package com.ruoyi.web.controller.system;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.framework.web.service.SmsCodeService;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.mapper.SysUserWechatMapper;
import com.ruoyi.system.domain.SysUserRole;

/**
 * 个人信息 业务处理
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private SmsCodeService smsCodeService;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private SysUserWechatMapper userWechatMapper;

    /**
     * 个人信息
     */
    @GetMapping
    public AjaxResult profile()
    {
        LoginUser loginUser = getLoginUser();
        // 与 getInfo 一致：缓存中的 SysUser 可能缺少嵌套 dept，按主键查库保证头像/部门等完整
        SysUser user = userService.selectUserById(loginUser.getUserId());
        if (user == null)
        {
            user = loginUser.getUser();
        }
        else
        {
            user.setPassword(null);
            String wechatAvatar = resolveWechatAvatar(user.getUserId());
            user.setAvatar(resolveEffectiveAvatar(user, wechatAvatar));
            loginUser.setUser(user);
            tokenService.refreshToken(loginUser);
        }
        AjaxResult ajax = AjaxResult.success(user);
        ajax.put("wechatAvatar", resolveWechatAvatar(loginUser.getUserId()));
        ajax.put("roleGroup", userService.selectUserRoleGroup(loginUser.getUsername()));
        ajax.put("postGroup", userService.selectUserPostGroup(loginUser.getUsername()));
        return ajax;
    }

    private String resolveWechatAvatar(Long userId)
    {
        return userWechatMapper.selectLatestAvatarByUserId(userId);
    }

    private String resolveEffectiveAvatar(SysUser user, String wechatAvatar)
    {
        if (StringUtils.isNotEmpty(user.getAvatar()))
        {
            return user.getAvatar();
        }
        return wechatAvatar;
    }

    /**
     * 修改用户
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult updateProfile(@RequestBody ProfileUpdateBody user)
    {
        LoginUser loginUser = getLoginUser();
        SysUser currentUser = loginUser.getUser();
        String oldPhone = currentUser.getPhonenumber();
        String newPhone = smsCodeService.normalizePhone(user.getPhonenumber());
        boolean phoneChanged = !Objects.equals(StringUtils.trimToEmpty(oldPhone), newPhone);

        if (phoneChanged)
        {
            smsCodeService.validateProfilePhoneCode(newPhone, user.getSmsCode());
        }

        currentUser.setNickName(user.getNickName());
        currentUser.setEmail(user.getEmail());
        currentUser.setPhonenumber(newPhone);
        currentUser.setSex(user.getSex());
        currentUser.setDeptId(user.getDeptId());
        currentUser.setIdCard(user.getIdCard());
        currentUser.setRealName(user.getRealName());
        String currentAvatar = currentUser.getAvatar();
        currentUser.setAvatar(null);

        // 设置角色ID
        if (user.getRoleId() != null)
        {
            currentUser.setRoleIds(new Long[]{user.getRoleId()});
        }

        if (StringUtils.isNotEmpty(user.getPhonenumber()) && !userService.checkPhoneUnique(currentUser))
        {
            return error("修改用户'" + loginUser.getUsername() + "'失败，手机号码已存在");
        }
        if (StringUtils.isNotEmpty(user.getEmail()) && !userService.checkEmailUnique(currentUser))
        {
            return error("修改用户'" + loginUser.getUsername() + "'失败，邮箱账号已存在");
        }
        if (userService.updateUserProfile(currentUser) > 0)
        {
            // 如果提供了角色ID，更新用户角色关联
            if (user.getRoleId() != null)
            {
                userRoleMapper.deleteUserRoleByUserId(currentUser.getUserId());
                List<SysUserRole> list = new ArrayList<>();
                SysUserRole ur = new SysUserRole();
                ur.setUserId(currentUser.getUserId());
                ur.setRoleId(user.getRoleId());
                list.add(ur);
                userRoleMapper.batchUserRole(list);
            }

            // 更新缓存用户信息
            currentUser.setAvatar(currentAvatar);
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改个人信息异常，请联系管理员");
    }

    /**
     * 发送个人资料手机号变更验证码
     */
    @PostMapping("/phone/code")
    @RateLimiter(key = "profilePhoneCode", time = 60, count = 5, limitType = LimitType.IP)
    public AjaxResult sendProfilePhoneCode(@RequestBody Map<String, String> params)
    {
        String phonenumber = smsCodeService.normalizePhone(params.get("phonenumber"));
        smsCodeService.assertPhone(phonenumber);

        SysUser user = new SysUser();
        user.setUserId(getLoginUser().getUserId());
        user.setPhonenumber(phonenumber);
        if (!userService.checkPhoneUnique(user))
        {
            throw new ServiceException("该手机号已被占用，请更换后再试");
        }

        smsCodeService.sendProfilePhoneCode(phonenumber);
        return AjaxResult.success("短信验证码已发送");
    }

    public static class ProfileUpdateBody extends SysUser
    {
        private String smsCode;

        public String getSmsCode()
        {
            return smsCode;
        }

        public void setSmsCode(String smsCode)
        {
            this.smsCode = smsCode;
        }
    }

    /**
     * 重置密码
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping("/updatePwd")
    public AjaxResult updatePwd(@RequestBody Map<String, String> params)
    {
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        LoginUser loginUser = getLoginUser();
        Long userId = loginUser.getUserId();
        SysUser user = userService.selectUserById(userId);
        String password = user.getPassword();
        if (!SecurityUtils.matchesPassword(oldPassword, password))
        {
            return error("修改密码失败，旧密码错误");
        }
        if (SecurityUtils.matchesPassword(newPassword, password))
        {
            return error("新密码不能与旧密码相同");
        }
        newPassword = SecurityUtils.encryptPassword(newPassword);
        if (userService.resetUserPwd(userId, newPassword) > 0)
        {
            // 更新缓存用户密码&密码最后更新时间
            loginUser.getUser().setPwdUpdateDate(DateUtils.getNowDate());
            loginUser.getUser().setPassword(newPassword);
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改密码异常，请联系管理员");
    }

    /**
     * 头像上传
     */
    @Log(title = "用户头像", businessType = BusinessType.UPDATE)
    @PostMapping("/avatar")
    public AjaxResult avatar(@RequestParam("avatarfile") MultipartFile file) throws Exception
    {
        if (!file.isEmpty())
        {
            LoginUser loginUser = getLoginUser();
            String avatar = FileUploadUtils.upload(RuoYiConfig.getAvatarPath(), file, MimeTypeUtils.IMAGE_EXTENSION, true);
            if (userService.updateUserAvatar(loginUser.getUserId(), avatar))
            {
                String oldAvatar = loginUser.getUser().getAvatar();
                if (StringUtils.isNotEmpty(oldAvatar))
                {
                    FileUtils.deleteFile(RuoYiConfig.getProfile() + FileUtils.stripPrefix(oldAvatar));
                }
                AjaxResult ajax = AjaxResult.success();
                ajax.put("imgUrl", avatar);
                // 更新缓存用户头像
                loginUser.getUser().setAvatar(avatar);
                tokenService.setLoginUser(loginUser);
                return ajax;
            }
        }
        return error("上传图片异常，请联系管理员");
    }
}
