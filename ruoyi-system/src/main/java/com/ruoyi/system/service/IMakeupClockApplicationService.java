package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.MakeupClockApplication;

/**
 * 补卡申请Service接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface IMakeupClockApplicationService 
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
     * 批量删除补卡申请
     * 
     * @param ids 需要删除的补卡申请主键集合
     * @return 结果
     */
    public int deleteMakeupClockApplicationByIds(Long[] ids);

    /**
     * 删除补卡申请信息
     *
     * @param id 补卡申请主键
     * @return 结果
     */
    public int deleteMakeupClockApplicationById(Long id);

    /**
     * 审批通过补卡申请
     *
     * @param id 补卡申请主键
     * @param approverId 审批人ID
     * @return 结果
     */
    public int approveMakeupClockApplication(Long id, Long approverId);

    /**
     * 审批拒绝补卡申请
     *
     * @param id 补卡申请主键
     * @param approverId 审批人ID
     * @param rejectReason 拒绝原因
     * @return 结果
     */
    public int rejectMakeupClockApplication(Long id, Long approverId, String rejectReason);

    /**
     * 自动拒绝已跨月但仍待审批的补卡申请
     *
     * @return 处理数量
     */
    public int rejectExpiredPendingMakeupApplications();
}
