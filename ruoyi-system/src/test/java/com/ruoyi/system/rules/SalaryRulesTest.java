package com.ruoyi.system.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kie.api.KieBase;
import org.kie.api.KieServices;
import org.kie.api.builder.KieBuilder;
import org.kie.api.builder.KieFileSystem;
import org.kie.api.builder.Message;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import com.ruoyi.system.domain.salary.SalaryCalculationFact;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 工资计算规则单元测试
 */
public class SalaryRulesTest
{
    private static KieBase kieBase;

    @BeforeAll
    static void initDrools()
    {
        KieServices ks = KieServices.Factory.get();
        KieFileSystem kfs = ks.newKieFileSystem();
        kfs.write(ks.getResources()
                .newClassPathResource("rules/salary/salary-rules.drl"));
        KieBuilder kb = ks.newKieBuilder(kfs).buildAll();
        if (kb.getResults().hasMessages(Message.Level.ERROR))
        {
            fail("规则编译失败: " + kb.getResults().getMessages());
        }
        KieContainer kc = ks.newKieContainer(ks.getRepository().getDefaultReleaseId());
        kieBase = kc.getKieBase();
    }

    /** 执行规则并返回Fact */
    private SalaryCalculationFact fireRules(SalaryCalculationFact fact)
    {
        KieSession session = kieBase.newKieSession();
        session.insert(fact);
        session.fireAllRules();
        session.dispose();
        return fact;
    }

    /** 创建基础Fact：底薪6600，应出勤22天，实际出勤22天 */
    private SalaryCalculationFact baseFact()
    {
        SalaryCalculationFact fact = new SalaryCalculationFact();
        fact.setEmployeeId(1L);
        fact.setEmployeeName("测试员工");
        fact.setMonth("2026-02");
        fact.setBaseSalary(new BigDecimal("6600"));
        fact.setRequiredDays(22);
        fact.setActualDays(new BigDecimal("22"));
        return fact;
    }

    // ========== 1. 日薪计算测试 ==========

    @Test
    void testDailySalary()
    {
        SalaryCalculationFact fact = baseFact();
        fireRules(fact);
        // 6600 / 22 = 300
        assertEquals(new BigDecimal("300.00"), fact.getDailySalary());
    }

    // ========== 2. 考勤工资测试 ==========

    @Test
    void testAttendanceSalary_fullAttendance()
    {
        SalaryCalculationFact fact = baseFact();
        fireRules(fact);
        // 300 × 22 = 6600
        assertEquals(new BigDecimal("6600.00"), fact.getAttendanceSalary());
    }

    @Test
    void testAttendanceSalary_partialAttendance()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setActualDays(new BigDecimal("20"));
        fireRules(fact);
        // 300 × 20 = 6000
        assertEquals(new BigDecimal("6000.00"), fact.getAttendanceSalary());
    }

    // ========== 3. 迟到扣款测试 ==========

    @Test
    void testLateDeduction()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setLateCount(3);
        fireRules(fact);
        // 迟到3次 × 50 = 150
        assertEquals(0, new BigDecimal("150").compareTo(fact.getAttendanceDeduction()));
    }

    // ========== 4. 缺卡扣款测试 ==========

    @Test
    void testMissedPunchDeduction()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setMissedPunchCount(2);
        fireRules(fact);
        // 缺卡2次 × 100 = 200
        assertEquals(0, new BigDecimal("200").compareTo(fact.getAttendanceDeduction()));
    }

    // ========== 5. 混合扣款测试 ==========

    @Test
    void testCombinedDeduction()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setLateCount(2);          // 2×50 = 100
        fact.setEarlyLeaveCount(1);    // 1×50 = 50
        fact.setMissedPunchCount(1);   // 1×100 = 100
        fireRules(fact);
        // 总扣款 = 100 + 50 + 100 = 250
        assertEquals(0, new BigDecimal("250").compareTo(fact.getAttendanceDeduction()));
    }

    // ========== 6. 加班工资测试 ==========

    @Test
    void testWorkdayOvertime()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setWorkdayOvertimeHours(new BigDecimal("4"));
        fireRules(fact);
        // 时薪 = 300/8 = 37.5, 工作日1.5倍: 37.5 × 1.5 × 4 = 225
        assertEquals(new BigDecimal("225.00"), fact.getOvertimePay());
    }

    @Test
    void testWeekendOvertime()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setWeekendOvertimeHours(new BigDecimal("8"));
        fireRules(fact);
        // 时薪 = 37.5, 周末2倍: 37.5 × 2.0 × 8 = 600
        assertEquals(new BigDecimal("600.00"), fact.getOvertimePay());
    }

    @Test
    void testHolidayOvertime()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setHolidayOvertimeHours(new BigDecimal("8"));
        fireRules(fact);
        // 时薪 = 37.5, 法定节假日3倍: 37.5 × 3.0 × 8 = 900
        assertEquals(new BigDecimal("900.00"), fact.getOvertimePay());
    }

    @Test
    void testMixedOvertime()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setWorkdayOvertimeHours(new BigDecimal("2"));   // 37.5×1.5×2 = 112.50
        fact.setWeekendOvertimeHours(new BigDecimal("4"));   // 37.5×2.0×4 = 300.00
        fact.setHolidayOvertimeHours(new BigDecimal("8"));   // 37.5×3.0×8 = 900.00
        fireRules(fact);
        // 总加班费 = 112.50 + 300.00 + 900.00 = 1312.50
        assertEquals(new BigDecimal("1312.50"), fact.getOvertimePay());
    }

    // ========== 7. 最终工资综合测试 ==========

    @Test
    void testFinalSalary_fullAttendance_noOvertime()
    {
        SalaryCalculationFact fact = baseFact();
        fireRules(fact);
        // 全勤无加班无扣款: 实发 = 考勤工资6600 - 社保0 - 公积金0 - 个税
        // 应税 = 6600 - 5000 = 1600, 个税3%档: 1600×0.03 = 48
        // 实发 = 6600 - 48 = 6552
        assertEquals(new BigDecimal("48.00"), fact.getTax());
        assertEquals(new BigDecimal("6552.00"), fact.getNetSalary());
    }

    @Test
    void testFinalSalary_comprehensive()
    {
        SalaryCalculationFact fact = baseFact();
        fact.setActualDays(new BigDecimal("20"));              // 考勤工资 = 300×20 = 6000
        fact.setLateCount(2);                                  // 扣款 2×50 = 100
        fact.setMissedPunchCount(1);                           // 扣款 1×100 = 100
        fact.setWorkdayOvertimeHours(new BigDecimal("4"));     // 加班 37.5×1.5×4 = 225
        fact.setWeekendOvertimeHours(new BigDecimal("8"));     // 加班 37.5×2.0×8 = 600
        fireRules(fact);

        assertEquals(new BigDecimal("300.00"), fact.getDailySalary());
        assertEquals(new BigDecimal("6000.00"), fact.getAttendanceSalary());
        assertEquals(0, new BigDecimal("200").compareTo(fact.getAttendanceDeduction()));
        assertEquals(new BigDecimal("825.00"), fact.getOvertimePay());
        // 应税 = 6000 - 200 + 825 - 5000 = 1625, 个税3%: 1625×0.03 = 48.75
        assertEquals(new BigDecimal("48.75"), fact.getTax());
        // 实发 = 6000 - 200 + 825 - 48.75 = 6576.25
        assertEquals(new BigDecimal("6576.25"), fact.getNetSalary());
    }
}
