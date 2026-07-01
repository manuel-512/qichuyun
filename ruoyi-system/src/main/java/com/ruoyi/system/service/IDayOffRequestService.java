package com.ruoyi.system.service;

import java.util.List;
import java.time.YearMonth;
import com.ruoyi.system.domain.DayOffRequest;
import com.ruoyi.system.domain.vo.DayOffQuotaSummary;

/**
 * 调休申请Service接口
 *
 * @author 伊甸
 * @date 2026-02-27
 */
public interface IDayOffRequestService
{
    public DayOffRequest selectDayOffRequestById(Long id);

    public List<DayOffRequest> selectDayOffRequestList(DayOffRequest dayOffRequest);

    public int insertDayOffRequest(DayOffRequest dayOffRequest);

    public int updateDayOffRequest(DayOffRequest dayOffRequest);

    public int deleteDayOffRequestByIds(Long[] ids);

    /**
     * 获取员工指定月份的调休额度汇总
     *
     * @param employeeId 员工ID
     * @param yearMonth  月份
     * @return 调休额度汇总
     */
    public DayOffQuotaSummary getMonthlyQuotaSummary(Long employeeId, YearMonth yearMonth);

    /** 审批通过（自动生成考勤记录） */
    public int approve(Long id, String approveRemark);

    /** 审批拒绝 */
    public int reject(Long id, String approveRemark);

    /** 员工撤销调休申请（仅待审批状态可撤销） */
    public int cancel(Long id);

    /** 管理员直接安排调休（免审批） */
    public int assignDayOff(DayOffRequest dayOffRequest);
}
