package com.ruoyi.system.service;

import java.math.BigDecimal;
import com.ruoyi.system.domain.AnnualLeaveQuota;

/**
 * 年假额度Service接口
 *
 * @author 伊甸
 * @date 2026-03-09
 */
public interface IAnnualLeaveQuotaService
{
    /**
     * 查询或初始化员工年假额度
     */
    public AnnualLeaveQuota getOrInitQuota(Long employeeId, String employeeName, Integer year);

    /**
     * 扣减年假额度
     */
    public void deductQuota(Long employeeId, Integer year, BigDecimal days);

    /**
     * 恢复年假额度
     */
    public void restoreQuota(Long employeeId, Integer year, BigDecimal days);

    /**
     * 批量初始化所有员工的年假额度
     */
    public int batchInitQuota(Integer year);

    /**
     * 批量更新所有员工的年假总天数
     */
    public int batchUpdateTotalDays(Integer year);
}
