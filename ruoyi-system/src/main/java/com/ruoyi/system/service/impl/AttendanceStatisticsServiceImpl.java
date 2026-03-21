package com.ruoyi.system.service.impl;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.core.domain.entity.SysUser;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.RegionUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.service.IAttendanceStatisticsService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 考勤统计Service业务层处理
 *
 * @author 伊甸
 * @date 2026-02-21
 */
@Service
public class AttendanceStatisticsServiceImpl implements IAttendanceStatisticsService
{
    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private ISysUserService userService;

    /**
     * 查询个人考勤统计
     *
     * @param employeeId 员工ID
     * @param month 月份(格式: yyyy-MM)
     * @return 考勤统计数据
     */
    @Override
    public Map<String, Object> getPersonalStatistics(Long employeeId, String month)
    {
        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(employeeId);

        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);

        List<AttendanceRecord> monthRecords = filterByMonth(records, month);

        return calculateStatistics(monthRecords);
    }

    /**
     * 查询部门考勤统计
     *
     * @param deptId 部门ID
     * @param month 月份(格式: yyyy-MM)
     * @return 考勤统计数据列表
     */
    @Override
    public Map<String, Object> getDepartmentStatistics(Long deptId, String month)
    {
        AttendanceRecord query = new AttendanceRecord();
        query.setDeptId(deptId);

        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);

        List<AttendanceRecord> monthRecords = filterByMonth(records, month);

        Map<Long, List<AttendanceRecord>> groupedByEmployee = monthRecords.stream()
            .collect(Collectors.groupingBy(AttendanceRecord::getEmployeeId));

        List<Map<String, Object>> employeeStats = new ArrayList<>();
        for (Map.Entry<Long, List<AttendanceRecord>> entry : groupedByEmployee.entrySet()) {
            Map<String, Object> stats = calculateStatistics(entry.getValue());
            stats.put("employeeId", entry.getKey());
            if (!entry.getValue().isEmpty()) {
                stats.put("employeeName", entry.getValue().get(0).getEmployeeName());
            }
            employeeStats.add(stats);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("deptId", deptId);
        result.put("month", month);
        result.put("employeeStatistics", employeeStats);
        result.put("totalEmployees", employeeStats.size());

        return result;
    }

    /**
     * 查询全公司考勤统计
     *
     * @param month 月份(格式: yyyy-MM)
     * @return 考勤统计数据列表
     */
    @Override
    public Map<String, Object> getCompanyStatistics(String month)
    {
        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(new AttendanceRecord());

        List<AttendanceRecord> monthRecords = filterByMonth(records, month);

        Map<Long, List<AttendanceRecord>> groupedByEmployee = monthRecords.stream()
            .collect(Collectors.groupingBy(AttendanceRecord::getEmployeeId));

        SimpleDateFormat dayFormat = new SimpleDateFormat("yyyy-MM-dd");
        Set<String> globalAttendanceDays = new HashSet<>();
        List<Map<String, Object>> employeeStats = new ArrayList<>();
        for (Map.Entry<Long, List<AttendanceRecord>> entry : groupedByEmployee.entrySet()) {
            Map<String, Object> stats = calculateStatistics(entry.getValue());
            stats.put("employeeId", entry.getKey());
            if (!entry.getValue().isEmpty()) {
                stats.put("employeeName", entry.getValue().get(0).getEmployeeName());
                stats.put("deptName", entry.getValue().get(0).getDeptName());
            }
            employeeStats.add(stats);
            for (AttendanceRecord r : entry.getValue()) {
                Long rs = r.getStatus();
                if (r.getClockTime() != null && Long.valueOf(0L).equals(rs)) {
                    globalAttendanceDays.add(dayFormat.format(r.getClockTime()));
                }
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("month", month);
        result.put("employeeStatistics", employeeStats);
        result.put("totalEmployees", employeeStats.size());
        result.put("totalAttendanceDays", globalAttendanceDays.size());

        return result;
    }

    /**
     * 查询考勤异常统计
     *
     * @param month 月份(格式: yyyy-MM)
     * @return 考勤异常统计数据
     */
    @Override
    public Map<String, Object> getAbnormalStatistics(String month)
    {
        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(new AttendanceRecord());

        List<AttendanceRecord> monthRecords = filterByMonth(records, month);

        Map<Long, List<AttendanceRecord>> groupedByEmployee = monthRecords.stream()
            .collect(Collectors.groupingBy(AttendanceRecord::getEmployeeId));

        List<Map<String, Object>> abnormalStats = new ArrayList<>();
        for (Map.Entry<Long, List<AttendanceRecord>> entry : groupedByEmployee.entrySet()) {
            Map<String, Object> stats = calculateStatistics(entry.getValue());
            long lateCount = (Long) stats.get("lateCount");
            long absentCount = (Long) stats.get("absentCount");

            if (lateCount > 0 || absentCount > 0) {
                Map<String, Object> abnormal = new HashMap<>();
                abnormal.put("employeeId", entry.getKey());
                if (!entry.getValue().isEmpty()) {
                    abnormal.put("employeeName", entry.getValue().get(0).getEmployeeName());
                    abnormal.put("deptName", entry.getValue().get(0).getDeptName());
                }
                abnormal.put("lateCount", lateCount);
                abnormal.put("absentCount", absentCount);
                abnormalStats.add(abnormal);
            }
        }

        abnormalStats.sort((a, b) -> {
            long aTotal = (Long) a.get("lateCount") + (Long) a.get("absentCount");
            long bTotal = (Long) b.get("lateCount") + (Long) b.get("absentCount");
            return Long.compare(bTotal, aTotal);
        });

        Map<String, Object> result = new HashMap<>();
        result.put("month", month);
        result.put("abnormalStatistics", abnormalStats);
        result.put("totalAbnormalEmployees", abnormalStats.size());

        return result;
    }

    /**
     * 查询月度考勤汇总
     *
     * @param employeeId 员工ID
     * @param month 月份(格式: yyyy-MM)
     * @return 月度考勤汇总数据
     */
    @Override
    public Map<String, Object> getMonthlySummary(Long employeeId, String month)
    {
        return getPersonalStatistics(employeeId, month);
    }

    /**
     * 按月份过滤考勤记录
     */
    private List<AttendanceRecord> filterByMonth(List<AttendanceRecord> records, String month)
    {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM");
        return records.stream()
            .filter(r -> r.getClockTime() != null && sdf.format(r.getClockTime()).equals(month))
            .collect(Collectors.toList());
    }

    /**
     * 计算考勤统计数据
     */
    private Map<String, Object> calculateStatistics(List<AttendanceRecord> records)
    {
        Map<String, Object> stats = new HashMap<>();

        Set<String> attendanceDays = new HashSet<>();
        Set<String> leaveDaysSet = new HashSet<>();
        long lateCount = 0;
        long absentCount = 0;

        SimpleDateFormat dayFormat = new SimpleDateFormat("yyyy-MM-dd");

        for (AttendanceRecord record : records) {
            Long s = record.getStatus();
            Long attendanceType = record.getAttendanceType();

            if (record.getClockTime() != null && Long.valueOf(0L).equals(s) && !Long.valueOf(3L).equals(attendanceType)) {
                attendanceDays.add(dayFormat.format(record.getClockTime()));
            }

            // 统计请假天数：status=5(普通请假) 或 status=6(调休) 或 status=0且attendance_type=3(带薪年假)
            if (record.getClockTime() != null &&
                (Long.valueOf(5L).equals(s) || Long.valueOf(6L).equals(s) ||
                 (Long.valueOf(0L).equals(s) && Long.valueOf(3L).equals(attendanceType)))) {
                leaveDaysSet.add(dayFormat.format(record.getClockTime()));
            }

            if (s != null) {
                long sv = s;
                if (sv == 1L) {
                    lateCount++;
                } else if (s == 2L || s == 3L) {
                    absentCount++;
                } else if (s == 4L) {
                    absentCount++;
                }
            }
        }

        stats.put("attendanceDays", attendanceDays.size());
        stats.put("lateCount", lateCount);
        stats.put("absentCount", absentCount);
        stats.put("leaveDays", leaveDaysSet.size());
        stats.put("totalRecords", records.size());

        return stats;
    }

    @Override
    public byte[] exportMonthlyReport(Long deptId, String month)
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("考勤月报表");

            AttendanceRecord query = new AttendanceRecord();
            if (deptId != null) query.setDeptId(deptId);
            List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);
            List<AttendanceRecord> monthRecords = filterByMonth(records, month);

            Map<Long, List<AttendanceRecord>> groupedByEmployee = monthRecords.stream()
                .collect(Collectors.groupingBy(AttendanceRecord::getEmployeeId));

            SysUser currentUser = userService.selectUserById(com.ruoyi.common.utils.SecurityUtils.getUserId());
            String creatorName = currentUser != null && currentUser.getRealName() != null ? currentUser.getRealName() : "";

            createMonthlyReportSheet(workbook, sheet, groupedByEmployee, month, creatorName);

            workbook.write(out);
            return out.toByteArray();
        }
        catch (Exception e)
        {
            throw new RuntimeException("导出考勤月报表失败", e);
        }
    }

    @Override
    public byte[] exportAttendanceDetails(Long deptId, String month)
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("考勤明细");

            AttendanceRecord query = new AttendanceRecord();
            if (deptId != null) query.setDeptId(deptId);
            List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);
            List<AttendanceRecord> monthRecords = filterByMonth(records, month);

            createDetailsSheet(sheet, monthRecords);

            workbook.write(out);
            return out.toByteArray();
        }
        catch (Exception e)
        {
            throw new RuntimeException("导出考勤明细失败", e);
        }
    }

    @Override
    public byte[] exportAbnormalRecords(String month)
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("考勤异常");

            Map<String, Object> abnormalData = getAbnormalStatistics(month);
            List<Map<String, Object>> abnormalList = (List<Map<String, Object>>) abnormalData.get("abnormalStatistics");

            createAbnormalSheet(sheet, abnormalList);

            workbook.write(out);
            return out.toByteArray();
        }
        catch (Exception e)
        {
            throw new RuntimeException("导出考勤异常失败", e);
        }
    }

    private void createMonthlyReportSheet(Workbook workbook, Sheet sheet, Map<Long, List<AttendanceRecord>> groupedByEmployee, String month, String creatorName)
    {
        int daysInMonth = getDaysInMonth(month);
        String[] weekDayNames = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
        Calendar monthCal = Calendar.getInstance();
        try { monthCal.setTime(new SimpleDateFormat("yyyy-MM").parse(month)); } catch (Exception e) { return; }
        int year = monthCal.get(Calendar.YEAR);
        int monthNum = monthCal.get(Calendar.MONTH) + 1;

        // 汇总列起始位置和列数
        int sumCol = daysInMonth + 1;
        String[] sumHeaders = {"实际出勤（天）", "视为出勤（天）"};
        int totalCols = sumCol + sumHeaders.length;

        // === 创建样式 ===
        CellStyle[] styles = createReportStyles(workbook);
        CellStyle defaultStyle = styles[0];
        CellStyle restStyle = styles[1];
        CellStyle lateStyle = styles[2];
        CellStyle missingStyle = styles[3];
        CellStyle paidLeaveStyle = styles[4];
        CellStyle unpaidLeaveStyle = styles[5];
        CellStyle titleStyle = styles[6];
        CellStyle headerStyle = styles[7];
        CellStyle dayOffFullStyle = styles[8];
        CellStyle dayOffHalfStyle = styles[9];

        // === 第0行：标题 ===
        Row titleRow = sheet.createRow(0);
        titleRow.setHeightInPoints(30);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("考勤月报表（" + year + "年" + monthNum + "月）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, totalCols - 1));

        // === 第1行：日期编号表头 ===
        Row headerRow1 = sheet.createRow(1);
        Cell nameHeader = headerRow1.createCell(0);
        nameHeader.setCellValue("姓名");
        nameHeader.setCellStyle(headerStyle);
        for (int day = 1; day <= daysInMonth; day++) {
            Cell c = headerRow1.createCell(day);
            c.setCellValue(day);
            c.setCellStyle(headerStyle);
        }
        for (int i = 0; i < sumHeaders.length; i++) {
            Cell c = headerRow1.createCell(sumCol + i);
            c.setCellValue(sumHeaders[i]);
            c.setCellStyle(headerStyle);
        }

        // === 第2行：星期 ===
        Row headerRow2 = sheet.createRow(2);
        headerRow2.createCell(0).setCellStyle(headerStyle);
        sheet.addMergedRegion(new CellRangeAddress(1, 2, 0, 0)); // 合并姓名列
        for (int day = 1; day <= daysInMonth; day++) {
            Calendar dayCal = (Calendar) monthCal.clone();
            dayCal.set(Calendar.DAY_OF_MONTH, day);
            Cell c = headerRow2.createCell(day);
            c.setCellValue(weekDayNames[dayCal.get(Calendar.DAY_OF_WEEK) - 1]);
            c.setCellStyle(headerStyle);
        }
        for (int i = 0; i < sumHeaders.length; i++) {
            headerRow2.createCell(sumCol + i).setCellStyle(headerStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 2, sumCol + i, sumCol + i));
        }

        // === 数据行 ===
        List<String> perfectAttendanceList = new ArrayList<>();
        int rowNum = 3;
        for (Map.Entry<Long, List<AttendanceRecord>> entry : groupedByEmployee.entrySet()) {
            List<AttendanceRecord> empRecords = entry.getValue();
            String empName = empRecords.isEmpty() ? "" : empRecords.get(0).getEmployeeName();

            Row row = sheet.createRow(rowNum++);
            if (rowNum - 1 == 17) { row.setHeightInPoints(97); } // 第18行（索引17）设置行高为97
            Cell nameCell = row.createCell(0);
            nameCell.setCellValue(empName != null ? empName : "");
            nameCell.setCellStyle(defaultStyle);
            Map<Integer, Long> dayStatusMap = new HashMap<>();
            Map<Integer, Long> dayAttendanceTypeMap = new HashMap<>();
            Map<Integer, Integer> dayRecordCount = new HashMap<>();
            Map<Integer, String> dayRemarkMap = new HashMap<>();
            for (AttendanceRecord record : empRecords) {
                if (record.getClockTime() != null) {
                    Calendar cal = Calendar.getInstance();
                    cal.setTime(record.getClockTime());
                    int day = cal.get(Calendar.DAY_OF_MONTH);
                    dayRecordCount.merge(day, 1, Integer::sum);
                    Long cur = record.getStatus() != null ? record.getStatus() : 0L;
                    Long prev = dayStatusMap.get(day);
                    if (prev == null || cur > prev) {
                        dayStatusMap.put(day, cur);
                        dayAttendanceTypeMap.put(day, record.getAttendanceType());
                    }
                    if (cur == 6L && record.getRemark() != null) {
                        dayRemarkMap.put(day, record.getRemark());
                    }
                }
            }

            double actualDays = 0;
            double deemedDays = 0;
            int lateDays = 0;
            int missingDays = 0;
            int paidLeaveDays = 0;
            int unpaidLeaveDays = 0;
            int absentDaysCnt = 0;

            for (int day = 1; day <= daysInMonth; day++) {
                Cell cell = row.createCell(day);
                Long status = dayStatusMap.get(day);
                if (status == null) {
                    cell.setCellValue("/");
                    cell.setCellStyle(restStyle);
                    continue;
                }
                int cnt = dayRecordCount.getOrDefault(day, 0);
                double val = cnt >= 2 ? 1.0 : 0.5;
                Long attendanceType = dayAttendanceTypeMap.get(day);
                switch (status.intValue()) {
                    case 0: // 正常或带薪年假
                        if (attendanceType != null && attendanceType == 3L) {
                            // 带薪年假（系统标记）
                            cell.setCellValue(val); cell.setCellStyle(paidLeaveStyle);
                            actualDays += val; deemedDays += val; paidLeaveDays++;
                        } else {
                            // 正常出勤
                            cell.setCellValue(val); cell.setCellStyle(defaultStyle);
                            actualDays += val; deemedDays += val;
                        }
                        break;
                    case 1: // 迟到
                        cell.setCellValue(val); cell.setCellStyle(lateStyle);
                        actualDays += val; deemedDays += val; lateDays++; break;
                    case 2: // 早退
                        cell.setCellValue(0.5); cell.setCellStyle(lateStyle);
                        actualDays += 0.5; deemedDays += 0.5; break;
                    case 3: // 缺卡
                        cell.setCellValue(val); cell.setCellStyle(missingStyle);
                        actualDays += val; deemedDays += val; missingDays++; break;
                    case 4: // 缺勤
                        cell.setCellValue(0); cell.setCellStyle(defaultStyle);
                        absentDaysCnt++; break;
                    case 5: // 普通请假（不带薪）
                        cell.setCellValue(0); cell.setCellStyle(unpaidLeaveStyle);
                        unpaidLeaveDays++; break;
                    case 6: // 调休
                        String dayRemark = dayRemarkMap.getOrDefault(day, "调休全天");
                        if ("调休半天".equals(dayRemark)) {
                            cell.setCellValue(0.5); cell.setCellStyle(dayOffHalfStyle);
                            actualDays += 0.5; deemedDays += 0.5;
                        } else {
                            cell.setCellValue("/"); cell.setCellStyle(dayOffFullStyle);
                        }
                        break;
                    default:
                        cell.setCellValue(val); cell.setCellStyle(defaultStyle);
                        actualDays += val; deemedDays += val; break;
                }
            }

            // 汇总列（只保留实际出勤和视为出勤）
            double[] sumVals = {actualDays, deemedDays};
            for (int i = 0; i < sumVals.length; i++) {
                Cell c = row.createCell(sumCol + i);
                c.setCellValue(sumVals[i]);
                c.setCellStyle(defaultStyle);
            }

            // 判断是否符合全勤奖条件：出勤≥24天 && 无异常记录
            boolean hasAbnormal = (lateDays > 0 || missingDays > 0 || absentDaysCnt > 0 || unpaidLeaveDays > 0);
            if (actualDays >= 24 && !hasAbnormal && empName != null && !empName.isEmpty()) {
                perfectAttendanceList.add(empName);
            }
        }

        // === 备注区域（1行包含所有内容） ===
        Font blueFont = workbook.createFont();
        blueFont.setFontName("宋体");
        blueFont.setFontHeightInPoints((short) 11);
        blueFont.setColor(IndexedColors.BLUE.getIndex());
        blueFont.setBold(true);

        Font redFont = workbook.createFont();
        redFont.setFontName("宋体");
        redFont.setFontHeightInPoints((short) 11);
        redFont.setColor(IndexedColors.RED.getIndex());
        redFont.setBold(true);

        CellStyle remarkStyle = workbook.createCellStyle();
        remarkStyle.setAlignment(HorizontalAlignment.LEFT);
        remarkStyle.setVerticalAlignment(VerticalAlignment.TOP);
        remarkStyle.setWrapText(true);
        remarkStyle.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        remarkStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // 计算实际出勤天数
        int workDays = 0;
        for (int day = 1; day <= daysInMonth; day++) {
            Calendar dayCal = (Calendar) monthCal.clone();
            dayCal.set(Calendar.DAY_OF_MONTH, day);
            int dayOfWeek = dayCal.get(Calendar.DAY_OF_WEEK);
            if (dayOfWeek != Calendar.SATURDAY && dayOfWeek != Calendar.SUNDAY) {
                workDays++;
            }
        }

        // 拼接所有备注内容到一行（使用换行符分行）
        String perfectNames = perfectAttendanceList.isEmpty() ? "无" : String.join("、", perfectAttendanceList);
        StringBuilder remarkText = new StringBuilder();
        remarkText.append("备注：");
        remarkText.append("本月实际排班：出勤天数").append(workDays).append("天。\n");
        remarkText.append("关于全勤奖规定：自然月内无迟到早退，请假缺勤，旷工现象，考勤优秀，奖励全勤奖100元。\n");
        remarkText.append("关于迟到规定：在规定上班时间内，迟到按每分钟扣除1元处理，以此类推，迟到扣除总金额不超出工资20%。若员工忘记打上班卡或下班卡，经核实，每月可有3次申请补卡机会。（如有特殊情况，需提前报备批准）\n");
        remarkText.append("关于高温补贴规定：6月起室外工作者300元/人，室内工作者200元/人。\n");
        remarkText.append("出温州市及丽水市以外的出差人员进行另行餐补80元/天。\n");
        remarkText.append("1.全勤奖人员：").append(perfectNames);

        Row remarkRow = sheet.createRow(rowNum++);
        remarkRow.setHeightInPoints(97);
        Cell remarkCell = remarkRow.createCell(0);

        org.apache.poi.xssf.usermodel.XSSFRichTextString richText = new org.apache.poi.xssf.usermodel.XSSFRichTextString(remarkText.toString());
        int pos = 0;
        richText.applyFont(pos, pos + 3, redFont); // "备注："
        pos += 3;
        int blueStart = pos;
        pos = remarkText.indexOf("1.全勤奖人员：");
        richText.applyFont(blueStart, pos, blueFont); // 所有规定内容
        richText.applyFont(pos, remarkText.length(), redFont); // "1.全勤奖人员：" + 名单

        remarkCell.setCellValue(richText);
        remarkCell.setCellStyle(remarkStyle);
        CellRangeAddress remarkRegion = new CellRangeAddress(rowNum - 1, rowNum - 1, 0, totalCols - 1);
        sheet.addMergedRegion(remarkRegion);
        RegionUtil.setBorderTop(BorderStyle.THIN, remarkRegion, sheet);
        RegionUtil.setBorderBottom(BorderStyle.THIN, remarkRegion, sheet);
        RegionUtil.setBorderLeft(BorderStyle.THIN, remarkRegion, sheet);
        RegionUtil.setBorderRight(BorderStyle.THIN, remarkRegion, sheet);

        // === 签名行 ===
        rowNum++;
        Row signRow = sheet.createRow(rowNum);
        signRow.createCell(1).setCellValue("制表：" + creatorName);
        signRow.createCell(14).setCellValue("审核：");

        // === 列宽 ===
        sheet.setColumnWidth(0, 12 * 256);
        for (int i = 1; i <= daysInMonth; i++) { sheet.setColumnWidth(i, 5 * 256); }
        for (int i = 0; i < sumHeaders.length; i++) { sheet.setColumnWidth(sumCol + i, 10 * 256); }
    }

    private void createDetailsSheet(Sheet sheet, List<AttendanceRecord> records)
    {
        Row headerRow = sheet.createRow(0);
        String[] headers = {"姓名", "工号", "部门", "打卡时间", "打卡类型", "状态"};
        for (int i = 0; i < headers.length; i++) {
            headerRow.createCell(i).setCellValue(headers[i]);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        int rowNum = 1;
        for (AttendanceRecord record : records) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(record.getEmployeeName());
            row.createCell(1).setCellValue(record.getEmployeeId().toString());
            row.createCell(2).setCellValue(record.getDeptName());
            row.createCell(3).setCellValue(record.getClockTime() != null ? sdf.format(record.getClockTime()) : "");
            row.createCell(4).setCellValue(record.getClockType() == 1L ? "上班" : "下班");
            row.createCell(5).setCellValue(getStatusText(record.getStatus()));
        }
    }

    private void createAbnormalSheet(Sheet sheet, List<Map<String, Object>> abnormalList)
    {
        Row headerRow = sheet.createRow(0);
        String[] headers = {"姓名", "部门", "迟到次数", "缺卡次数", "异常总数"};
        for (int i = 0; i < headers.length; i++) {
            headerRow.createCell(i).setCellValue(headers[i]);
        }

        int rowNum = 1;
        for (Map<String, Object> abnormal : abnormalList) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue((String) abnormal.get("employeeName"));
            row.createCell(1).setCellValue((String) abnormal.get("deptName"));
            Long lateCount = (Long) abnormal.get("lateCount");
            Long absentCount = (Long) abnormal.get("absentCount");
            row.createCell(2).setCellValue(lateCount);
            row.createCell(3).setCellValue(absentCount);
            row.createCell(4).setCellValue(lateCount + absentCount);
        }
    }

    /**
     * 创建月报表所需的样式数组
     * [0]=默认, [1]=休息日, [2]=迟到, [3]=缺卡, [4]=请假, [5]=标题, [6]=表头
     */
    private CellStyle[] createReportStyles(Workbook workbook)
    {
        Font defaultFont = workbook.createFont();
        defaultFont.setFontName("宋体");
        defaultFont.setFontHeightInPoints((short) 10);

        Font redFont = workbook.createFont();
        redFont.setFontName("宋体");
        redFont.setFontHeightInPoints((short) 10);
        redFont.setColor(IndexedColors.RED.getIndex());

        Font titleFont = workbook.createFont();
        titleFont.setFontName("宋体");
        titleFont.setFontHeightInPoints((short) 14);
        titleFont.setBold(true);

        Font headerFont = workbook.createFont();
        headerFont.setFontName("宋体");
        headerFont.setFontHeightInPoints((short) 10);
        headerFont.setBold(true);

        // [0] 默认样式（浅绿底色）
        CellStyle defaultStyle = workbook.createCellStyle();
        defaultStyle.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        defaultStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        defaultStyle.setFont(defaultFont);
        defaultStyle.setAlignment(HorizontalAlignment.CENTER);
        defaultStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(defaultStyle);

        // [1] 休息日（红色字体）
        CellStyle restStyle = workbook.createCellStyle();
        restStyle.cloneStyleFrom(defaultStyle);
        restStyle.setFont(redFont);

        // [2] 迟到/早退（红色填充，黑色字体）
        CellStyle lateStyle = workbook.createCellStyle();
        lateStyle.cloneStyleFrom(defaultStyle);
        lateStyle.setFillForegroundColor(IndexedColors.CORAL.getIndex());
        lateStyle.setFont(defaultFont);

        // [3] 缺卡（黄色填充）
        CellStyle missingStyle = workbook.createCellStyle();
        missingStyle.cloneStyleFrom(defaultStyle);
        missingStyle.setFillForegroundColor(IndexedColors.YELLOW.getIndex());

        // [4] 带薪年假（橘色填充）
        CellStyle paidLeaveStyle = workbook.createCellStyle();
        paidLeaveStyle.cloneStyleFrom(defaultStyle);
        paidLeaveStyle.setFillForegroundColor(IndexedColors.LIGHT_ORANGE.getIndex());

        // [5] 普通请假（粉色填充）
        CellStyle unpaidLeaveStyle = workbook.createCellStyle();
        unpaidLeaveStyle.cloneStyleFrom(defaultStyle);
        unpaidLeaveStyle.setFillForegroundColor(IndexedColors.ROSE.getIndex());

        // [6] 标题样式
        CellStyle titleStyle = workbook.createCellStyle();
        titleStyle.setFont(titleFont);
        titleStyle.setAlignment(HorizontalAlignment.CENTER);
        titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        // [6] 表头样式
        CellStyle headerStyle = workbook.createCellStyle();
        headerStyle.cloneStyleFrom(defaultStyle);
        headerStyle.setFont(headerFont);

        // [7] 调休全天（红色字体/无填充）
        CellStyle dayOffFullStyle = workbook.createCellStyle();
        dayOffFullStyle.setFont(redFont);
        dayOffFullStyle.setAlignment(HorizontalAlignment.CENTER);
        dayOffFullStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(dayOffFullStyle);

        // [8] 调休半天（黑色字体/无填充）
        CellStyle dayOffHalfStyle = workbook.createCellStyle();
        dayOffHalfStyle.setFont(defaultFont);
        dayOffHalfStyle.setAlignment(HorizontalAlignment.CENTER);
        dayOffHalfStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(dayOffHalfStyle);

        return new CellStyle[]{defaultStyle, restStyle, lateStyle, missingStyle, paidLeaveStyle, unpaidLeaveStyle, titleStyle, headerStyle, dayOffFullStyle, dayOffHalfStyle};
    }

    private void setBorders(CellStyle style)
    {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    private CellStyle createColorStyle(Workbook workbook, IndexedColors color)
    {
        CellStyle style = workbook.createCellStyle();
        style.setFillForegroundColor(color.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private int getDaysInMonth(String month)
    {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM");
            Calendar cal = Calendar.getInstance();
            cal.setTime(sdf.parse(month));
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        } catch (Exception e) {
            return 31;
        }
    }

    private String getStatusText(Long status)
    {
        if (status == null) return "";
        if (status == 0L) return "正常";
        if (status == 1L) return "迟到";
        if (status == 2L) return "早退";
        if (status == 3L) return "缺卡";
        if (status == 4L) return "缺勤";
        if (status == 5L) return "请假";
        if (status == 6L) return "调休";
        return "";
    }
}
