package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.DayOffAdjustment;

/**
 * Day off adjustment mapper.
 */
public interface DayOffAdjustmentMapper
{
    int insertDayOffAdjustment(DayOffAdjustment adjustment);

    List<DayOffAdjustment> selectAdjustmentsByEmployeeAndRange(@Param("employeeId") Long employeeId,
                                                               @Param("startDate") Date startDate,
                                                               @Param("endDate") Date endDate);
}
