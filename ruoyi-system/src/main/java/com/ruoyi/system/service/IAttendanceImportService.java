package com.ruoyi.system.service;

import java.io.InputStream;
import java.util.List;
import com.ruoyi.system.domain.AttendanceImportLog;

/**
 * 考勤表导入Service接口
 *
 * @author ruoyi
 */
public interface IAttendanceImportService
{
    /**
     * 导入考勤Excel数据
     *
     * @param is Excel文件输入流
     * @param fileName 文件名
     * @param operatorId 操作人ID
     * @param operatorName 操作人姓名
     * @return 导入日志
     */
    public AttendanceImportLog importAttendanceExcel(InputStream is, String fileName, Long operatorId, String operatorName);

    /**
     * 查询导入日志列表
     *
     * @param log 查询条件
     * @return 日志列表
     */
    public List<AttendanceImportLog> selectImportLogList(AttendanceImportLog log);
}
