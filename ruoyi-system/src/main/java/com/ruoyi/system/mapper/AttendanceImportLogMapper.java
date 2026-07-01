package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.AttendanceImportLog;

/**
 * 考勤导入日志Mapper接口
 *
 * @author ruoyi
 */
public interface AttendanceImportLogMapper
{
    public int insertImportLog(AttendanceImportLog log);

    public List<AttendanceImportLog> selectImportLogList(AttendanceImportLog log);

    public int countByImportMonth(@Param("importMonth") String importMonth);
}
