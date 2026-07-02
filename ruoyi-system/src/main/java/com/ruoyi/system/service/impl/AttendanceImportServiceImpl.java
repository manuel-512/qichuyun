package com.ruoyi.system.service.impl;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.kie.api.KieBase;
import org.kie.api.runtime.KieSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.domain.AttendanceImportLog;
import com.ruoyi.system.domain.salary.SalaryCalculation;
import com.ruoyi.system.domain.salary.SalaryCalculationFact;
import com.ruoyi.system.mapper.AttendanceImportLogMapper;
import com.ruoyi.system.mapper.SalaryCalculationMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IAttendanceImportService;

/**
 * 考勤表导入Service实现
 * 导入数据用于工资计算口径，不写入 attendance_record 明细表
 */
@Service
public class AttendanceImportServiceImpl implements IAttendanceImportService
{
    private static final Logger log = LoggerFactory.getLogger(AttendanceImportServiceImpl.class);
    private static final BigDecimal DEFAULT_BASE_SALARY = new BigDecimal("6600");
    private static final int DEFAULT_REQUIRED_DAYS = 24;
    private static final String IMPORT_REMARK_MARKER = "[ATTENDANCE_EXCEL_IMPORT]";

    @Autowired
    private SalaryCalculationMapper salaryCalculationMapper;

    @Autowired
    private AttendanceImportLogMapper importLogMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private KieBase kieBase;

    @Override
    public List<AttendanceImportLog> selectImportLogList(AttendanceImportLog log)
    {
        return importLogMapper.selectImportLogList(log);
    }

    @Override
    @Transactional
    public AttendanceImportLog importAttendanceExcel(InputStream is, String fileName, Long operatorId, String operatorName)
    {
        int successCount = 0;
        int failCount = 0;
        StringBuilder failDetail = new StringBuilder();
        String importMonth = "";

        try (Workbook workbook = WorkbookFactory.create(is))
        {
            Sheet sheet = workbook.getSheetAt(0);

            importMonth = parseMonthFromTitle(sheet.getRow(0));
            if (importMonth == null || importMonth.isEmpty())
            {
                throw new RuntimeException("未能从标题行解析年月，请确认第一行包含\"考勤月报表（YYYY年MM月）\"");
            }

            Map<String, SysUser> userCache = buildUserCache();
            int lastRow = sheet.getLastRowNum();

            for (int rowIdx = 3; rowIdx <= lastRow; rowIdx++)
            {
                Row row = sheet.getRow(rowIdx);
                if (row == null) continue;

                String empName = getCellStringValue(row.getCell(0));
                if (empName == null || empName.trim().isEmpty()) continue;
                empName = empName.trim();

                SysUser user = userCache.get(empName);
                if (user == null)
                {
                    if (isFooterRow(empName)) continue;
                    failCount++;
                    failDetail.append("第").append(rowIdx + 1).append("行：员工\"").append(empName).append("\"未找到；");
                    continue;
                }

                // 解析该员工本月考勤汇总数据
                EmployeeMonthSummary summary = parseMonthSummary(row, importMonth);

                // 写入或更新 salary_calculation
                upsertSalaryCalculation(user, importMonth, summary, operatorName);
                successCount++;
            }

            log.info("考勤导入完成：员工{}人成功，{}人失败", successCount, failCount);
        }
        catch (Exception e)
        {
            log.error("考勤Excel导入异常", e);
            failDetail.append("文件解析异常：").append(e.getMessage());
        }

        AttendanceImportLog importLog = new AttendanceImportLog();
        importLog.setFileName(fileName);
        importLog.setImportMonth(importMonth);
        importLog.setTotalCount(successCount + failCount);
        importLog.setSuccessCount(successCount);
        importLog.setFailCount(failCount);
        importLog.setFailDetail(failDetail.length() > 0 ? failDetail.toString() : null);
        importLog.setOperatorId(operatorId);
        importLog.setOperatorName(operatorName);
        importLogMapper.insertImportLog(importLog);

        return importLog;
    }

    /**
     * 将导入的考勤汇总写入或更新 salary_calculation 表
     * 并基于导入后的考勤数据重算工资字段，保证展示一致
     */
    private void upsertSalaryCalculation(SysUser user, String month, EmployeeMonthSummary summary, String operatorName)
    {
        SalaryCalculation query = new SalaryCalculation();
        query.setEmployeeId(user.getUserId());
        query.setMonth(month);
        SalaryCalculation existing = salaryCalculationMapper.selectByEmployeeAndMonth(query);

        BigDecimal actualDaysBD = new BigDecimal(String.valueOf(summary.actualDays));
        if (existing != null)
        {
            existing.setActualDays(actualDaysBD);
            existing.setLateCount(summary.lateCount);
            existing.setEarlyLeaveCount(summary.earlyLeaveCount);
            existing.setAbsentDays(summary.absentDays);
            existing.setMissedPunchCount(summary.missingCount);
            existing.setRemark(buildImportRemark(existing.getRemark()));
            recalculateSalaryFromImportedAttendance(existing);
            existing.setUpdateBy(operatorName);
            salaryCalculationMapper.updateSalaryCalculation(existing);
        }
        else
        {
            SalaryCalculation calc = new SalaryCalculation();
            calc.setEmployeeId(user.getUserId());
            calc.setEmployeeName(user.getNickName());
            calc.setDeptName(user.getDept() != null ? user.getDept().getDeptName() : "");
            calc.setMonth(month);
            calc.setActualDays(actualDaysBD);
            calc.setLateCount(summary.lateCount);
            calc.setEarlyLeaveCount(summary.earlyLeaveCount);
            calc.setAbsentDays(summary.absentDays);
            calc.setMissedPunchCount(summary.missingCount);
            calc.setBaseSalary(DEFAULT_BASE_SALARY);
            calc.setRequiredDays(DEFAULT_REQUIRED_DAYS);
            calc.setStatus("0");
            calc.setRemark(buildImportRemark(null));
            recalculateSalaryFromImportedAttendance(calc);
            calc.setCreateBy(operatorName);
            salaryCalculationMapper.insertSalaryCalculation(calc);
        }
    }

    private String buildImportRemark(String currentRemark)
    {
        if (currentRemark == null || currentRemark.trim().isEmpty())
        {
            return IMPORT_REMARK_MARKER;
        }
        if (currentRemark.contains(IMPORT_REMARK_MARKER))
        {
            return currentRemark;
        }
        return currentRemark + " " + IMPORT_REMARK_MARKER;
    }

    /**
     * 使用导入后的考勤汇总数据重算工资字段，避免“出勤已更新但工资仍旧值”
     */
    private void recalculateSalaryFromImportedAttendance(SalaryCalculation calc)
    {
        BigDecimal baseSalary = (calc.getBaseSalary() != null && calc.getBaseSalary().compareTo(BigDecimal.ZERO) > 0)
                ? calc.getBaseSalary() : DEFAULT_BASE_SALARY;
        int requiredDays = calc.getRequiredDays() > 0 ? calc.getRequiredDays() : DEFAULT_REQUIRED_DAYS;

        SalaryCalculationFact fact = new SalaryCalculationFact();
        fact.setEmployeeId(calc.getEmployeeId());
        fact.setEmployeeName(calc.getEmployeeName());
        fact.setMonth(calc.getMonth());
        fact.setBaseSalary(baseSalary);
        fact.setRequiredDays(requiredDays);
        fact.setActualDays(calc.getActualDays() != null ? calc.getActualDays() : BigDecimal.ZERO);
        fact.setLateCount(calc.getLateCount());
        fact.setEarlyLeaveCount(calc.getEarlyLeaveCount());
        fact.setMissedPunchCount(calc.getMissedPunchCount());
        fact.setAbsentDays(calc.getAbsentDays());
        fact.setWorkdayOvertimeHours(calc.getWorkdayOvertimeHours() != null ? calc.getWorkdayOvertimeHours() : BigDecimal.ZERO);
        fact.setWeekendOvertimeHours(calc.getWeekendOvertimeHours() != null ? calc.getWeekendOvertimeHours() : BigDecimal.ZERO);
        fact.setHolidayOvertimeHours(calc.getHolidayOvertimeHours() != null ? calc.getHolidayOvertimeHours() : BigDecimal.ZERO);
        fact.setSocialInsurance(calc.getSocialInsurance() != null ? calc.getSocialInsurance() : BigDecimal.ZERO);
        fact.setHousingFund(calc.getHousingFund() != null ? calc.getHousingFund() : BigDecimal.ZERO);

        KieSession session = kieBase.newKieSession();
        try
        {
            session.insert(fact);
            session.fireAllRules();
        }
        finally
        {
            session.dispose();
        }

        calc.setBaseSalary(baseSalary);
        calc.setRequiredDays(requiredDays);
        calc.setDailySalary(fact.getDailySalary());
        calc.setAttendanceSalary(fact.getAttendanceSalary());
        calc.setAttendanceDeduction(fact.getAttendanceDeduction());
        calc.setOvertimePay(fact.getOvertimePay());
        calc.setTaxableIncome(fact.getTaxableIncome());
        calc.setTax(fact.getTax());
        calc.setNetSalary(fact.getNetSalary());
    }

    /**
     * 解析一行员工的月度考勤汇总：出勤天数、迟到次数、早退次数、缺勤天数、缺卡次数
     */
    private EmployeeMonthSummary parseMonthSummary(Row row, String importMonth)
    {
        String[] parts = importMonth.split("-");
        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]);

        Calendar cal = Calendar.getInstance();
        cal.set(year, month - 1, 1);
        int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        EmployeeMonthSummary summary = new EmployeeMonthSummary();

        for (int day = 1; day <= maxDay; day++)
        {
            Cell cell = row.getCell(day);
            ParsedCell parsed = parseCell(cell);
            if (parsed.skip) continue;

            switch ((int) parsed.status)
            {
                case 0: // 正常出勤
                    summary.actualDays += parsed.recordCount >= 2 ? 1 : 0.5;
                    break;
                case 1: // 迟到
                    summary.actualDays += parsed.recordCount >= 2 ? 1 : 0.5;
                    summary.lateCount++;
                    break;
                case 2: // 早退
                    summary.actualDays += 0.5;
                    summary.earlyLeaveCount++;
                    break;
                case 3: // 缺卡
                    summary.actualDays += parsed.recordCount >= 2 ? 1 : 0.5;
                    summary.missingCount++;
                    break;
                case 4: // 缺勤
                    summary.absentDays++;
                    break;
                case 6: // 调休
                    if (parsed.recordCount >= 2) {
                        summary.actualDays += 1;
                    } else if (parsed.recordCount == 1) {
                        summary.actualDays += 0.5;
                    }
                    break;
                default:
                    break;
            }
        }

        // 若模板包含“实际出勤（天）”汇总列，优先采用汇总值（与月报展示口径严格一致）
        Double summaryActual = parseNumber(getCellStringValue(row.getCell(maxDay + 1)));
        if (summaryActual != null)
        {
            summary.actualDays = summaryActual;
        }
        return summary;
    }

    private static class EmployeeMonthSummary
    {
        double actualDays = 0;
        int lateCount = 0;
        int earlyLeaveCount = 0;
        int absentDays = 0;
        int missingCount = 0;
    }

    private String parseMonthFromTitle(Row titleRow)
    {
        if (titleRow == null) return "";
        String title = getCellStringValue(titleRow.getCell(0));
        if (title == null) return "";
        try
        {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{4})\\s*年\\s*(\\d{1,2})\\s*月").matcher(title);
            if (m.find())
            {
                int year = Integer.parseInt(m.group(1));
                int month = Integer.parseInt(m.group(2));
                return String.format("%d-%02d", year, month);
            }
        }
        catch (Exception e)
        {
            log.warn("解析标题行年月失败: {}", title);
        }
        return "";
    }

    private Map<String, SysUser> buildUserCache()
    {
        Map<String, SysUser> cache = new HashMap<>();
        List<SysUser> users = userMapper.selectUserList(new SysUser());
        for (SysUser user : users)
        {
            if (user.getNickName() != null)
            {
                cache.put(user.getNickName().trim(), user);
            }
            if (user.getUserName() != null)
            {
                cache.putIfAbsent(user.getUserName().trim(), user);
            }
        }
        return cache;
    }

    private ParsedCell parseCell(Cell cell)
    {
        if (cell == null) return ParsedCell.skip();

        DataFormatter formatter = new DataFormatter();
        String text = formatter.formatCellValue(cell).trim();
        Double number = parseNumber(text);

        CellStyle style = cell.getCellStyle();
        boolean hasFill = style != null && style.getFillPattern() != FillPatternType.NO_FILL;
        short fillColor = style != null ? style.getFillForegroundColor() : 0;
        boolean redFont = isRedFont(cell);

        if (text.isEmpty() || "/".equals(text))
        {
            // 调休全天（红字 + 无填充）按0天计，不应折算0.5天
            if (!hasFill && redFont) return ParsedCell.of(6L, 0);
            return ParsedCell.skip();
        }

        if (number != null && isZero(number))
        {
            if (hasFill && fillColor == IndexedColors.YELLOW.getIndex()) return ParsedCell.of(5L, 1);
            if (hasFill && fillColor == IndexedColors.LIGHT_BLUE.getIndex()) return ParsedCell.of(3L, 1);
            return ParsedCell.of(4L, 1);
        }

        if (number != null && (isHalf(number) || isOne(number)))
        {
            int recordCount = isOne(number) ? 2 : 1;
            if (!hasFill) return ParsedCell.of(6L, recordCount);
            if (fillColor == IndexedColors.LIGHT_ORANGE.getIndex()) return ParsedCell.of(6L, recordCount);
            if (fillColor == IndexedColors.CORAL.getIndex()) return ParsedCell.of(1L, recordCount);
            if (fillColor == IndexedColors.LIGHT_BLUE.getIndex()) return ParsedCell.of(3L, recordCount);
            if (fillColor == IndexedColors.ROSE.getIndex()) return ParsedCell.of(0L, recordCount);
            if (fillColor == IndexedColors.YELLOW.getIndex()) return ParsedCell.of(5L, 1);
            return ParsedCell.of(0L, recordCount);
        }

        return ParsedCell.skip();
    }

    private Double parseNumber(String text)
    {
        if (text == null || text.isEmpty()) return null;
        try { return Double.parseDouble(text); }
        catch (NumberFormatException ex) { return null; }
    }

    private boolean isZero(double v) { return Math.abs(v) < 0.000001d; }
    private boolean isHalf(double v) { return Math.abs(v - 0.5d) < 0.000001d; }
    private boolean isOne(double v) { return Math.abs(v - 1.0d) < 0.000001d; }

    private boolean isRedFont(Cell cell)
    {
        if (cell == null) return false;
        CellStyle style = cell.getCellStyle();
        if (style == null) return false;
        Font font = cell.getSheet().getWorkbook().getFontAt(style.getFontIndex());
        return font != null && font.getColor() == IndexedColors.RED.getIndex();
    }

    private boolean isFooterRow(String text)
    {
        if (text == null || text.trim().isEmpty()) return false;
        String v = text.trim();
        return v.startsWith("关于迟到规定") || v.startsWith("关于高温补贴规定")
                || v.startsWith("出温州市") || v.contains("全勤奖人员")
                || v.startsWith("备注：");
    }

    private String getCellStringValue(Cell cell)
    {
        if (cell == null) return null;
        return new DataFormatter().formatCellValue(cell);
    }

    private static final class ParsedCell
    {
        final boolean skip;
        final long status;
        final int recordCount;

        private ParsedCell(boolean skip, long status, int recordCount)
        {
            this.skip = skip;
            this.status = status;
            this.recordCount = recordCount;
        }

        static ParsedCell skip() { return new ParsedCell(true, 0L, 0); }
        static ParsedCell of(long status, int recordCount) { return new ParsedCell(false, status, recordCount); }
    }
}
