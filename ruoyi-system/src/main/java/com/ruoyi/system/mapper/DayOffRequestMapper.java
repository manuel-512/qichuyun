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
     * 查询员工在指定时间范围内已批准或待审批的调休申请
     * @param employeeId 员工ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param excludeId 排除的申请ID（修改时使用）
     * @return 调休申请列表
     */
    public List<DayOffRequest> selectApprovedDayOffByEmployeeAndRange(@Param("employeeId") Long employeeId,
                                                                     @Param("startDate") Date startDate,
                                                                     @Param("endDate") Date endDate,
                                                                     @Param("excludeId") Long excludeId);

    /**
     * 查询员工在指定日期是否有已批准的调休
     */
    public int countApprovedDayOffByEmployeeAndDate(@Param("employeeId") Long employeeId, @Param("date") String date);

    /**
     * 查询部门总人数
     */
    public int countDeptEmployees(@Param("deptId") Long deptId);
}
