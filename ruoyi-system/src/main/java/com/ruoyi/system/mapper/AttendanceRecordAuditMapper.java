package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.AttendanceRecordAudit;

/**
 * 考勤记录修改审计Mapper接口
 */
public interface AttendanceRecordAuditMapper
{
    int insertAttendanceRecordAudit(AttendanceRecordAudit audit);

    List<AttendanceRecordAudit> selectAttendanceRecordAuditList(@Param("employeeId") Long employeeId,
                                                               @Param("recordDate") String recordDate);
}
