package com.ruoyi.system.service.impl;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.SecurityUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.RegionUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.AttendanceLocationRisk;
import com.ruoyi.system.domain.AttendanceRecordAudit;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.mapper.AttendanceLocationRiskMapper;
import com.ruoyi.system.mapper.AttendanceRecordAuditMapper;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.dto.MonthlyReportAuditDTO;
import com.ruoyi.system.domain.dto.MonthlyReportDayDetailDTO;
import com.ruoyi.system.domain.dto.MonthlyReportDaySegmentDTO;
import com.ruoyi.system.domain.dto.MonthlyReportEditRequest;
import com.ruoyi.system.domain.dto.MonthlyReportSegmentEditDTO;
import com.ruoyi.system.service.IAttendanceParticipantService;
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
    private AttendanceConfigMapper attendanceConfigMapper;

    @Autowired
    private AttendanceRecordAuditMapper attendanceRecordAuditMapper;

    @Autowired
    private AttendanceLocationRiskMapper attendanceLocationRiskMapper;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private IAttendanceParticipantService attendanceParticipantService;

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
        if (!attendanceParticipantService.isAttendanceParticipant(employeeId)) {
            return calculateStatistics(Collections.emptyList());
        }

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
     * 查询全公司单日考勤统计
     *
     * @param date 日期(格式: yyyy-MM-dd)
     * @return 单日考勤统计数据
     */
    @Override
    public Map<String, Object> getCompanyDailyStatistics(String date)
    {
        LocalDate targetDate;
        try {
            targetDate = LocalDate.parse(date);
        } catch (Exception e) {
            throw new ServiceException("日期格式不正确，应为yyyy-MM-dd");
        }

        AttendanceRecord query = new AttendanceRecord();
        query.setBeginClockTime(date);
        query.setEndClockTime(date);
        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);

        Map<Long, List<AttendanceRecord>> groupedByEmployee = records.stream()
            .filter(record -> record.getEmployeeId() != null)
            .collect(Collectors.groupingBy(AttendanceRecord::getEmployeeId));

        SysUser userQuery = new SysUser();
        userQuery.setStatus("0");
        List<SysUser> users = userService.selectUserList(userQuery);
        users = attendanceParticipantService.filterAttendanceParticipants(users);

        List<Map<String, Object>> employeeStats = new ArrayList<>();
        int normalCount = 0;
        int lateCount = 0;
        int abnormalCount = 0;
        int leaveCount = 0;
        int dayoffCount = 0;
        int makeupCount = 0;
        int noRecordCount = 0;
        int restCount = 0;

        for (SysUser user : users) {
            if (user == null || user.getUserId() == null) {
                continue;
            }
            Map<String, Object> employee = buildDailyEmployeeStatistics(
                user,
                groupedByEmployee.getOrDefault(user.getUserId(), Collections.emptyList()),
                targetDate
            );
            employeeStats.add(employee);

            String status = String.valueOf(employee.get("status"));
            switch (status) {
                case "normal":
                    normalCount++;
                    break;
                case "makeup":
                    makeupCount++;
                    break;
                case "late":
                    lateCount++;
                    abnormalCount++;
                    break;
                case "early":
                case "missing":
                case "absent":
                    abnormalCount++;
                    break;
                case "paidLeave":
                case "unpaidLeave":
                    leaveCount++;
                    break;
                case "dayoff":
                case "dayoffHalf":
                case "legalPaidHoliday":
                    dayoffCount++;
                    break;
                case "noRecord":
                    noRecordCount++;
                    abnormalCount++;
                    break;
                case "rest":
                    restCount++;
                    break;
                default:
                    break;
            }
        }

        employeeStats.sort((left, right) -> {
            String leftStatus = String.valueOf(left.get("status"));
            String rightStatus = String.valueOf(right.get("status"));
            int statusCompare = Integer.compare(getDailyStatusPriority(leftStatus), getDailyStatusPriority(rightStatus));
            if (statusCompare != 0) {
                return statusCompare;
            }

            String leftDept = String.valueOf(left.getOrDefault("deptName", ""));
            String rightDept = String.valueOf(right.getOrDefault("deptName", ""));
            int deptCompare = leftDept.compareTo(rightDept);
            if (deptCompare != 0) {
                return deptCompare;
            }

            String leftName = String.valueOf(left.getOrDefault("employeeName", ""));
            String rightName = String.valueOf(right.getOrDefault("employeeName", ""));
            return leftName.compareTo(rightName);
        });

        Map<String, Object> result = new HashMap<>();
        result.put("date", date);
        result.put("employeeStatistics", employeeStats);
        result.put("totalEmployees", employeeStats.size());
        result.put("normalCount", normalCount);
        result.put("makeupCount", makeupCount);
        result.put("lateCount", lateCount);
        result.put("abnormalCount", abnormalCount);
        result.put("leaveCount", leaveCount);
        result.put("dayoffCount", dayoffCount);
        result.put("noRecordCount", noRecordCount);
        result.put("restCount", restCount);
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
        Map<Long, List<AttendanceLocationRisk>> locationRisksByEmployee = selectLocationRisksByMonth(month, null).stream()
            .filter(risk -> risk.getEmployeeId() != null)
            .collect(Collectors.groupingBy(AttendanceLocationRisk::getEmployeeId));

        List<Map<String, Object>> abnormalStats = new ArrayList<>();
        Set<Long> employeeIds = new LinkedHashSet<>();
        employeeIds.addAll(groupedByEmployee.keySet());
        employeeIds.addAll(locationRisksByEmployee.keySet());
        for (Long employeeId : employeeIds) {
            List<AttendanceRecord> employeeRecords = groupedByEmployee.getOrDefault(employeeId, Collections.emptyList());
            List<AttendanceLocationRisk> employeeRisks = locationRisksByEmployee.getOrDefault(employeeId, Collections.emptyList());
            Map<String, Object> stats = calculateStatistics(employeeRecords);
            long lateCount = (Long) stats.get("lateCount");
            long absentCount = (Long) stats.get("absentCount");
            long locationRiskCount = employeeRisks.size();

            if (lateCount > 0 || absentCount > 0 || locationRiskCount > 0) {
                Map<String, Object> abnormal = new HashMap<>();
                abnormal.put("employeeId", employeeId);
                abnormal.put("employeeName", resolveMonthlyEmployeeName(employeeId, employeeRecords, employeeRisks));
                abnormal.put("deptName", resolveMonthlyDeptName(employeeId, employeeRecords, employeeRisks));
                abnormal.put("lateCount", lateCount);
                abnormal.put("absentCount", absentCount);
                abnormal.put("locationRiskCount", locationRiskCount);
                abnormalStats.add(abnormal);
            }
        }

        abnormalStats.sort((a, b) -> {
            long aTotal = (Long) a.get("lateCount") + (Long) a.get("absentCount") + (Long) a.get("locationRiskCount");
            long bTotal = (Long) b.get("lateCount") + (Long) b.get("absentCount") + (Long) b.get("locationRiskCount");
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
     * 查询考勤月报表数据
     *
     * @param deptId 部门ID(可选)
     * @param month 月份(格式: yyyy-MM)
     * @return 月报表数据
     */
    @Override
    public Map<String, Object> getMonthlyReport(Long deptId, String month)
    {
        AttendanceRecord query = new AttendanceRecord();
        if (deptId != null) {
            query.setDeptId(deptId);
        }

        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);
        List<AttendanceRecord> monthRecords = filterByMonth(records, month);

        Map<Long, List<AttendanceRecord>> groupedByEmployee = monthRecords.stream()
            .collect(Collectors.groupingBy(AttendanceRecord::getEmployeeId));
        Map<Long, List<AttendanceLocationRisk>> risksByEmployee = selectLocationRisksByMonth(month, deptId).stream()
            .filter(risk -> risk.getEmployeeId() != null)
            .collect(Collectors.groupingBy(AttendanceLocationRisk::getEmployeeId));

        int daysInMonth = getDaysInMonth(month);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<Long, List<AttendanceRecord>> entry : groupedByEmployee.entrySet()) {
            rows.add(buildMonthlyReportRow(entry.getKey(), entry.getValue(), daysInMonth, risksByEmployee.get(entry.getKey())));
        }
        for (Map.Entry<Long, List<AttendanceLocationRisk>> entry : risksByEmployee.entrySet()) {
            if (groupedByEmployee.containsKey(entry.getKey())) {
                continue;
            }
            rows.add(buildMonthlyReportRow(entry.getKey(), Collections.emptyList(), daysInMonth, entry.getValue()));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("month", month);
        result.put("daysInMonth", daysInMonth);
        result.put("rows", rows);
        result.put("totalEmployees", rows.size());
        return result;
    }

    @Override
    public Map<String, Object> getMonthlyReportRow(Long employeeId, String month)
    {
        if (employeeId == null || month == null || month.trim().isEmpty()) {
            throw new ServiceException("员工和月份不能为空");
        }

        YearMonth ym;
        try {
            ym = YearMonth.parse(month);
        } catch (Exception e) {
            throw new ServiceException("月份格式不正确");
        }

        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(employeeId);
        query.setBeginClockTime(ym.atDay(1).toString());
        query.setEndClockTime(ym.atEndOfMonth().toString());
        List<AttendanceRecord> monthRecords = attendanceRecordMapper.selectAttendanceRecordList(query);
        return buildMonthlyReportRow(employeeId, monthRecords, ym.lengthOfMonth(),
            selectLocationRisksByEmployeeAndDateRange(employeeId, ym.atDay(1).toString(), ym.atEndOfMonth().toString()));
    }

    /**
     * 查询月报单日详情
     */
    @Override
    public MonthlyReportDayDetailDTO getMonthlyReportDayDetail(Long employeeId, String date)
    {
        if (!attendanceParticipantService.isAttendanceParticipant(employeeId)) {
            throw new ServiceException("总经理不参与考勤统计");
        }

        MonthlyReportDayDetailDTO detail = new MonthlyReportDayDetailDTO();
        detail.setEmployeeId(employeeId);
        detail.setDate(date);

        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(employeeId);
        query.setBeginClockTime(date);
        query.setEndClockTime(date);
        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);

        Map<Long, AttendanceRecord> recordMap = records.stream()
            .filter(r -> r.getClockType() != null)
            .collect(Collectors.toMap(AttendanceRecord::getClockType, r -> r, (a, b) -> {
                if (a.getClockTime() == null) return b;
                if (b.getClockTime() == null) return a;
                return b.getClockTime().after(a.getClockTime()) ? b : a;
            }));

        String employeeName = "";
        String deptName = "";
        if (!records.isEmpty()) {
            AttendanceRecord sample = records.get(0);
            employeeName = sample.getEmployeeName() != null ? sample.getEmployeeName() : "";
            deptName = sample.getDeptName() != null ? sample.getDeptName() : "";
        } else {
            SysUser user = userService.selectUserById(employeeId);
            if (user != null) {
                employeeName = resolveEmployeeName(user);
                if (user.getDept() != null) {
                    deptName = user.getDept().getDeptName();
                }
            }
        }
        detail.setEmployeeName(employeeName);
        detail.setDeptName(deptName);

        List<MonthlyReportDaySegmentDTO> segments = new ArrayList<>();
        segments.add(buildDaySegment(recordMap.get(1L), 1L));
        segments.add(buildDaySegment(recordMap.get(2L), 2L));
        detail.setSegments(segments);

        List<AttendanceRecordAudit> audits = attendanceRecordAuditMapper.selectAttendanceRecordAuditList(employeeId, date);
        List<MonthlyReportAuditDTO> auditDTOs = new ArrayList<>();
        for (AttendanceRecordAudit audit : audits) {
            MonthlyReportAuditDTO dto = new MonthlyReportAuditDTO();
            dto.setOperatorName(audit.getOperatorName());
            dto.setOperateTime(formatDateTime(audit.getOperateTime()));
            dto.setSummary(buildAuditSummary(audit));
            auditDTOs.add(dto);
        }
        detail.setAudits(auditDTOs);
        detail.setLocationRisks(selectLocationRisksByEmployeeAndDateRange(employeeId, date, date));

        return detail;
    }

    /**
     * 编辑月报单日数据
     */
    @Override
    public Map<String, Object> editMonthlyReport(MonthlyReportEditRequest request)
    {
        if (request == null || request.getEmployeeId() == null || request.getDate() == null) {
            throw new ServiceException("编辑参数不能为空");
        }
        if (!attendanceParticipantService.isAttendanceParticipant(request.getEmployeeId())) {
            throw new ServiceException("总经理不参与考勤统计");
        }
        List<MonthlyReportSegmentEditDTO> segments = request.getSegments();
        if (segments == null || segments.isEmpty()) {
            throw new ServiceException("请至少编辑一个考勤段");
        }

        LocalDate recordDate;
        try {
            recordDate = LocalDate.parse(request.getDate());
        } catch (Exception e) {
            throw new ServiceException("日期格式不正确");
        }

        Long operatorId = SecurityUtils.getUserId();
        String operatorName = resolveOperatorName();

        for (MonthlyReportSegmentEditDTO segment : segments) {
            if (segment == null || !Boolean.TRUE.equals(segment.getEnabled())) {
                continue;
            }
            normalizeSegment(segment);

            AttendanceRecord existing = attendanceRecordMapper.selectRecordByEmployeeDateAndClockType(
                request.getEmployeeId(), segment.getClockType(), request.getDate());

            if (existing != null) {
                AttendanceRecord before = copyRecordSnapshot(existing);
                existing.setStatus(segment.getStatus());
                existing.setAttendanceType(segment.getAttendanceType());
                existing.setRemark(segment.getRemark());
                existing.setUpdateTime(DateUtils.getNowDate());
                attendanceRecordMapper.updateAttendanceRecord(existing);
                insertAudit(before, existing, recordDate, operatorId, operatorName);
            } else {
                AttendanceRecord created = buildNewRecord(request.getEmployeeId(), segment, recordDate);
                attendanceRecordMapper.insertAttendanceRecord(created);
                insertAudit(null, created, recordDate, operatorId, operatorName);
            }
        }

        YearMonth ym = YearMonth.from(recordDate);
        String month = ym.toString();
        int daysInMonth = ym.lengthOfMonth();

        AttendanceRecord monthQuery = new AttendanceRecord();
        monthQuery.setEmployeeId(request.getEmployeeId());
        monthQuery.setBeginClockTime(ym.atDay(1).toString());
        monthQuery.setEndClockTime(ym.atEndOfMonth().toString());
        List<AttendanceRecord> monthRecords = attendanceRecordMapper.selectAttendanceRecordList(monthQuery);

        Map<String, Object> result = new HashMap<>();
        result.put("month", month);
        result.put("daysInMonth", daysInMonth);
        result.put("row", buildMonthlyReportRow(request.getEmployeeId(), monthRecords, daysInMonth,
            selectLocationRisksByEmployeeAndDateRange(request.getEmployeeId(), ym.atDay(1).toString(), ym.atEndOfMonth().toString())));
        result.put("companyStats", getCompanyStatistics(month));
        result.put("abnormalStats", getAbnormalStatistics(month));
        return result;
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

    private Map<String, Object> buildDailyEmployeeStatistics(SysUser user,
                                                             List<AttendanceRecord> records,
                                                             LocalDate targetDate)
    {
        List<AttendanceRecord> safeRecords = records == null ? Collections.emptyList() : records;
        Map<Integer, DaySummary> daySummaryMap = buildDaySummaryMap(safeRecords);
        DaySummary summary = daySummaryMap.get(targetDate.getDayOfMonth());

        String employeeName = resolveEmployeeName(user);
        String deptName = user != null && user.getDept() != null && user.getDept().getDeptName() != null
            ? user.getDept().getDeptName()
            : "";

        if (!safeRecords.isEmpty()) {
            AttendanceRecord sample = safeRecords.get(0);
            if ((employeeName == null || employeeName.isEmpty()) && sample.getEmployeeName() != null) {
                employeeName = sample.getEmployeeName();
            }
            if ((deptName == null || deptName.isEmpty()) && sample.getDeptName() != null) {
                deptName = sample.getDeptName();
            }
        }

        if (summary == null || (summary.clockInRecord == null && summary.clockOutRecord == null)) {
            return buildEmptyDailyEmployeeStatistics(user != null ? user.getUserId() : null, employeeName, deptName);
        }

        DayCellData dayData = evaluateDayCell(summary);
        String status = dayData.status;

        AttendanceRecord clockInRecord = summary.clockInRecord;
        AttendanceRecord clockOutRecord = summary.clockOutRecord;

        Map<String, Object> row = new HashMap<>();
        row.put("employeeId", user != null ? user.getUserId() : null);
        row.put("employeeName", employeeName == null || employeeName.isEmpty() ? "\u672A\u547D\u540D\u5458\u5DE5" : employeeName);
        row.put("deptName", deptName == null || deptName.isEmpty() ? "\u672A\u5206\u914D\u90E8\u95E8" : deptName);
        row.put("status", status);
        row.put("statusText", getDailyStatusText(status));
        row.put("clockInTime", formatClockTime(clockInRecord != null ? clockInRecord.getClockTime() : null));
        row.put("clockOutTime", formatClockTime(clockOutRecord != null ? clockOutRecord.getClockTime() : null));
        row.put("actualDays", normalizeHalf(dayData.actualDays));
        row.put("deemedDays", normalizeHalf(dayData.deemedDays));
        row.put("lateCount", dayData.lateSegments);
        row.put("absentCount", dayData.earlySegments + dayData.missingSegments + dayData.absentSegments);
        row.put("makeupCount", dayData.makeupSegments);
        row.put("leaveDays", resolveDailyLeaveDays(status, dayData));
        row.put("totalRecords", safeRecords.size());
        return row;
    }

    private Map<String, Object> buildEmptyDailyEmployeeStatistics(Long employeeId,
                                                                  String employeeName,
                                                                  String deptName)
    {
        Map<String, Object> row = new HashMap<>();
        String status = "noRecord";
        row.put("employeeId", employeeId);
        row.put("employeeName", (employeeName == null || employeeName.isEmpty()) ? "\u672A\u547D\u540D\u5458\u5DE5" : employeeName);
        row.put("deptName", (deptName == null || deptName.isEmpty()) ? "\u672A\u5206\u914D\u90E8\u95E8" : deptName);
        row.put("status", status);
        row.put("statusText", getDailyStatusText(status));
        row.put("clockInTime", "");
        row.put("clockOutTime", "");
        row.put("actualDays", 0d);
        row.put("deemedDays", 0d);
        row.put("lateCount", 0);
        row.put("absentCount", 0);
        row.put("leaveDays", 0d);
        row.put("totalRecords", 0);
        return row;
    }

    /**
     *  计算考勤统计数据
     */
    private Map<String, Object> calculateStatistics(List<AttendanceRecord> records)
    {
        Map<String, Object> stats = new HashMap<>();

        Map<Integer, DaySummary> daySummaryMap = buildDaySummaryMap(records);
        long attendanceDays = 0;
        long leaveDays = 0;
        long lateCount = 0;
        long absentCount = 0;
        long makeupCount = 0;

        for (DaySummary summary : daySummaryMap.values()) {
            DayCellData dayData = evaluateDayCell(summary);
            if (dayData.actualDays > 0) {
                attendanceDays++;
            }
            if (dayData.leaveDay) {
                leaveDays++;
            }
            lateCount += dayData.lateSegments;
            absentCount += dayData.earlySegments + dayData.missingSegments + dayData.absentSegments;
            makeupCount += dayData.makeupSegments;
        }

        stats.put("attendanceDays", attendanceDays);
        stats.put("lateCount", lateCount);
        stats.put("absentCount", absentCount);
        stats.put("makeupCount", makeupCount);
        stats.put("leaveDays", leaveDays);
        stats.put("totalRecords", records.size());

        return stats;
    }

    private Map<String, Object> buildMonthlyReportRow(Long employeeId, List<AttendanceRecord> empRecords, int daysInMonth)
    {
        return buildMonthlyReportRow(employeeId, empRecords, daysInMonth, null);
    }

    private Map<String, Object> buildMonthlyReportRow(Long employeeId,
                                                      List<AttendanceRecord> empRecords,
                                                      int daysInMonth,
                                                      List<AttendanceLocationRisk> locationRisks)
    {
        Map<Integer, DaySummary> daySummaryMap = buildDaySummaryMap(empRecords);
        Map<Integer, List<AttendanceLocationRisk>> risksByDay = groupLocationRisksByDay(locationRisks);

        double actualDays = 0;
        double deemedDays = 0;
        int lateCount = 0;
        int earlyLeaveCount = 0;
        int missedPunchCount = 0;
        int absentDays = 0;
        int makeupCount = 0;
        int locationRiskCount = 0;
        List<Map<String, Object>> dayCells = new ArrayList<>(daysInMonth);

        for (int day = 1; day <= daysInMonth; day++) {
            Map<String, Object> cell = new HashMap<>();
            List<AttendanceLocationRisk> dayRisks = risksByDay.getOrDefault(day, Collections.emptyList());
            enrichDayCellWithLocationRisks(cell, dayRisks);
            locationRiskCount += dayRisks.size();
            DayCellData dayData = evaluateDayCell(daySummaryMap.get(day));
            if (dayData.restDay) {
                cell.put("value", "/");
                cell.put("status", "rest");
                dayCells.add(cell);
                continue;
            }
            if (dayData.displaySlash) {
                cell.put("value", "/");
            } else {
                cell.put("value", dayData.displayValue);
            }
            cell.put("status", dayData.status);
            cell.put("statusText", getDailyStatusText(dayData.status));
            actualDays += dayData.actualDays;
            deemedDays += dayData.deemedDays;
            lateCount += dayData.lateSegments;
            earlyLeaveCount += dayData.earlySegments;
            missedPunchCount += dayData.missingSegments;
            absentDays += dayData.absentSegments;
            makeupCount += dayData.makeupSegments;
            dayCells.add(cell);
        }

        Map<String, Object> row = new HashMap<>();
        row.put("employeeId", employeeId);
        row.put("employeeName", resolveMonthlyEmployeeName(employeeId, empRecords, locationRisks));
        row.put("deptName", resolveMonthlyDeptName(employeeId, empRecords, locationRisks));
        row.put("days", dayCells);
        row.put("actualDays", normalizeHalf(actualDays));
        row.put("deemedDays", normalizeHalf(deemedDays));
        row.put("lateCount", lateCount);
        row.put("earlyLeaveCount", earlyLeaveCount);
        row.put("missedPunchCount", missedPunchCount);
        row.put("absentDays", absentDays);
        row.put("makeupCount", makeupCount);
        row.put("locationRiskCount", locationRiskCount);
        return row;
    }

    private List<AttendanceLocationRisk> selectLocationRisksByMonth(String month, Long deptId)
    {
        YearMonth ym;
        try {
            ym = YearMonth.parse(month);
        } catch (Exception e) {
            throw new ServiceException("月份格式不正确");
        }
        AttendanceLocationRisk query = new AttendanceLocationRisk();
        query.setBeginClockTime(ym.atDay(1).toString());
        query.setEndClockTime(ym.atEndOfMonth().toString());
        query.setDeptId(deptId);
        return attendanceLocationRiskMapper.selectAttendanceLocationRiskList(query);
    }

    private List<AttendanceLocationRisk> selectLocationRisksByEmployeeAndDateRange(Long employeeId, String beginDate, String endDate)
    {
        AttendanceLocationRisk query = new AttendanceLocationRisk();
        query.setEmployeeId(employeeId);
        query.setBeginClockTime(beginDate);
        query.setEndClockTime(endDate);
        return attendanceLocationRiskMapper.selectAttendanceLocationRiskList(query);
    }

    private Map<Integer, List<AttendanceLocationRisk>> groupLocationRisksByDay(List<AttendanceLocationRisk> risks)
    {
        Map<Integer, List<AttendanceLocationRisk>> result = new HashMap<>();
        if (risks == null) {
            return result;
        }
        for (AttendanceLocationRisk risk : risks) {
            if (risk == null || risk.getClockTime() == null) {
                continue;
            }
            Calendar cal = Calendar.getInstance();
            cal.setTime(risk.getClockTime());
            result.computeIfAbsent(cal.get(Calendar.DAY_OF_MONTH), key -> new ArrayList<>()).add(risk);
        }
        return result;
    }

    private void enrichDayCellWithLocationRisks(Map<String, Object> cell, List<AttendanceLocationRisk> risks)
    {
        int count = risks == null ? 0 : risks.size();
        cell.put("locationRiskCount", count);
        if (count <= 0) {
            cell.put("locationRiskBlocked", false);
            return;
        }
        boolean blocked = risks.stream().anyMatch(risk -> "block".equalsIgnoreCase(risk.getDecision()));
        cell.put("locationRiskBlocked", blocked);
        cell.put("locationRiskLevel", risks.stream()
            .map(AttendanceLocationRisk::getRiskLevel)
            .filter(Objects::nonNull)
            .max(Comparator.comparingInt(this::riskLevelRank))
            .orElse(""));
    }

    private int riskLevelRank(String level)
    {
        if ("high".equals(level)) {
            return 3;
        }
        if ("medium".equals(level)) {
            return 2;
        }
        if ("low".equals(level)) {
            return 1;
        }
        return 0;
    }

    private String resolveMonthlyEmployeeName(Long employeeId,
                                              List<AttendanceRecord> records,
                                              List<AttendanceLocationRisk> risks)
    {
        if (records != null && !records.isEmpty() && records.get(0).getEmployeeName() != null) {
            return records.get(0).getEmployeeName();
        }
        if (risks != null && !risks.isEmpty() && risks.get(0).getEmployeeName() != null) {
            return risks.get(0).getEmployeeName();
        }
        SysUser user = userService.selectUserById(employeeId);
        return resolveEmployeeName(user);
    }

    private String resolveMonthlyDeptName(Long employeeId,
                                          List<AttendanceRecord> records,
                                          List<AttendanceLocationRisk> risks)
    {
        if (records != null && !records.isEmpty() && records.get(0).getDeptName() != null) {
            return records.get(0).getDeptName();
        }
        if (risks != null && !risks.isEmpty() && risks.get(0).getDeptName() != null) {
            return risks.get(0).getDeptName();
        }
        SysUser user = userService.selectUserById(employeeId);
        return user != null && user.getDept() != null ? user.getDept().getDeptName() : "";
    }

    private Map<Integer, DaySummary> buildDaySummaryMap(List<AttendanceRecord> records)
    {
        Map<Integer, DaySummary> daySummaryMap = new HashMap<>();
        if (records == null) {
            return daySummaryMap;
        }
        for (AttendanceRecord record : records) {
            if (record == null || record.getClockTime() == null || record.getClockType() == null) {
                continue;
            }
            Calendar cal = Calendar.getInstance();
            cal.setTime(record.getClockTime());
            int day = cal.get(Calendar.DAY_OF_MONTH);
            DaySummary summary = daySummaryMap.computeIfAbsent(day, k -> new DaySummary());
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

    private DayCellData evaluateDayCell(DaySummary summary)
    {
        DayCellData data = new DayCellData();
        if (summary == null || (summary.clockInRecord == null && summary.clockOutRecord == null)) {
            data.restDay = true;
            data.displaySlash = true;
            data.status = "rest";
            return data;
        }

        AttendanceRecord[] segments = new AttendanceRecord[] {summary.clockInRecord, summary.clockOutRecord};
        int segmentCount = 0;
        int normalSegments = 0;
        int paidLeaveSegments = 0;
        int legalPaidHolidaySegments = 0;
        int dayOffFullSegments = 0;
        int dayOffHalfSegments = 0;
        int unpaidLeaveSegments = 0;
        int makeupSegments = 0;

        for (AttendanceRecord segment : segments) {
            if (segment == null) {
                continue;
            }
            segmentCount++;
            Long status = segment.getStatus() != null ? segment.getStatus() : 0L;
            Long attendanceType = segment.getAttendanceType();
            switch (status.intValue()) {
                case 0:
                    if (Long.valueOf(3L).equals(attendanceType)) {
                        paidLeaveSegments++;
                        data.leaveDay = true;
                    } else {
                        normalSegments++;
                        if (Boolean.TRUE.equals(segment.getMakeupCorrected())) {
                            makeupSegments++;
                            data.makeupSegments++;
                        }
                    }
                    data.actualDays += 0.5d;
                    data.deemedDays += 0.5d;
                    break;
                case 1:
                    data.lateSegments++;
                    data.actualDays += 0.5d;
                    data.deemedDays += 0.5d;
                    break;
                case 2:
                    data.earlySegments++;
                    data.actualDays += 0.5d;
                    data.deemedDays += 0.5d;
                    break;
                case 3:
                    data.missingSegments++;
                    data.actualDays += 0.5d;
                    data.deemedDays += 0.5d;
                    break;
                case 4:
                    data.absentSegments++;
                    break;
                case 5:
                    unpaidLeaveSegments++;
                    data.leaveDay = true;
                    break;
                case 6:
                    data.leaveDay = true;
                    if (isLegalPaidHolidayRecord(segment)) {
                        legalPaidHolidaySegments++;
                        data.actualDays += 0.5d;
                        data.deemedDays += 0.5d;
                    } else if (isHalfDayOff(segment)) {
                        dayOffHalfSegments++;
                        data.actualDays += 0.5d;
                        data.deemedDays += 0.5d;
                    } else {
                        dayOffFullSegments++;
                    }
                    break;
                default:
                    normalSegments++;
                    data.actualDays += 0.5d;
                    data.deemedDays += 0.5d;
                    break;
            }
        }

        data.actualDays = normalizeHalf(data.actualDays);
        data.deemedDays = normalizeHalf(data.deemedDays);
        data.displayValue = data.actualDays;

        if (segmentCount > 0 && dayOffFullSegments == segmentCount && data.actualDays == 0d) {
            data.displaySlash = true;
            data.status = "dayoff";
            return data;
        }
        if (data.absentSegments > 0 && data.actualDays == 0d) {
            data.status = "absent";
            data.displayValue = 0d;
            return data;
        }
        if (unpaidLeaveSegments > 0 && data.actualDays == 0d) {
            data.status = "unpaidLeave";
            data.displayValue = 0d;
            return data;
        }
        if (data.missingSegments > 0) {
            data.status = "missing";
            data.displayValue = normalizeHalf(Math.max(data.actualDays, 0.5d));
            return data;
        }
        if (data.lateSegments > 0) {
            data.status = "late";
            data.displayValue = normalizeHalf(Math.max(data.actualDays, 0.5d));
            return data;
        }
        if (data.earlySegments > 0) {
            data.status = "early";
            data.displayValue = normalizeHalf(Math.max(data.actualDays, 0.5d));
            return data;
        }
        if (legalPaidHolidaySegments > 0) {
            data.status = "legalPaidHoliday";
            data.displayValue = normalizeHalf(Math.max(data.actualDays, 0.5d));
            return data;
        }
        if (dayOffHalfSegments > 0 || (dayOffFullSegments > 0 && data.actualDays > 0d)) {
            data.status = "dayoffHalf";
            data.displayValue = normalizeHalf(Math.max(data.actualDays, 0.5d));
            return data;
        }
        if (paidLeaveSegments > 0 && normalSegments == 0) {
            data.status = "paidLeave";
            data.displayValue = normalizeHalf(Math.max(data.actualDays, 0.5d));
            return data;
        }
        if (unpaidLeaveSegments > 0) {
            data.status = "unpaidLeave";
            data.displayValue = normalizeHalf(data.actualDays);
            return data;
        }
        if (makeupSegments > 0) {
            data.status = "makeup";
            data.displayValue = normalizeHalf(Math.max(data.actualDays, 0.5d));
            return data;
        }
        data.status = "normal";
        data.displayValue = normalizeHalf(Math.max(data.actualDays, 0.5d));
        return data;
    }

    private boolean isHalfDayOff(AttendanceRecord record)
    {
        return record != null
            && record.getRemark() != null
            && record.getRemark().contains("\u8C03\u4F11\u534A\u5929");
    }

    private boolean isLegalPaidHolidayRecord(AttendanceRecord record)
    {
        return record != null
            && (Integer.valueOf(2).equals(record.getQuotaType())
                || (record.getRemark() != null && record.getRemark().contains("\u6CD5\u5B9A\u5E26\u85AA\u5047\u671F")));
    }

    private boolean isPaidAnnualLeaveRecord(AttendanceRecord record)
    {
        Long status = record != null && record.getStatus() != null ? record.getStatus() : 0L;
        return record != null && Long.valueOf(0L).equals(status) && Long.valueOf(3L).equals(record.getAttendanceType());
    }

    private double countPaidAnnualLeaveDays(Map<Integer, DaySummary> daySummaryMap, int daysInMonth)
    {
        if (daySummaryMap == null || daySummaryMap.isEmpty()) {
            return 0d;
        }
        double days = 0d;
        for (int day = 1; day <= daysInMonth; day++) {
            DaySummary summary = daySummaryMap.get(day);
            if (summary == null) {
                continue;
            }
            if (isPaidAnnualLeaveRecord(summary.clockInRecord)) {
                days += 0.5d;
            }
            if (isPaidAnnualLeaveRecord(summary.clockOutRecord)) {
                days += 0.5d;
            }
        }
        return normalizeHalf(days);
    }

    private double normalizeHalf(double value)
    {
        return Math.round(value * 2d) / 2d;
    }

    private String formatDayText(double value)
    {
        double normalized = normalizeHalf(value);
        if (Math.abs(normalized - Math.rint(normalized)) < 0.000001d) {
            return String.valueOf((long) Math.rint(normalized));
        }
        return String.valueOf(normalized);
    }

    private double resolveDailyLeaveDays(String status, DayCellData dayData)
    {
        if (dayData == null || !dayData.leaveDay) {
            return 0d;
        }
        if ("dayoffHalf".equals(status)) {
            return 0.5d;
        }
        if ("legalPaidHoliday".equals(status)) {
            return dayData.actualDays > 0d ? dayData.actualDays : 1d;
        }
        if ("dayoff".equals(status) || "paidLeave".equals(status) || "unpaidLeave".equals(status)) {
            return dayData.actualDays > 0d ? 0.5d : 1d;
        }
        return 0d;
    }

    private String getDailyStatusText(String status)
    {
        if (status == null || status.isEmpty()) {
            return "\u672A\u77E5";
        }
        switch (status) {
            case "normal":
                return "\u6B63\u5E38";
            case "makeup":
                return "\u8865\u5361";
            case "late":
                return "\u8FDF\u5230";
            case "early":
                return "\u65E9\u9000";
            case "missing":
                return "\u7F3A\u5361";
            case "absent":
                return "\u7F3A\u52E4";
            case "paidLeave":
                return "\u5E26\u85AA\u5047";
            case "unpaidLeave":
                return "\u8BF7\u5047";
            case "legalPaidHoliday":
                return "\u6CD5\u5B9A\u5E26\u85AA\u5047\u671F";
            case "dayoff":
                return "\u8C03\u4F11";
            case "dayoffHalf":
                return "\u8C03\u4F11\u534A\u5929";
            case "rest":
                return "\u4F11\u606F\u65E5";
            case "noRecord":
                return "\u65E0\u6253\u5361\u8BB0\u5F55";
            default:
                return "\u672A\u77E5";
        }
    }

    private int getDailyStatusPriority(String status)
    {
        if (status == null || status.isEmpty()) {
            return 99;
        }
        switch (status) {
            case "absent":
                return 0;
            case "noRecord":
                return 1;
            case "missing":
                return 2;
            case "early":
                return 3;
            case "late":
                return 4;
            case "unpaidLeave":
                return 5;
            case "dayoff":
                return 6;
            case "dayoffHalf":
                return 7;
            case "legalPaidHoliday":
                return 8;
            case "paidLeave":
                return 9;
            case "normal":
                return 10;
            case "rest":
                return 11;
            default:
                return 99;
        }
    }

    private String formatClockTime(Date date)
    {
        return date == null ? "" : new SimpleDateFormat("HH:mm:ss").format(date);
    }

    private static class DaySummary
    {
        private AttendanceRecord clockInRecord;
        private AttendanceRecord clockOutRecord;
    }

    private static class DayCellData
    {
        private boolean restDay;
        private boolean displaySlash;
        private boolean leaveDay;
        private String status;
        private double displayValue;
        private double actualDays;
        private double deemedDays;
        private int lateSegments;
        private int earlySegments;
        private int missingSegments;
        private int absentSegments;
        private int makeupSegments;
    }

    private MonthlyReportDaySegmentDTO buildDaySegment(AttendanceRecord record, Long clockType)
    {
        MonthlyReportDaySegmentDTO segment = new MonthlyReportDaySegmentDTO();
        segment.setClockType(clockType);
        if (record != null) {
            segment.setRecordId(record.getId());
            segment.setStatus(record.getStatus());
            segment.setAttendanceType(record.getAttendanceType());
            segment.setDisplayStatus(record.getDisplayStatus());
            segment.setDisplayStatusText(record.getDisplayStatusText());
            segment.setMakeupCorrected(record.getMakeupCorrected());
            segment.setRemark(record.getRemark());
            segment.setClockTime(record.getClockTime() != null
                ? DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, record.getClockTime())
                : "");
            segment.setExists(true);
        } else {
            segment.setStatus(0L);
            segment.setAttendanceType(1L);
            segment.setDisplayStatus("");
            segment.setDisplayStatusText("");
            segment.setMakeupCorrected(false);
            segment.setRemark("");
            segment.setClockTime("");
            segment.setExists(false);
        }
        return segment;
    }

    private void normalizeSegment(MonthlyReportSegmentEditDTO segment)
    {
        if (segment.getClockType() == null || (segment.getClockType() != 1L && segment.getClockType() != 2L)) {
            throw new ServiceException("打卡类型不合法");
        }
        if (segment.getStatus() == null || segment.getStatus() < 0 || segment.getStatus() > 6) {
            throw new ServiceException("考勤状态不合法");
        }
        if (segment.getClockType() == 1L && segment.getStatus() == 2L) {
            throw new ServiceException("上班打卡不能设置为早退");
        }
        if (segment.getClockType() == 2L && segment.getStatus() == 1L) {
            throw new ServiceException("下班打卡不能设置为迟到");
        }
        if (segment.getAttendanceType() == null) {
            segment.setAttendanceType(1L);
        }
        if (segment.getAttendanceType() < 1 || segment.getAttendanceType() > 3) {
            throw new ServiceException("考勤类型不合法");
        }
    }

    private AttendanceRecord buildNewRecord(Long employeeId, MonthlyReportSegmentEditDTO segment, LocalDate recordDate)
    {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(employeeId);
        SysUser user = userService.selectUserById(employeeId);
        if (user != null) {
            record.setEmployeeName(resolveEmployeeName(user));
            record.setDeptId(user.getDeptId());
            if (user.getDept() != null) {
                record.setDeptName(user.getDept().getDeptName());
            }
        }
        record.setClockType(segment.getClockType());
        record.setStatus(segment.getStatus());
        record.setAttendanceType(segment.getAttendanceType());
        record.setRemark(segment.getRemark());
        record.setClockTime(buildClockTime(recordDate, segment.getClockType()));
        record.setCreateTime(DateUtils.getNowDate());
        return record;
    }

    private AttendanceRecord copyRecordSnapshot(AttendanceRecord record)
    {
        AttendanceRecord snapshot = new AttendanceRecord();
        snapshot.setId(record.getId());
        snapshot.setEmployeeId(record.getEmployeeId());
        snapshot.setClockType(record.getClockType());
        snapshot.setStatus(record.getStatus());
        snapshot.setAttendanceType(record.getAttendanceType());
        snapshot.setRemark(record.getRemark());
        return snapshot;
    }

    private void insertAudit(AttendanceRecord before, AttendanceRecord after, LocalDate recordDate, Long operatorId, String operatorName)
    {
        AttendanceRecordAudit audit = new AttendanceRecordAudit();
        audit.setRecordId(after.getId());
        audit.setEmployeeId(after.getEmployeeId());
        audit.setRecordDate(DateUtils.toDate(recordDate));
        audit.setClockType(after.getClockType());
        audit.setBeforeStatus(before != null ? before.getStatus() : null);
        audit.setAfterStatus(after.getStatus());
        audit.setBeforeAttendanceType(before != null ? before.getAttendanceType() : null);
        audit.setAfterAttendanceType(after.getAttendanceType());
        audit.setBeforeRemark(before != null ? before.getRemark() : null);
        audit.setAfterRemark(after.getRemark());
        audit.setOperatorId(operatorId);
        audit.setOperatorName(operatorName);
        audit.setOperateTime(DateUtils.getNowDate());
        attendanceRecordAuditMapper.insertAttendanceRecordAudit(audit);
    }

    private Date buildClockTime(LocalDate recordDate, Long clockType)
    {
        String timeStr = clockType == 1L ? getWorkStartTime(recordDate) : getWorkEndTime();
        LocalTime time = LocalTime.parse(timeStr);
        LocalDateTime dateTime = LocalDateTime.of(recordDate, time);
        return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    private String getWorkStartTime(LocalDate recordDate)
    {
        int month = recordDate.getMonthValue();
        String key = (month >= 5 && month <= 9) ? "summer_work_start_time" : "winter_work_start_time";
        return normalizeTime(attendanceConfigMapper.selectConfigValueByKey(key), "09:00:00");
    }

    private String getWorkEndTime()
    {
        return normalizeTime(attendanceConfigMapper.selectConfigValueByKey("work_end_time"), "17:30:00");
    }

    private String normalizeTime(String timeStr, String fallback)
    {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return fallback;
        }
        String normalized = timeStr.trim().replaceAll("^\"|\"$", "");
        if (normalized.length() == 5) {
            normalized = normalized + ":00";
        }
        return normalized;
    }

    private boolean isAfternoonCheckIn(AttendanceRecord record)
    {
        if (record == null || record.getClockTime() == null) {
            return false;
        }
        LocalTime clockTime = record.getClockTime().toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalTime start = getAfternoonCheckinStart();
        LocalTime end = getAfternoonCheckinEnd();
        return !clockTime.isBefore(start) && !clockTime.isAfter(end);
    }

    private LocalTime getAfternoonCheckinStart()
    {
        String value = attendanceConfigMapper.selectConfigValueByKey("pm_checkin_earliest");
        return parseLocalTime(normalizeTime(value, "13:00:00"), LocalTime.of(13, 0));
    }

    private LocalTime getAfternoonCheckinEnd()
    {
        String value = attendanceConfigMapper.selectConfigValueByKey("pm_checkin_latest");
        return parseLocalTime(normalizeTime(value, "14:00:00"), LocalTime.of(14, 0));
    }

    private LocalTime parseLocalTime(String value, LocalTime fallback)
    {
        try {
            return LocalTime.parse(value);
        } catch (Exception e) {
            return fallback;
        }
    }

    private String resolveEmployeeName(SysUser user)
    {
        if (user == null) {
            return "";
        }
        if (user.getRealName() != null && !user.getRealName().isEmpty()) {
            return user.getRealName();
        }
        if (user.getNickName() != null && !user.getNickName().isEmpty()) {
            return user.getNickName();
        }
        return user.getUserName() != null ? user.getUserName() : "";
    }

    private String resolveOperatorName()
    {
        SysUser user = SecurityUtils.getLoginUser().getUser();
        return resolveEmployeeName(user);
    }

    private String formatDateTime(Date date)
    {
        return date == null ? "" : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, date);
    }

    private String buildAuditSummary(AttendanceRecordAudit audit)
    {
        String segment = (audit.getClockType() != null && audit.getClockType() == 2L) ? "下班" : "上班";
        String beforeStatus = getStatusText(audit.getBeforeStatus());
        String afterStatus = getStatusText(audit.getAfterStatus());
        String beforeType = getAttendanceTypeText(audit.getBeforeAttendanceType());
        String afterType = getAttendanceTypeText(audit.getAfterAttendanceType());

        if (audit.getBeforeStatus() == null && audit.getBeforeAttendanceType() == null) {
            return segment + " 新增：状态" + afterStatus + "，类型" + afterType + formatRemarkChange(null, audit.getAfterRemark());
        }
        StringBuilder sb = new StringBuilder();
        sb.append(segment).append(" 状态").append(beforeStatus).append("->").append(afterStatus)
          .append("，类型").append(beforeType).append("->").append(afterType);
        sb.append(formatRemarkChange(audit.getBeforeRemark(), audit.getAfterRemark()));
        return sb.toString();
    }

    private String formatRemarkChange(String beforeRemark, String afterRemark)
    {
        String before = beforeRemark == null ? "" : beforeRemark;
        String after = afterRemark == null ? "" : afterRemark;
        if (before.equals(after)) {
            return "";
        }
        return "，备注" + (before.isEmpty() ? "空" : before) + "->" + (after.isEmpty() ? "空" : after);
    }

    private String getAttendanceTypeText(Long type)
    {
        if (type == null) return "";
        if (type == 1L) return "普通打卡";
        if (type == 2L) return "外勤打卡";
        if (type == 3L) return "系统标记";
        return "";
    }

    @Override
    public byte[] exportMonthlyReport(Long deptId, String month)
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("考勤表");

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
        int reportDayCols = 31;
        String[] weekDayNames = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
        Calendar monthCal = Calendar.getInstance();
        try { monthCal.setTime(new SimpleDateFormat("yyyy-MM").parse(month)); } catch (Exception e) { return; }
        int year = monthCal.get(Calendar.YEAR);
        int monthNum = monthCal.get(Calendar.MONTH) + 1;

        int sumCol = reportDayCols + 1;
        String[] sumHeaders = {"实际出勤（天）", "视为出勤（天）"};
        int totalCols = sumCol + sumHeaders.length;
        int legendCol = totalCols;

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
        CellStyle legalPaidHolidayStyle = styles[10];
        CellStyle summaryStyle = styles[11];
        CellStyle summaryFirstStyle = styles[12];
        CellStyle signatureStyle = styles[13];
        CellStyle summaryHeaderFirstStyle = styles[14];

        Row titleRow = sheet.createRow(0);
        titleRow.setHeightInPoints(39.75f);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("浙江起初企业运营管理有限公司" + monthNum + "月考勤表（" + year + "年" + monthNum + "月）");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, totalCols - 1));

        Row headerRow1 = sheet.createRow(1);
        headerRow1.setHeightInPoints(24.95f);
        Cell nameHeader = headerRow1.createCell(0);
        nameHeader.setCellValue("姓名");
        nameHeader.setCellStyle(headerStyle);
        for (int day = 1; day <= reportDayCols; day++) {
            Cell c = headerRow1.createCell(day);
            if (day <= daysInMonth) {
                c.setCellValue(day);
            }
            c.setCellStyle(headerStyle);
        }
        for (int i = 0; i < sumHeaders.length; i++) {
            Cell c = headerRow1.createCell(sumCol + i);
            c.setCellValue(sumHeaders[i]);
            c.setCellStyle(i == 0 ? summaryHeaderFirstStyle : headerStyle);
        }

        Row headerRow2 = sheet.createRow(2);
        headerRow2.setHeightInPoints(30.75f);
        Cell nameHeader2 = headerRow2.createCell(0);
        nameHeader2.setCellStyle(headerStyle);
        sheet.addMergedRegion(new CellRangeAddress(1, 2, 0, 0));
        for (int day = 1; day <= reportDayCols; day++) {
            Cell c = headerRow2.createCell(day);
            if (day <= daysInMonth) {
                Calendar dayCal = (Calendar) monthCal.clone();
                dayCal.set(Calendar.DAY_OF_MONTH, day);
                c.setCellValue(weekDayNames[dayCal.get(Calendar.DAY_OF_WEEK) - 1]);
            }
            c.setCellStyle(headerStyle);
        }
        for (int i = 0; i < sumHeaders.length; i++) {
            Cell c = headerRow2.createCell(sumCol + i);
            c.setCellStyle(i == 0 ? summaryHeaderFirstStyle : headerStyle);
            sheet.addMergedRegion(new CellRangeAddress(1, 2, sumCol + i, sumCol + i));
        }

        List<String> perfectAttendanceList = new ArrayList<>();
        Map<String, Double> paidAnnualLeaveMap = new LinkedHashMap<>();
        double scheduledAttendanceDays = 0d;
        int rowNum = 3;
        List<Map.Entry<Long, List<AttendanceRecord>>> employeeEntries = new ArrayList<>(groupedByEmployee.entrySet());
        employeeEntries.sort(Comparator.comparing(entry -> {
            List<AttendanceRecord> empRecords = entry.getValue();
            return empRecords.isEmpty() || empRecords.get(0).getEmployeeName() == null ? "" : empRecords.get(0).getEmployeeName();
        }));
        for (Map.Entry<Long, List<AttendanceRecord>> entry : employeeEntries) {
            List<AttendanceRecord> empRecords = entry.getValue();
            String empName = empRecords.isEmpty() ? "" : empRecords.get(0).getEmployeeName();

            Row row = sheet.createRow(rowNum++);
            row.setHeightInPoints(25);
            Cell nameCell = row.createCell(0);
            nameCell.setCellValue(empName != null ? empName : "");
            nameCell.setCellStyle(defaultStyle);
            Map<Integer, DaySummary> daySummaryMap = buildDaySummaryMap(empRecords);

            double actualDays = 0;
            double deemedDays = 0;
            int lateDays = 0;
            int missingDays = 0;
            int unpaidLeaveDays = 0;
            int absentDaysCnt = 0;

            for (int day = 1; day <= reportDayCols; day++) {
                Cell cell = row.createCell(day);
                if (day > daysInMonth) {
                    cell.setCellStyle(defaultStyle);
                    continue;
                }
                DayCellData dayData = evaluateDayCell(daySummaryMap.get(day));
                if (dayData.restDay) {
                    cell.setCellValue("/");
                    cell.setCellStyle(restStyle);
                    continue;
                }
                if (dayData.displaySlash) {
                    cell.setCellValue("/");
                } else {
                    cell.setCellValue(dayData.displayValue);
                }

                switch (dayData.status) {
                    case "paidLeave":
                        cell.setCellStyle(paidLeaveStyle);
                        break;
                    case "legalPaidHoliday":
                        cell.setCellStyle(legalPaidHolidayStyle);
                        break;
                    case "late":
                    case "early":
                        cell.setCellStyle(lateStyle);
                        break;
                    case "missing":
                        cell.setCellStyle(missingStyle);
                        break;
                    case "unpaidLeave":
                        cell.setCellStyle(unpaidLeaveStyle);
                        break;
                    case "dayoff":
                        cell.setCellStyle(dayOffFullStyle);
                        break;
                    case "dayoffHalf":
                        cell.setCellStyle(dayOffHalfStyle);
                        break;
                    case "normal":
                    default:
                        cell.setCellStyle(defaultStyle);
                        break;
                }

                if (dayData.lateSegments > 0 || dayData.earlySegments > 0) {
                    lateDays++;
                }
                if (dayData.missingSegments > 0) {
                    missingDays++;
                }
                if ("unpaidLeave".equals(dayData.status)) {
                    unpaidLeaveDays++;
                }
                if (dayData.absentSegments > 0) {
                    absentDaysCnt++;
                }
                actualDays += dayData.actualDays;
                deemedDays += dayData.deemedDays;
            }

            double[] sumVals = {normalizeHalf(actualDays), normalizeHalf(deemedDays)};
            scheduledAttendanceDays = Math.max(scheduledAttendanceDays, sumVals[0]);
            for (int i = 0; i < sumVals.length; i++) {
                Cell c = row.createCell(sumCol + i);
                c.setCellValue(sumVals[i]);
                c.setCellStyle(i == 0 ? summaryFirstStyle : summaryStyle);
            }

            double paidAnnualLeaveDays = countPaidAnnualLeaveDays(daySummaryMap, daysInMonth);
            if (paidAnnualLeaveDays > 0 && empName != null && !empName.isEmpty()) {
                paidAnnualLeaveMap.put(empName, paidAnnualLeaveDays);
            }

            boolean hasAbnormal = (lateDays > 0 || missingDays > 0 || absentDaysCnt > 0 || unpaidLeaveDays > 0);
            if (actualDays >= 24 && !hasAbnormal && empName != null && !empName.isEmpty()) {
                perfectAttendanceList.add(empName);
            }
        }

        createMonthlyReportLegend(sheet, legendCol, missingStyle, paidLeaveStyle, unpaidLeaveStyle, legalPaidHolidayStyle);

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
        setBorders(remarkStyle);

        String perfectNames = perfectAttendanceList.isEmpty() ? "无" : String.join("、", perfectAttendanceList);
        StringBuilder remarkText = new StringBuilder();
        remarkText.append("备注：");
        remarkText.append("本月实际排班：出勤天数").append(formatDayText(scheduledAttendanceDays)).append("天。\n");
        remarkText.append("关于全勤奖规定：自然月内无迟到早退，请假缺勤，旷工现象，考勤优秀，奖励全勤奖100元。\n");
        remarkText.append("关于迟到规定：在规定上班时间内，迟到按每分钟扣除1元处理，以此类推，迟到扣除总金额不超出工资20%。若员工忘记打上班卡或下班卡，经核实，每月可有3次申请补卡机会。（如有特殊情况，需提前报备批准）\n");
        remarkText.append("关于高温补贴规定：6月起室外工作者300元/人；室内工作者200元/人。\n");
        remarkText.append("出温州市及丽水市以外的出差人员进行另行餐补50元/天。\n");
        remarkText.append("1.全勤奖人员：").append(perfectNames);
        if (!paidAnnualLeaveMap.isEmpty()) {
            List<String> paidAnnualLeaveTexts = new ArrayList<>();
            for (Map.Entry<String, Double> annualLeave : paidAnnualLeaveMap.entrySet()) {
                paidAnnualLeaveTexts.add(annualLeave.getKey() + "使用年假共计" + formatDayText(annualLeave.getValue()) + "天");
            }
            remarkText.append("\n2.").append(String.join("，", paidAnnualLeaveTexts));
        }

        Row remarkRow = sheet.createRow(rowNum++);
        remarkRow.setHeightInPoints(171);
        Cell remarkCell = remarkRow.createCell(0);

        org.apache.poi.xssf.usermodel.XSSFRichTextString richText = new org.apache.poi.xssf.usermodel.XSSFRichTextString(remarkText.toString());
        richText.applyFont(0, 3, redFont);
        int perfectStart = remarkText.indexOf("1.全勤奖人员：");
        if (perfectStart > 3) {
            richText.applyFont(3, perfectStart, blueFont);
            richText.applyFont(perfectStart, remarkText.length(), redFont);
        }

        remarkCell.setCellValue(richText);
        remarkCell.setCellStyle(remarkStyle);
        CellRangeAddress remarkRegion = new CellRangeAddress(rowNum - 1, rowNum - 1, 0, totalCols - 1);
        sheet.addMergedRegion(remarkRegion);
        RegionUtil.setBorderTop(BorderStyle.THIN, remarkRegion, sheet);
        RegionUtil.setBorderBottom(BorderStyle.THIN, remarkRegion, sheet);
        RegionUtil.setBorderLeft(BorderStyle.THIN, remarkRegion, sheet);
        RegionUtil.setBorderRight(BorderStyle.THIN, remarkRegion, sheet);

        Row signRow = sheet.createRow(rowNum);
        signRow.setHeightInPoints(24.95f);
        Cell makerLabel = signRow.createCell(1);
        makerLabel.setCellValue("制表：");
        makerLabel.setCellStyle(signatureStyle);
        Cell makerName = signRow.createCell(3);
        makerName.setCellValue(creatorName != null ? creatorName : "");
        makerName.setCellStyle(signatureStyle);
        Cell reviewerLabel = signRow.createCell(14);
        reviewerLabel.setCellValue("审核：");
        reviewerLabel.setCellStyle(signatureStyle);
        sheet.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 1, 2));
        sheet.addMergedRegion(new CellRangeAddress(rowNum, rowNum, 14, 15));

        int nameColWidth = Math.round(8.36f * 256);
        int dayColWidth = Math.round(4.45f * 256);
        int actualColWidth = Math.round(9.45f * 256);
        int deemedColWidth = Math.round(10.64f * 256);
        sheet.setColumnWidth(0, nameColWidth);
        for (int i = 1; i <= reportDayCols; i++) { sheet.setColumnWidth(i, dayColWidth); }
        sheet.setColumnWidth(sumCol, actualColWidth);
        sheet.setColumnWidth(sumCol + 1, deemedColWidth);
        sheet.setColumnWidth(legendCol, Math.round(14.5f * 256));
    }

    private void createMonthlyReportLegend(Sheet sheet, int legendCol, CellStyle missingStyle, CellStyle paidLeaveStyle,
                                           CellStyle unpaidLeaveStyle, CellStyle legalPaidHolidayStyle)
    {
        String[] labels = {"缺卡", "带薪年假", "普通请假", "法定带薪假期"};
        CellStyle[] labelStyles = {missingStyle, paidLeaveStyle, unpaidLeaveStyle, legalPaidHolidayStyle};
        for (int i = 0; i < labels.length; i++) {
            int startRow = 2 + i * 2;
            Row row = sheet.getRow(startRow);
            if (row == null) {
                row = sheet.createRow(startRow);
            }
            Row nextRow = sheet.getRow(startRow + 1);
            if (nextRow == null) {
                nextRow = sheet.createRow(startRow + 1);
            }
            Cell cell = row.createCell(legendCol);
            cell.setCellValue(labels[i]);
            cell.setCellStyle(labelStyles[i]);
            Cell nextCell = nextRow.createCell(legendCol);
            nextCell.setCellStyle(labelStyles[i]);
            sheet.addMergedRegion(new CellRangeAddress(startRow, startRow + 1, legendCol, legendCol));
        }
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
            row.createCell(5).setCellValue(getStatusText(record));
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
        defaultFont.setFontHeightInPoints((short) 11);
        defaultFont.setBold(true);

        Font redFont = workbook.createFont();
        redFont.setFontName("宋体");
        redFont.setFontHeightInPoints((short) 11);
        redFont.setColor(IndexedColors.RED.getIndex());
        redFont.setBold(true);

        Font titleFont = workbook.createFont();
        titleFont.setFontName("宋体");
        titleFont.setFontHeightInPoints((short) 18);
        titleFont.setBold(true);

        Font headerFont = workbook.createFont();
        headerFont.setFontName("新宋体");
        headerFont.setFontHeightInPoints((short) 12);
        headerFont.setBold(true);

        Font summaryFont = workbook.createFont();
        summaryFont.setFontName("宋体");
        summaryFont.setFontHeightInPoints((short) 12);
        summaryFont.setBold(true);

        CellStyle defaultStyle = workbook.createCellStyle();
        defaultStyle.setFont(defaultFont);
        defaultStyle.setAlignment(HorizontalAlignment.CENTER);
        defaultStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(defaultStyle);
        defaultStyle.setWrapText(true);

        CellStyle restStyle = workbook.createCellStyle();
        restStyle.cloneStyleFrom(defaultStyle);
        restStyle.setFont(redFont);

        CellStyle lateStyle = workbook.createCellStyle();
        lateStyle.cloneStyleFrom(defaultStyle);
        lateStyle.setFillForegroundColor(IndexedColors.CORAL.getIndex());
        lateStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle missingStyle = workbook.createCellStyle();
        missingStyle.cloneStyleFrom(defaultStyle);
        missingStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
        missingStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle paidLeaveStyle = workbook.createCellStyle();
        paidLeaveStyle.cloneStyleFrom(defaultStyle);
        paidLeaveStyle.setFillForegroundColor(IndexedColors.ROSE.getIndex());
        paidLeaveStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle unpaidLeaveStyle = workbook.createCellStyle();
        unpaidLeaveStyle.cloneStyleFrom(defaultStyle);
        unpaidLeaveStyle.setFillForegroundColor(IndexedColors.YELLOW.getIndex());
        unpaidLeaveStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle titleStyle = workbook.createCellStyle();
        titleStyle.setFont(titleFont);
        titleStyle.setAlignment(HorizontalAlignment.CENTER);
        titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        titleStyle.setWrapText(true);

        CellStyle headerStyle = workbook.createCellStyle();
        headerStyle.cloneStyleFrom(defaultStyle);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle dayOffFullStyle = workbook.createCellStyle();
        dayOffFullStyle.cloneStyleFrom(defaultStyle);
        dayOffFullStyle.setFont(redFont);

        CellStyle dayOffHalfStyle = workbook.createCellStyle();
        dayOffHalfStyle.cloneStyleFrom(defaultStyle);

        CellStyle legalPaidHolidayStyle = workbook.createCellStyle();
        legalPaidHolidayStyle.cloneStyleFrom(defaultStyle);
        legalPaidHolidayStyle.setFillForegroundColor(IndexedColors.LIGHT_ORANGE.getIndex());
        legalPaidHolidayStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle summaryStyle = workbook.createCellStyle();
        summaryStyle.cloneStyleFrom(defaultStyle);
        summaryStyle.setFont(summaryFont);

        CellStyle summaryFirstStyle = workbook.createCellStyle();
        summaryFirstStyle.cloneStyleFrom(summaryStyle);
        summaryFirstStyle.setBorderLeft(BorderStyle.MEDIUM);

        CellStyle signatureStyle = workbook.createCellStyle();
        signatureStyle.setFont(defaultFont);
        signatureStyle.setAlignment(HorizontalAlignment.LEFT);
        signatureStyle.setVerticalAlignment(VerticalAlignment.CENTER);

        CellStyle summaryHeaderFirstStyle = workbook.createCellStyle();
        summaryHeaderFirstStyle.cloneStyleFrom(headerStyle);
        summaryHeaderFirstStyle.setBorderLeft(BorderStyle.MEDIUM);

        return new CellStyle[]{defaultStyle, restStyle, lateStyle, missingStyle, paidLeaveStyle, unpaidLeaveStyle,
            titleStyle, headerStyle, dayOffFullStyle, dayOffHalfStyle, legalPaidHolidayStyle, summaryStyle,
            summaryFirstStyle, signatureStyle, summaryHeaderFirstStyle};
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

    private String getStatusText(AttendanceRecord record)
    {
        if (record == null) return "";
        if (Boolean.TRUE.equals(record.getMakeupCorrected())) return "\u8865\u5361";
        return getStatusText(record.getStatus());
    }
}
