package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.AttendanceLocationRisk;

public interface AttendanceLocationRiskMapper
{
    AttendanceLocationRisk selectAttendanceLocationRiskById(Long id);

    List<AttendanceLocationRisk> selectAttendanceLocationRiskList(AttendanceLocationRisk query);

    int insertAttendanceLocationRisk(AttendanceLocationRisk risk);

    int updateProcessStatus(@Param("id") Long id,
                            @Param("processStatus") String processStatus,
                            @Param("processBy") Long processBy,
                            @Param("processRemark") String processRemark);

    int deleteAttendanceLocationRiskByIds(Long[] ids);
}
