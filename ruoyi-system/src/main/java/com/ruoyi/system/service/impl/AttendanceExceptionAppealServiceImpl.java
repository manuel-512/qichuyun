package com.ruoyi.system.service.impl;

import java.util.List;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.mapper.AttendanceExceptionAppealMapper;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.domain.AttendanceExceptionAppeal;
import com.ruoyi.system.service.IAttendanceExceptionAppealService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 考勤异常申诉Service业务层处理
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class AttendanceExceptionAppealServiceImpl implements IAttendanceExceptionAppealService 
{
    @Autowired
    private AttendanceExceptionAppealMapper attendanceExceptionAppealMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private ISysUserService userService;

    /**
     * 查询考勤异常申诉
     * 
     * @param id 考勤异常申诉主键
     * @return 考勤异常申诉
     */
    @Override
    public AttendanceExceptionAppeal selectAttendanceExceptionAppealById(Long id)
    {
        return attendanceExceptionAppealMapper.selectAttendanceExceptionAppealById(id);
    }

    /**
     * 查询考勤异常申诉列表
     * 
     * @param attendanceExceptionAppeal 考勤异常申诉
     * @return 考勤异常申诉
     */
    @Override
    public List<AttendanceExceptionAppeal> selectAttendanceExceptionAppealList(AttendanceExceptionAppeal attendanceExceptionAppeal)
    {
        return attendanceExceptionAppealMapper.selectAttendanceExceptionAppealList(attendanceExceptionAppeal);
    }

    /**
     * 新增考勤异常申诉
     * 
     * @param attendanceExceptionAppeal 考勤异常申诉
     * @return 结果
     */
    @Override
    public int insertAttendanceExceptionAppeal(AttendanceExceptionAppeal attendanceExceptionAppeal)
    {
        attendanceExceptionAppeal.setCreateTime(DateUtils.getNowDate());
        return attendanceExceptionAppealMapper.insertAttendanceExceptionAppeal(attendanceExceptionAppeal);
    }

    /**
     * 修改考勤异常申诉
     * 
     * @param attendanceExceptionAppeal 考勤异常申诉
     * @return 结果
     */
    @Override
    public int updateAttendanceExceptionAppeal(AttendanceExceptionAppeal attendanceExceptionAppeal)
    {
        attendanceExceptionAppeal.setUpdateTime(DateUtils.getNowDate());
        return attendanceExceptionAppealMapper.updateAttendanceExceptionAppeal(attendanceExceptionAppeal);
    }

    /**
     * 批量删除考勤异常申诉
     * 
     * @param ids 需要删除的考勤异常申诉主键
     * @return 结果
     */
    @Override
    public int deleteAttendanceExceptionAppealByIds(Long[] ids)
    {
        return attendanceExceptionAppealMapper.deleteAttendanceExceptionAppealByIds(ids);
    }

    /**
     * 删除考勤异常申诉信息
     * 
     * @param id 考勤异常申诉主键
     * @return 结果
     */
    @Override
    public int deleteAttendanceExceptionAppealById(Long id)
    {
        return attendanceExceptionAppealMapper.deleteAttendanceExceptionAppealById(id);
    }

    /**
     * 审批通过考勤异常申诉
     */
    @Override
    public int approveAppeal(Long id, Long approverId, String approvalOpinion)
    {
        AttendanceExceptionAppeal appeal = attendanceExceptionAppealMapper.selectAttendanceExceptionAppealById(id);
        if (appeal == null) {
            throw new ServiceException("申诉记录不存在");
        }
        if (appeal.getApprovalStatus() != 0L) {
            throw new ServiceException("该申诉已被处理，无法重复审批");
        }

        // 权限校验：行政主管或总经理可审批
        SysUser approver = userService.selectUserById(approverId);
        boolean isAdminManager = approver.getRoles().stream()
            .anyMatch(role -> "admin_manager".equals(role.getRoleKey()));
        boolean isGeneralManager = approver.getRoles().stream()
            .anyMatch(role -> "general_manager".equals(role.getRoleKey()));
        if (!isAdminManager && !isGeneralManager) {
            throw new ServiceException("无权限审批此申诉");
        }

        // 更新申诉状态
        appeal.setApprovalStatus(1L);
        appeal.setApproverId(approverId);
        appeal.setApprovalTime(DateUtils.getNowDate());
        appeal.setApprovalOpinion(approvalOpinion);
        appeal.setIsProcessed(1L);
        appeal.setUpdateTime(DateUtils.getNowDate());
        int result = attendanceExceptionAppealMapper.updateAttendanceExceptionAppeal(appeal);

        // 审批通过后，修正关联的考勤记录状态为正常(0)
        if (result > 0 && appeal.getAttendanceRecordId() != null) {
            AttendanceRecord record = attendanceRecordMapper.selectAttendanceRecordById(appeal.getAttendanceRecordId());
            if (record != null) {
                record.setStatus(0L);
                record.setCorrectionReason("考勤申诉审批通过");
                record.setCorrectedBy(approverId);
                record.setCorrectedTime(DateUtils.getNowDate());
                attendanceRecordMapper.updateAttendanceRecord(record);
            }
        }

        return result;
    }

    /**
     * 审批拒绝考勤异常申诉
     */
    @Override
    public int rejectAppeal(Long id, Long approverId, String approvalOpinion)
    {
        AttendanceExceptionAppeal appeal = attendanceExceptionAppealMapper.selectAttendanceExceptionAppealById(id);
        if (appeal == null) {
            throw new ServiceException("申诉记录不存在");
        }
        if (appeal.getApprovalStatus() != 0L) {
            throw new ServiceException("该申诉已被处理，无法重复审批");
        }

        // 权限校验
        SysUser approver = userService.selectUserById(approverId);
        boolean isAdminManager = approver.getRoles().stream()
            .anyMatch(role -> "admin_manager".equals(role.getRoleKey()));
        boolean isGeneralManager = approver.getRoles().stream()
            .anyMatch(role -> "general_manager".equals(role.getRoleKey()));
        if (!isAdminManager && !isGeneralManager) {
            throw new ServiceException("无权限审批此申诉");
        }

        // 更新申诉状态为驳回
        appeal.setApprovalStatus(2L);
        appeal.setApproverId(approverId);
        appeal.setApprovalTime(DateUtils.getNowDate());
        appeal.setApprovalOpinion(approvalOpinion);
        appeal.setIsProcessed(0L);
        appeal.setUpdateTime(DateUtils.getNowDate());
        return attendanceExceptionAppealMapper.updateAttendanceExceptionAppeal(appeal);
    }
}
