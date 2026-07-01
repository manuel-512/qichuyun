package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.AnnualLeaveQuota;
import com.ruoyi.system.mapper.AnnualLeaveQuotaMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IAnnualLeaveQuotaService;
import com.ruoyi.system.service.IAttendanceConfigService;

/**
 * 年假额度Service实现
 *
 * @author 伊甸
 * @date 2026-03-09
 */
@Service
public class AnnualLeaveQuotaServiceImpl implements IAnnualLeaveQuotaService
{
    @Autowired
    private AnnualLeaveQuotaMapper annualLeaveQuotaMapper;

    @Autowired
    private IAttendanceConfigService attendanceConfigService;

    @Autowired
    private SysUserMapper userMapper;

    /**
     * 从配置中获取年假天数
     */
    private BigDecimal getAnnualLeaveDaysFromConfig()
    {
        String configValue = attendanceConfigService.getConfigValueByKey("annual_leave_days");
        return new BigDecimal(configValue != null ? configValue : "5");
    }

    @Override
    public AnnualLeaveQuota getOrInitQuota(Long employeeId, String employeeName, Integer year)
    {
        AnnualLeaveQuota quota = annualLeaveQuotaMapper.selectByEmployeeAndYear(employeeId, year);
        if (quota == null)
        {
            BigDecimal totalDays = getAnnualLeaveDaysFromConfig();
            quota = new AnnualLeaveQuota();
            quota.setEmployeeId(employeeId);
            quota.setEmployeeName(employeeName);
            quota.setYear(year);
            quota.setTotalDays(totalDays);
            quota.setUsedDays(new BigDecimal("0.0"));
            quota.setRemainingDays(totalDays);
            annualLeaveQuotaMapper.insertQuota(quota);
        }
        else if (employeeName != null && !employeeName.equals(quota.getEmployeeName()))
        {
            quota.setEmployeeName(employeeName);
            annualLeaveQuotaMapper.updateQuota(quota);
        }
        return quota;
    }

    @Override
    @Transactional
    public void deductQuota(Long employeeId, Integer year, BigDecimal days)
    {
        int rows = annualLeaveQuotaMapper.deductQuota(employeeId, year, days);
        if (rows == 0)
        {
            throw new ServiceException("扣减年假额度失败");
        }
    }

    @Override
    @Transactional
    public void restoreQuota(Long employeeId, Integer year, BigDecimal days)
    {
        int rows = annualLeaveQuotaMapper.restoreQuota(employeeId, year, days);
        if (rows == 0)
        {
            throw new ServiceException("恢复年假额度失败");
        }
    }

    @Override
    @Transactional
    public int batchInitQuota(Integer year)
    {
        BigDecimal totalDays = getAnnualLeaveDaysFromConfig();
        List<SysUser> users = userMapper.selectUserList(new SysUser());
        int count = 0;
        for (SysUser user : users)
        {
            if (user.getUserId() == null) continue;
            AnnualLeaveQuota existing = annualLeaveQuotaMapper.selectByEmployeeAndYear(user.getUserId(), year);
            if (existing == null)
            {
                AnnualLeaveQuota quota = new AnnualLeaveQuota();
                quota.setEmployeeId(user.getUserId());
                quota.setEmployeeName(user.getNickName());
                quota.setYear(year);
                quota.setTotalDays(totalDays);
                quota.setUsedDays(new BigDecimal("0.0"));
                quota.setRemainingDays(totalDays);
                annualLeaveQuotaMapper.insertQuota(quota);
                count++;
            }
        }
        return count;
    }

    @Override
    @Transactional
    public int batchUpdateTotalDays(Integer year)
    {
        BigDecimal newTotalDays = getAnnualLeaveDaysFromConfig();
        List<SysUser> users = userMapper.selectUserList(new SysUser());
        int count = 0;
        for (SysUser user : users)
        {
            if (user.getUserId() == null) continue;
            AnnualLeaveQuota quota = annualLeaveQuotaMapper.selectByEmployeeAndYear(user.getUserId(), year);
            if (quota != null)
            {
                BigDecimal diff = newTotalDays.subtract(quota.getTotalDays());
                quota.setEmployeeName(user.getNickName());
                quota.setTotalDays(newTotalDays);
                quota.setRemainingDays(quota.getRemainingDays().add(diff));
                annualLeaveQuotaMapper.updateQuota(quota);
                count++;
            }
        }
        return count;
    }
}
