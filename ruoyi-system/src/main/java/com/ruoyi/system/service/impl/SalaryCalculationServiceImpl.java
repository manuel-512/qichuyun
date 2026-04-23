package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.kie.api.KieBase;
import org.kie.api.runtime.KieSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.salary.SalaryCalculation;
import com.ruoyi.system.domain.salary.SalaryCalculationFact;
import com.ruoyi.system.mapper.AttendanceImportLogMapper;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.SalaryCalculationMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISalaryCalculationService;

/**
 * 工资计算Service实现
 *
 * @author ruoyi
 */
@Service
public class SalaryCalculationServiceImpl implements ISalaryCalculationService
{
    private static final Logger log = LoggerFactory.getLogger(SalaryCalculationServiceImpl.class);
    private static final String IMPORT_REMARK_MARKER = "[ATTENDANCE_EXCEL_IMPORT]";

    /** 默认底薪（后续由salary_config表配置） */
    private static final BigDecimal DEFAULT_BASE_SALARY = new BigDecimal("6600");

    /** 默认应出勤天数 */
    private static final int DEFAULT_REQUIRED_DAYS = 24;

    @Autowired
    private SalaryCalculationMapper salaryCalculationMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private AttendanceImportLogMapper attendanceImportLogMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private KieBase kieBase;

    @Override
    public SalaryCalculation selectSalaryCalculationById(Long id)
    {
        return salaryCalculationMapper.selectSalaryCalculationById(id);
    }

    @Override
    public List<SalaryCalculation> selectSalaryCalculationList(SalaryCalculation query)
    {
        return salaryCalculationMapper.selectSalaryCalculationList(query);
    }

    @Override
    @Transactional
    public SalaryCalculation calculateSalary(Long employeeId, String month)
    {
        // 1. 查询员工信息
        SysUser user = sysUserMapper.selectUserById(employeeId);
        if (user == null)
        {
            throw new RuntimeException("员工不存在: " + employeeId);
        }

        // 2. 查询该月考勤记录
        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(employeeId);
        YearMonth ym = YearMonth.parse(month, DateTimeFormatter.ofPattern("yyyy-MM"));
        query.setBeginClockTime(ym.atDay(1).toString());
        query.setEndClockTime(ym.atEndOfMonth().toString());
        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);

        SalaryCalculation existingCalc = salaryCalculationMapper.selectByEmployeeAndMonth(buildEmployeeMonthQuery(employeeId, month));
        boolean hasImportedMonth = attendanceImportLogMapper.countByImportMonth(month) > 0;
        boolean useImportedSummary = shouldUseImportedSummary(existingCalc, hasImportedMonth);

        // 3. 统计考勤数据（无打卡明细时回退到已导入的月度汇总）
        BigDecimal actualDays;
        int lateCount;
        int earlyLeaveCount;
        int missedPunchCount;
        int absentDays;
        if (useImportedSummary && existingCalc != null && existingCalc.getActualDays() != null)
        {
            actualDays = existingCalc.getActualDays();
            lateCount = existingCalc.getLateCount();
            earlyLeaveCount = existingCalc.getEarlyLeaveCount();
            missedPunchCount = existingCalc.getMissedPunchCount();
            absentDays = existingCalc.getAbsentDays();
        }
        else if ((records == null || records.isEmpty()) && existingCalc != null && existingCalc.getActualDays() != null)
        {
            actualDays = existingCalc.getActualDays();
            lateCount = existingCalc.getLateCount();
            earlyLeaveCount = existingCalc.getEarlyLeaveCount();
            missedPunchCount = existingCalc.getMissedPunchCount();
            absentDays = existingCalc.getAbsentDays();
        }
        else
        {
            actualDays = countActualDays(records);
            lateCount = countByStatus(records, 1L);
            earlyLeaveCount = countByStatus(records, 2L);
            missedPunchCount = countMissedPunch(records);
            absentDays = countByStatus(records, 4L);
        }

        BigDecimal baseSalary = (existingCalc != null && existingCalc.getBaseSalary() != null
                && existingCalc.getBaseSalary().compareTo(BigDecimal.ZERO) > 0)
                ? existingCalc.getBaseSalary() : DEFAULT_BASE_SALARY;
        int requiredDays = (existingCalc != null && existingCalc.getRequiredDays() > 0)
                ? existingCalc.getRequiredDays() : DEFAULT_REQUIRED_DAYS;
        BigDecimal workdayOvertimeHours = existingCalc != null && existingCalc.getWorkdayOvertimeHours() != null
                ? existingCalc.getWorkdayOvertimeHours() : BigDecimal.ZERO;
        BigDecimal weekendOvertimeHours = existingCalc != null && existingCalc.getWeekendOvertimeHours() != null
                ? existingCalc.getWeekendOvertimeHours() : BigDecimal.ZERO;
        BigDecimal holidayOvertimeHours = existingCalc != null && existingCalc.getHolidayOvertimeHours() != null
                ? existingCalc.getHolidayOvertimeHours() : BigDecimal.ZERO;
        BigDecimal socialInsurance = existingCalc != null && existingCalc.getSocialInsurance() != null
                ? existingCalc.getSocialInsurance() : BigDecimal.ZERO;
        BigDecimal housingFund = existingCalc != null && existingCalc.getHousingFund() != null
                ? existingCalc.getHousingFund() : BigDecimal.ZERO;

        // 4. 构建Drools Fact
        SalaryCalculationFact fact = new SalaryCalculationFact();
        fact.setEmployeeId(employeeId);
        fact.setEmployeeName(user.getNickName());
        fact.setMonth(month);
        fact.setBaseSalary(baseSalary);
        fact.setRequiredDays(requiredDays);
        fact.setActualDays(actualDays);
        fact.setLateCount(lateCount);
        fact.setEarlyLeaveCount(earlyLeaveCount);
        fact.setMissedPunchCount(missedPunchCount);
        fact.setAbsentDays(absentDays);
        fact.setWorkdayOvertimeHours(workdayOvertimeHours);
        fact.setWeekendOvertimeHours(weekendOvertimeHours);
        fact.setHolidayOvertimeHours(holidayOvertimeHours);
        fact.setSocialInsurance(socialInsurance);
        fact.setHousingFund(housingFund);

        // 5. 执行Drools规则
        KieSession session = kieBase.newKieSession();
        session.insert(fact);
        session.fireAllRules();
        session.dispose();

        log.info("工资计算完成: {}", fact);

        // 6. 保存结果
        return saveCalculationResult(fact, user);
    }

    @Override
    @Transactional
    public int batchCalculateSalary(String month)
    {
        // 查询所有正常状态的用户
        SysUser userQuery = new SysUser();
        userQuery.setStatus("0");
        List<SysUser> users = sysUserMapper.selectUserList(userQuery);

        int count = 0;
        for (SysUser user : users)
        {
            try
            {
                calculateSalary(user.getUserId(), month);
                count++;
            }
            catch (Exception e)
            {
                log.error("计算员工[{}]工资失败: {}", user.getNickName(), e.getMessage());
            }
        }
        log.info("批量工资计算完成，共处理 {}/{} 人", count, users.size());
        return count;
    }

    @Override
    @Transactional
    public SalaryCalculation recalculateSalary(Long id)
    {
        SalaryCalculation existing = salaryCalculationMapper.selectSalaryCalculationById(id);
        if (existing == null)
        {
            throw new RuntimeException("工资记录不存在: " + id);
        }
        return calculateSalary(existing.getEmployeeId(), existing.getMonth());
    }

    @Override
    public int deleteSalaryCalculationByIds(Long[] ids)
    {
        return salaryCalculationMapper.deleteSalaryCalculationByIds(ids);
    }

    // ========== 私有方法 ==========

    /** 统计视为出勤天数（用于工资计算） */
    private BigDecimal countActualDays(List<AttendanceRecord> records)
    {
        Map<LocalDate, DaySummary> daySummaryMap = buildDaySummaryMap(records);
        double totalDays = 0d;
        for (DaySummary summary : daySummaryMap.values())
        {
            totalDays += evaluateActualDays(summary);
        }
        return BigDecimal.valueOf(normalizeHalf(totalDays)).setScale(1, RoundingMode.HALF_UP);
    }

    /** 按状态统计次数 */
    private int countByStatus(List<AttendanceRecord> records, Long status)
    {
        if (status == null) {
            return 0;
        }
        Map<LocalDate, DaySummary> daySummaryMap = buildDaySummaryMap(records);
        int count = 0;
        for (DaySummary summary : daySummaryMap.values()) {
            count += countStatus(summary.clockInRecord, status);
            count += countStatus(summary.clockOutRecord, status);
        }
        return count;
    }

    /** 统计缺卡次数：某天只有上班卡没有下班卡，或只有下班卡没有上班卡 */
    private int countMissedPunch(List<AttendanceRecord> records)
    {
        Map<LocalDate, DaySummary> byDate = buildDaySummaryMap(records);
        int missed = 0;
        for (DaySummary daySummary : byDate.values())
        {
            boolean hasClockIn = daySummary.clockInRecord != null;
            boolean hasClockOut = daySummary.clockOutRecord != null;
            if (hasClockIn && !hasClockOut)
            {
                missed++;
            }
            else if (!hasClockIn && hasClockOut)
            {
                missed++;
            }
        }
        return missed;
    }

    private Map<LocalDate, DaySummary> buildDaySummaryMap(List<AttendanceRecord> records)
    {
        Map<LocalDate, DaySummary> daySummaryMap = new HashMap<>();
        if (records == null) {
            return daySummaryMap;
        }
        for (AttendanceRecord record : records)
        {
            if (record == null || record.getClockTime() == null || record.getClockType() == null) {
                continue;
            }
            LocalDate date = record.getClockTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            DaySummary summary = daySummaryMap.computeIfAbsent(date, k -> new DaySummary());
            if (record.getClockType() == 1L) {
                if (isPreferredRecord(record, summary.clockInRecord)) {
                    summary.clockInRecord = record;
                }
            } else if (record.getClockType() == 2L) {
                if (isPreferredRecord(record, summary.clockOutRecord)) {
                    summary.clockOutRecord = record;
                }
            }
        }
        return daySummaryMap;
    }

    private boolean isPreferredRecord(AttendanceRecord candidate, AttendanceRecord current)
    {
        if (candidate == null) {
            return false;
        }
        if (current == null) {
            return true;
        }
        Date candidateTime = candidate.getClockTime();
        Date currentTime = current.getClockTime();
        if (candidateTime != null && currentTime != null) {
            int compare = candidateTime.compareTo(currentTime);
            if (compare != 0) {
                return compare > 0;
            }
        } else if (candidateTime != null) {
            return true;
        } else if (currentTime != null) {
            return false;
        }
        boolean candidateOff = isOffRecord(candidate);
        boolean currentOff = isOffRecord(current);
        if (candidateOff != currentOff) {
            return !candidateOff;
        }
        Long candidateId = candidate.getId();
        Long currentId = current.getId();
        if (candidateId != null && currentId != null) {
            return candidateId > currentId;
        }
        return candidateId != null;
    }

    private boolean isOffRecord(AttendanceRecord record)
    {
        if (record == null) {
            return false;
        }
        Long status = record.getStatus();
        Long type = record.getAttendanceType();
        return Long.valueOf(5L).equals(status)
                || Long.valueOf(6L).equals(status)
                || (Long.valueOf(0L).equals(status) && Long.valueOf(3L).equals(type));
    }

    private double evaluateActualDays(DaySummary summary)
    {
        if (summary == null) {
            return 0d;
        }
        double actual = 0d;
        AttendanceRecord[] segments = new AttendanceRecord[] {summary.clockInRecord, summary.clockOutRecord};
        for (AttendanceRecord segment : segments)
        {
            if (segment == null) {
                continue;
            }
            Long status = segment.getStatus() != null ? segment.getStatus() : 0L;
            switch (status.intValue())
            {
                case 0:
                    actual += 0.5d;
                    break;
                case 1:
                case 2:
                case 3:
                    actual += 0.5d;
                    break;
                case 6:
                    if (segment.getRemark() != null && segment.getRemark().contains("调休半天"))
                    {
                        actual += 0.5d;
                    }
                    break;
                case 4:
                case 5:
                default:
                    break;
            }
        }
        return normalizeHalf(actual);
    }

    private int countStatus(AttendanceRecord record, Long status)
    {
        if (record == null || status == null) {
            return 0;
        }
        return status.equals(record.getStatus()) ? 1 : 0;
    }

    private double normalizeHalf(double value)
    {
        return Math.round(value * 2d) / 2d;
    }

    private static class DaySummary
    {
        private AttendanceRecord clockInRecord;
        private AttendanceRecord clockOutRecord;
    }

    /** 将Drools计算结果保存到数据库 */
    private SalaryCalculation saveCalculationResult(SalaryCalculationFact fact, SysUser user)
    {
        // 查询是否已有该月记录
        SalaryCalculation existing = salaryCalculationMapper.selectByEmployeeAndMonth(
                buildEmployeeMonthQuery(fact.getEmployeeId(), fact.getMonth()));

        SalaryCalculation calc = (existing != null) ? existing : new SalaryCalculation();
        calc.setEmployeeId(fact.getEmployeeId());
        calc.setEmployeeName(fact.getEmployeeName());
        calc.setDeptName(user.getDept() != null ? user.getDept().getDeptName() : "");
        calc.setMonth(fact.getMonth());
        calc.setBaseSalary(fact.getBaseSalary());
        calc.setRequiredDays(fact.getRequiredDays());
        calc.setActualDays(fact.getActualDays());
        calc.setDailySalary(fact.getDailySalary());
        calc.setAttendanceSalary(fact.getAttendanceSalary());
        calc.setLateCount(fact.getLateCount());
        calc.setEarlyLeaveCount(fact.getEarlyLeaveCount());
        calc.setMissedPunchCount(fact.getMissedPunchCount());
        calc.setAbsentDays(fact.getAbsentDays());
        calc.setAttendanceDeduction(fact.getAttendanceDeduction());
        calc.setWorkdayOvertimeHours(fact.getWorkdayOvertimeHours());
        calc.setWeekendOvertimeHours(fact.getWeekendOvertimeHours());
        calc.setHolidayOvertimeHours(fact.getHolidayOvertimeHours());
        calc.setOvertimePay(fact.getOvertimePay());
        calc.setSocialInsurance(fact.getSocialInsurance());
        calc.setHousingFund(fact.getHousingFund());
        calc.setTaxableIncome(fact.getTaxableIncome());
        calc.setTax(fact.getTax());
        calc.setNetSalary(fact.getNetSalary());
        calc.setStatus("0");

        if (existing != null)
        {
            calc.setUpdateBy(SecurityUtils.getUsername());
            salaryCalculationMapper.updateSalaryCalculation(calc);
        }
        else
        {
            calc.setCreateBy(SecurityUtils.getUsername());
            salaryCalculationMapper.insertSalaryCalculation(calc);
        }
        return calc;
    }

    private SalaryCalculation buildEmployeeMonthQuery(Long employeeId, String month)
    {
        SalaryCalculation query = new SalaryCalculation();
        query.setEmployeeId(employeeId);
        query.setMonth(month);
        return query;
    }

    private boolean shouldUseImportedSummary(SalaryCalculation existingCalc, boolean hasImportedMonth)
    {
        if (existingCalc == null)
        {
            return false;
        }
        String remark = existingCalc.getRemark();
        if (remark != null && remark.contains(IMPORT_REMARK_MARKER))
        {
            return true;
        }
        return hasImportedMonth;
    }
}
