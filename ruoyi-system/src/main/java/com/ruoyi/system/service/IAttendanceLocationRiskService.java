package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.AttendanceLocationRisk;
import com.ruoyi.system.domain.AttendanceRecord;

public interface IAttendanceLocationRiskService
{
    AttendanceLocationRisk evaluateAndSave(AttendanceRecord attendanceRecord);

    AttendanceLocationRisk evaluateClockBlock(AttendanceRecord attendanceRecord);

    AttendanceLocationRisk selectAttendanceLocationRiskById(Long id);

    List<AttendanceLocationRisk> selectAttendanceLocationRiskList(AttendanceLocationRisk query);

    int markIgnored(Long id, Long operatorId, String remark);

    int markConfirmed(Long id, Long operatorId, String remark);

    int markPending(Long id, Long operatorId, String remark);

    int deleteAttendanceLocationRiskByIds(Long[] ids);
}
