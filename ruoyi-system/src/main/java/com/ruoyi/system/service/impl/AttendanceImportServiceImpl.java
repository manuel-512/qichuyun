package com.ruoyi.system.service.impl;

import java.io.InputStream;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.poi.ExcelColorUtil;
import com.ruoyi.system.domain.AttendanceImportLog;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.mapper.AttendanceImportLogMapper;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IAttendanceImportService;

/**
 * 考勤表导入Service实现
 *
 * @author ruoyi
 */
@Service
public class AttendanceImportServiceImpl implements IAttendanceImportService
{
    private static final Logger log = LoggerFactory.getLogger(AttendanceImportServiceImpl.class);

    @Autowired
    private AttendanceRecordMapper recordMapper;

    @Autowired
    private AttendanceImportLogMapper importLogMapper;

    @Autowired
    private SysUserMapper userMapper;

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

            // 解析标题行获取年月（第0行，如"2026年2月考勤表"）
            importMonth = parseMonthFromTitle(sheet.getRow(0));

            // 构建员工姓名→用户信息的缓存
            Map<String, SysUser> userCache = buildUserCache();

            // 第1行为表头（姓名、部门、1、2、...、31），从第2行开始解析数据
            int lastRow = sheet.getLastRowNum();
            List<AttendanceRecord> allRecords = new ArrayList<>();

            for (int rowIdx = 2; rowIdx <= lastRow; rowIdx++)
            {
                Row row = sheet.getRow(rowIdx);
                if (row == null) continue;

                String empName = getCellStringValue(row.getCell(0));
                if (empName == null || empName.trim().isEmpty()) continue;
                empName = empName.trim();

                SysUser user = userCache.get(empName);
                if (user == null)
                {
                    failCount++;
                    failDetail.append("第").append(rowIdx + 1).append("行：员工\"").append(empName).append("\"未找到；");
                    continue;
                }

                // 解析每天的考勤状态（列2开始对应1日）
                List<AttendanceRecord> dayRecords = parseDayRecords(row, user, importMonth);
                allRecords.addAll(dayRecords);
                successCount++;
            }

            // 批量插入
            if (!allRecords.isEmpty())
            {
                batchInsertInChunks(allRecords, 200);
            }

            log.info("考勤导入完成：员工{}人成功，{}人失败，共{}条记录", successCount, failCount, allRecords.size());
        }
        catch (Exception e)
        {
            log.error("考勤Excel导入异常", e);
            failDetail.append("文件解析异常：").append(e.getMessage());
        }

        // 保存导入日志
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
     * 从标题行解析年月，如"2026年2月考勤表" → "2026-02"
     */
    private String parseMonthFromTitle(Row titleRow)
    {
        if (titleRow == null) return "";
        String title = getCellStringValue(titleRow.getCell(0));
        if (title == null) return "";

        try
        {
            // 匹配 "xxxx年xx月"
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{4})年(\\d{1,2})月").matcher(title);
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

    /**
     * 构建员工姓名→SysUser的缓存Map
     */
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
        }
        return cache;
    }

    /**
     * 解析一行员工的31天考勤数据
     */
    private List<AttendanceRecord> parseDayRecords(Row row, SysUser user, String importMonth)
    {
        List<AttendanceRecord> records = new ArrayList<>();
        if (importMonth == null || importMonth.isEmpty()) return records;

        String[] parts = importMonth.split("-");
        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]);

        // 该月最大天数
        Calendar cal = Calendar.getInstance();
        cal.set(year, month - 1, 1);
        int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        // 列2开始对应1日，列3对应2日...
        for (int day = 1; day <= maxDay; day++)
        {
            Cell cell = row.getCell(day + 1);
            int status = ExcelColorUtil.getAttendanceStatus(cell);

            // 构建考勤记录
            AttendanceRecord record = new AttendanceRecord();
            record.setEmployeeId(user.getUserId());
            record.setEmployeeName(user.getNickName());
            if (user.getDept() != null)
            {
                record.setDeptId(user.getDept().getDeptId());
                record.setDeptName(user.getDept().getDeptName());
            }
            record.setClockType(1L); // 上班
            record.setAttendanceType(2L); // 导入
            record.setStatus((long) status);
            record.setRemark("Excel导入");

            // 设置打卡时间为当天09:00
            cal.set(year, month - 1, day, 9, 0, 0);
            cal.set(Calendar.MILLISECOND, 0);
            record.setClockTime(cal.getTime());

            records.add(record);
        }
        return records;
    }

    /**
     * 获取单元格的字符串值
     */
    private String getCellStringValue(Cell cell)
    {
        if (cell == null) return null;
        DataFormatter formatter = new DataFormatter();
        return formatter.formatCellValue(cell);
    }

    /**
     * 分批批量插入，避免单次SQL过大
     */
    private void batchInsertInChunks(List<AttendanceRecord> records, int chunkSize)
    {
        for (int i = 0; i < records.size(); i += chunkSize)
        {
            int end = Math.min(i + chunkSize, records.size());
            recordMapper.batchInsertAttendanceRecord(records.subList(i, end));
        }
    }
}
