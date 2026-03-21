package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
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

    /** 默认底薪（后续由salary_config表配置） */
    private static final BigDecimal DEFAULT_BASE_SALARY = new BigDecimal("6600");

    /** 默认应出勤天数 */
    private static final int DEFAULT_REQUIRED_DAYS = 22;

    @Autowired
    private SalaryCalculationMapper salaryCalculationMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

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

        // 3. 统计考勤数据
        int actualDays = countActualDays(records);
        int lateCount = countByStatus(records, 1L);
        int earlyLeaveCount = countByStatus(records, 2L);
        int missedPunchCount = countMissedPunch(records);

        // 4. 构建Drools Fact
        SalaryCalculationFact fact = new SalaryCalculationFact();
        fact.setEmployeeId(employeeId);
        fact.setEmployeeName(user.getNickName());
        fact.setMonth(month);
        fact.setBaseSalary(DEFAULT_BASE_SALARY);
        fact.setRequiredDays(DEFAULT_REQUIRED_DAYS);
        fact.setActualDays(actualDays);
        fact.setLateCount(lateCount);
        fact.setEarlyLeaveCount(earlyLeaveCount);
        fact.setMissedPunchCount(missedPunchCount);
        // 加班小时数暂为0，后续由加班申请模块提供
        fact.setWorkdayOvertimeHours(BigDecimal.ZERO);
        fact.setWeekendOvertimeHours(BigDecimal.ZERO);
        fact.setHolidayOvertimeHours(BigDecimal.ZERO);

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
    private int countActualDays(List<AttendanceRecord> records)
    {
        Map<LocalDate, List<AttendanceRecord>> dayRecords = records.stream()
                .filter(r -> r.getClockTime() != null)
                .collect(Collectors.groupingBy(r -> r.getClockTime().toInstant()
                        .atZone(ZoneId.systemDefault()).toLocalDate()));

        double totalDays = 0;
        for (Map.Entry<LocalDate, List<AttendanceRecord>> entry : dayRecords.entrySet())
        {
            List<AttendanceRecord> dayRecs = entry.getValue();
            Long maxStatus = dayRecs.stream()
                    .map(r -> r.getStatus() != null ? r.getStatus() : 0L)
                    .max(Long::compareTo).orElse(0L);

            int recordCount = dayRecs.size();
            double dayValue = recordCount >= 2 ? 1.0 : 0.5;

            Long attendanceType = dayRecs.stream()
                    .filter(r -> r.getAttendanceType() != null)
                    .map(AttendanceRecord::getAttendanceType)
                    .findFirst().orElse(null);

            switch (maxStatus.intValue())
            {
                case 0: // 正常或带薪年假
                    totalDays += dayValue;
                    break;
                case 1: // 迟到
                    totalDays += dayValue;
                    break;
                case 2: // 早退
                    totalDays += 0.5;
                    break;
                case 3: // 缺卡
                    totalDays += dayValue;
                    break;
                case 4: // 缺勤
                    break;
                case 5: // 普通请假（不带薪）
                    break;
                case 6: // 调休
                    String remark = dayRecs.stream()
                            .filter(r -> r.getRemark() != null)
                            .map(AttendanceRecord::getRemark)
                            .findFirst().orElse("调休全天");
                    if ("调休半天".equals(remark))
                    {
                        totalDays += 0.5;
                    }
                    break;
                default:
                    totalDays += dayValue;
                    break;
            }
        }
        return (int) Math.round(totalDays);
    }

    /** 按状态统计次数 */
    private int countByStatus(List<AttendanceRecord> records, Long status)
    {
        return (int) records.stream()
                .filter(r -> status.equals(r.getStatus()))
                .count();
    }

    /** 统计缺卡次数：某天只有上班卡没有下班卡，或只有下班卡没有上班卡 */
    private int countMissedPunch(List<AttendanceRecord> records)
    {
        // 按日期分组
        Map<LocalDate, List<AttendanceRecord>> byDate = records.stream()
                .filter(r -> r.getClockTime() != null)
                .collect(Collectors.groupingBy(r ->
                        r.getClockTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate()));

        int missed = 0;
        for (Map.Entry<LocalDate, List<AttendanceRecord>> entry : byDate.entrySet())
        {
            List<AttendanceRecord> dayRecords = entry.getValue();
            boolean hasClockIn = dayRecords.stream().anyMatch(r -> r.getClockType() != null && r.getClockType() == 1L);
            boolean hasClockOut = dayRecords.stream().anyMatch(r -> r.getClockType() != null && r.getClockType() == 2L);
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

    /** 将Drools计算结果保存到数据库 */
    private SalaryCalculation saveCalculationResult(SalaryCalculationFact fact, SysUser user)
    {
        // 查询是否已有该月记录
        SalaryCalculation query = new SalaryCalculation();
        query.setEmployeeId(fact.getEmployeeId());
        query.setMonth(fact.getMonth());
        SalaryCalculation existing = salaryCalculationMapper.selectByEmployeeAndMonth(query);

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
}
