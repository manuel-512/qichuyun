package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.DayOffRequest;
import org.apache.ibatis.annotations.Param;

/**
 * 调休申请Mapper接口
 *
 * @author 伊甸
 * @date 2026-02-27
 */
public interface DayOffRequestMapper
{
    public DayOffRequest selectDayOffRequestById(Long id);

    public List<DayOffRequest> selectDayOffRequestList(DayOffRequest dayOffRequest);

    public int insertDayOffRequest(DayOffRequest dayOffRequest);

    public int updateDayOffRequest(DayOffRequest dayOffRequest);

    public int deleteDayOffRequestById(Long id);

    public int deleteDayOffRequestByIds(Long[] ids);

    /**
     * 查询部门在指定日期已批准的调休人数
     */
    public int countApprovedDayOffByDeptAndDate(@Param("deptId") Long deptId, @Param("date") Date date);

    /**
     * 查询部门总人数
     */
    public int countDeptEmployees(@Param("deptId") Long deptId);
}
