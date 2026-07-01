package com.ruoyi.system.mapper;

import java.math.BigDecimal;
import com.ruoyi.system.domain.AnnualLeaveQuota;

/**
 * 年假额度Mapper接口
 *
 * @author 伊甸
 * @date 2026-03-09
 */
public interface AnnualLeaveQuotaMapper
{
    /**
     * 查询员工指定年份的年假额度
     */
    public AnnualLeaveQuota selectByEmployeeAndYear(Long employeeId, Integer year);

    /**
     * 新增年假额度
     */
    public int insertQuota(AnnualLeaveQuota quota);

    /**
     * 更新年假额度
     */
    public int updateQuota(AnnualLeaveQuota quota);

    /**
     * 扣减年假额度
     */
    public int deductQuota(Long employeeId, Integer year, BigDecimal days);

    /**
     * 恢复年假额度
     */
    public int restoreQuota(Long employeeId, Integer year, BigDecimal days);
}
