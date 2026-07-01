package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MakeupClockApplication;

/**
 * 补卡申请Mapper接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface MakeupClockApplicationMapper 
{
    /**
     * 查询补卡申请
     * 
     * @param id 补卡申请主键
     * @return 补卡申请
     */
    public MakeupClockApplication selectMakeupClockApplicationById(Long id);

    /**
     * 查询补卡申请列表
     * 
     * @param makeupClockApplication 补卡申请
     * @return 补卡申请集合
     */
    public List<MakeupClockApplication> selectMakeupClockApplicationList(MakeupClockApplication makeupClockApplication);

    /**
     * 新增补卡申请
     * 
     * @param makeupClockApplication 补卡申请
     * @return 结果
     */
    public int insertMakeupClockApplication(MakeupClockApplication makeupClockApplication);

    /**
     * 修改补卡申请
     * 
     * @param makeupClockApplication 补卡申请
     * @return 结果
     */
    public int updateMakeupClockApplication(MakeupClockApplication makeupClockApplication);

    /**
     * 删除补卡申请
     * 
     * @param id 补卡申请主键
     * @return 结果
     */
    public int deleteMakeupClockApplicationById(Long id);

    /**
     * 批量删除补卡申请
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteMakeupClockApplicationByIds(Long[] ids);

    /**
     * 审批通过补卡申请
     *
     * @param id 补卡申请主键
     * @param approverId 审批人ID
     * @return 结果
     */
    public int approveMakeupClockApplication(@Param("id") Long id, @Param("approverId") Long approverId);

    /**
     * 审批拒绝补卡申请
     *
     * @param id 补卡申请主键
     * @param approverId 审批人ID
     * @param rejectReason 拒绝原因
     * @return 结果
     */
    public int rejectMakeupClockApplication(@Param("id") Long id, @Param("approverId") Long approverId,
        @Param("rejectReason") String rejectReason);

    /**
     * 查询已跨月但仍待审批的补卡申请
     */
    public List<MakeupClockApplication> selectExpiredPendingMakeupApplications(@Param("currentMonthStart") Date currentMonthStart);

    /**
     * 自动拒绝已跨月但仍待审批的补卡申请
     */
    public int rejectExpiredMakeupClockApplication(@Param("id") Long id, @Param("rejectReason") String rejectReason);

    /**
     * 统计员工当月补卡次数
     *
     * @param employeeId 员工ID
     * @param month 月份(格式: yyyy-MM)
     * @return 补卡次数
     */
    public int countMonthMakeupByEmployee(@Param("employeeId") Long employeeId, @Param("month") String month);
}
