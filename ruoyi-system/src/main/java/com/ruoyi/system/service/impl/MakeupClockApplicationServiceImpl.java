package com.ruoyi.system.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.MakeupClockApplicationMapper;
import com.ruoyi.system.domain.MakeupClockApplication;
import com.ruoyi.system.service.IMakeupClockApplicationService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.ITodoTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 补卡申请Service业务层处理
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class MakeupClockApplicationServiceImpl implements IMakeupClockApplicationService 
{
    private static final Logger log = LoggerFactory.getLogger(MakeupClockApplicationServiceImpl.class);
    private static final String EXPIRED_REJECT_REASON = "补卡申请已跨月，系统自动拒绝";

    @Autowired
    private MakeupClockApplicationMapper makeupClockApplicationMapper;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private com.ruoyi.system.mapper.AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private com.ruoyi.system.service.IPushNotificationService pushNotificationService;

    /** 与 MakeupClockApplicationController：可看全员列表的角色 */
    private static final List<Long> MAKEUP_LIST_ADMIN_ROLE_IDS = Arrays.asList(1L, 2L, 3L);

    private boolean canViewAllMakeupApplications()
    {
        return SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .map(r -> r.getRoleId())
            .anyMatch(MAKEUP_LIST_ADMIN_ROLE_IDS::contains);
    }

    private void assertOwnPendingOrAdmin(MakeupClockApplication existing, String action)
    {
        if (existing == null)
        {
            throw new ServiceException("补卡申请不存在");
        }
        if (canViewAllMakeupApplications())
        {
            return;
        }
        Long uid = SecurityUtils.getUserId();
        if (!Objects.equals(existing.getEmployeeId(), uid))
        {
            throw new ServiceException("只能" + action + "本人的补卡申请");
        }
        if (existing.getStatus() == null || existing.getStatus() != 0L)
        {
            throw new ServiceException("仅待审批状态的申请可" + action);
        }
    }

    /**
     * 查询补卡申请
     * 
     * @param id 补卡申请主键
     * @return 补卡申请
     */
    @Override
    public MakeupClockApplication selectMakeupClockApplicationById(Long id)
    {
        return makeupClockApplicationMapper.selectMakeupClockApplicationById(id);
    }

    /**
     * 查询补卡申请列表
     * 
     * @param makeupClockApplication 补卡申请
     * @return 补卡申请
     */
    @Override
    public List<MakeupClockApplication> selectMakeupClockApplicationList(MakeupClockApplication makeupClockApplication)
    {
        return makeupClockApplicationMapper.selectMakeupClockApplicationList(makeupClockApplication);
    }

    /**
     * 新增补卡申请
     *
     * @param makeupClockApplication 补卡申请
     * @return 结果
     */
    @Override
    public int insertMakeupClockApplication(MakeupClockApplication makeupClockApplication)
    {
        Long userId = SecurityUtils.getUserId();
        makeupClockApplication.setEmployeeId(userId);

        SysUser user = userService.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }

        makeupClockApplication.setEmployeeName(user.getNickName());
        makeupClockApplication.setDeptId(user.getDeptId());
        if (user.getDept() != null) {
            makeupClockApplication.setDeptName(user.getDept().getDeptName());
        }

        LocalDate makeupDate = makeupClockApplication.getMakeupDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate today = LocalDate.now();
        if (makeupDate.getYear() != today.getYear() || makeupDate.getMonthValue() != today.getMonthValue()) {
            throw new ServiceException("只能补当月的卡，当前补卡日期已超过时间限制");
        }

        // 检查该日期该类型是否已有打卡记录
        com.ruoyi.system.domain.AttendanceRecord queryRecord = new com.ruoyi.system.domain.AttendanceRecord();
        queryRecord.setEmployeeId(userId);
        queryRecord.setClockType(makeupClockApplication.getClockType());
        String dateStr = DateUtils.parseDateToStr("yyyy-MM-dd", makeupClockApplication.getMakeupDate());
        List<com.ruoyi.system.domain.AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(queryRecord);

        boolean hasRecord = false;
        for (com.ruoyi.system.domain.AttendanceRecord record : records) {
            String recordDateStr = DateUtils.parseDateToStr("yyyy-MM-dd", record.getClockTime());
            if (dateStr.equals(recordDateStr)) {
                hasRecord = true;
                if (record.getStatus() == 0L) {
                    throw new ServiceException("该日期已有正常打卡记录，无需补卡");
                }
            }
        }

        if (!hasRecord) {
            throw new ServiceException("该日期没有考勤记录，无法申请补卡");
        }

        String month = DateUtils.parseDateToStr("yyyy-MM", makeupClockApplication.getMakeupDate());
        int monthCount = makeupClockApplicationMapper.countMonthMakeupByEmployee(userId, month);

        if (monthCount >= 3 && makeupClockApplication.getIsSpecialApproval() != 1L) {
            throw new ServiceException("当月补卡次数已达上限（3次），如需继续申请请选择特批");
        }

        makeupClockApplication.setMonthCount((long) monthCount);
        makeupClockApplication.setApplyTime(DateUtils.getNowDate());
        makeupClockApplication.setStatus(0L);
        makeupClockApplication.setCreateTime(DateUtils.getNowDate());
        int result = makeupClockApplicationMapper.insertMakeupClockApplication(makeupClockApplication);

        // 生成待办任务给所有审批人
        if (result > 0) {
            createApprovalTodos(makeupClockApplication);
        }

        return result;
    }

    /**
     * 修改补卡申请
     * 
     * @param makeupClockApplication 补卡申请
     * @return 结果
     */
    @Override
    public int updateMakeupClockApplication(MakeupClockApplication makeupClockApplication)
    {
        MakeupClockApplication existing = makeupClockApplicationMapper.selectMakeupClockApplicationById(makeupClockApplication.getId());
        assertOwnPendingOrAdmin(existing, "修改");
        if (!canViewAllMakeupApplications())
        {
            makeupClockApplication.setEmployeeId(existing.getEmployeeId());
            makeupClockApplication.setEmployeeName(existing.getEmployeeName());
            makeupClockApplication.setDeptId(existing.getDeptId());
            makeupClockApplication.setDeptName(existing.getDeptName());
            makeupClockApplication.setMakeupDate(existing.getMakeupDate());
            makeupClockApplication.setClockType(existing.getClockType());
            makeupClockApplication.setStatus(existing.getStatus());
            makeupClockApplication.setApplyTime(existing.getApplyTime());
            makeupClockApplication.setMonthCount(existing.getMonthCount());
            makeupClockApplication.setApproverId(existing.getApproverId());
            makeupClockApplication.setApproveTime(existing.getApproveTime());
            makeupClockApplication.setRejectReason(existing.getRejectReason());
        }
        makeupClockApplication.setUpdateTime(DateUtils.getNowDate());
        return makeupClockApplicationMapper.updateMakeupClockApplication(makeupClockApplication);
    }

    /**
     * 批量删除补卡申请
     * 
     * @param ids 需要删除的补卡申请主键
     * @return 结果
     */
    @Override
    public int deleteMakeupClockApplicationByIds(Long[] ids)
    {
        if (ids == null || ids.length == 0)
        {
            return 0;
        }
        for (Long id : ids)
        {
            MakeupClockApplication existing = makeupClockApplicationMapper.selectMakeupClockApplicationById(id);
            assertOwnPendingOrAdmin(existing, "删除");
        }
        return makeupClockApplicationMapper.deleteMakeupClockApplicationByIds(ids);
    }

    /**
     * 删除补卡申请信息
     *
     * @param id 补卡申请主键
     * @return 结果
     */
    @Override
    public int deleteMakeupClockApplicationById(Long id)
    {
        return makeupClockApplicationMapper.deleteMakeupClockApplicationById(id);
    }

    /**
     * 审批通过补卡申请
     *
     * @param id 补卡申请主键
     * @param approverId 审批人ID
     * @return 结果
     */
    @Override
    public int approveMakeupClockApplication(Long id, Long approverId)
    {
        MakeupClockApplication makeup = makeupClockApplicationMapper.selectMakeupClockApplicationById(id);
        if (makeup == null) {
            throw new ServiceException("补卡申请不存在");
        }

        if (!Long.valueOf(0L).equals(makeup.getStatus())) {
            throw new ServiceException("仅待审批状态的补卡申请可以审批");
        }
        if (isExpiredPendingMakeup(makeup)) {
            autoRejectExpiredMakeup(makeup);
            throw new ServiceException(EXPIRED_REJECT_REASON);
        }

        SysUser approver = userService.selectUserById(approverId);
        boolean isAdmin = approver.isAdmin();
        boolean isAdminManager = approver.getRoles().stream()
            .anyMatch(role -> "admin_manager".equals(role.getRoleKey()));
        boolean isGeneralManager = approver.getRoles().stream()
            .anyMatch(role -> "general_manager".equals(role.getRoleKey()));

        if (makeup.getIsSpecialApproval() == 1L && !isGeneralManager && !isAdmin) {
            throw new ServiceException("特批申请需要总经理审批");
        }

        if (!isAdmin && !isAdminManager && !isGeneralManager) {
            throw new ServiceException("无权限审批此补卡申请");
        }

        int result = makeupClockApplicationMapper.approveMakeupClockApplication(id, approverId);
        if (result == 0) {
            throw new ServiceException("补卡申请状态已变化，请刷新后重试");
        }

        if (result > 0) {
            com.ruoyi.system.domain.AttendanceRecord query = new com.ruoyi.system.domain.AttendanceRecord();
            query.setEmployeeId(makeup.getEmployeeId());
            query.setClockType(makeup.getClockType());

            String dateStr = DateUtils.parseDateToStr("yyyy-MM-dd", makeup.getMakeupDate());
            query.setBeginClockTime(dateStr);
            query.setEndClockTime(dateStr);

            List<com.ruoyi.system.domain.AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);

            for (com.ruoyi.system.domain.AttendanceRecord record : records) {
                // 迟到(1)、早退(2)、缺卡(3)、缺勤(4) 均可通过补卡修正为正常(0)
                if (record.getStatus() == 1L || record.getStatus() == 2L || record.getStatus() == 3L || record.getStatus() == 4L) {
                    record.setStatus(0L);
                    record.setCorrectionReason("补卡申请审批通过");
                    record.setCorrectedBy(approverId);
                    record.setCorrectedTime(DateUtils.getNowDate());
                    attendanceRecordMapper.updateAttendanceRecord(record);
                    break;
                }
            }

            // 删除待办任务
            todoTaskService.completeTodo(id, "makeup");

            // 发送审批通知给申请人
            SysUserNotice notice = new SysUserNotice();
            notice.setUserId(makeup.getEmployeeId());
            notice.setTitle("补卡申请审批通知");
            notice.setContent(String.format("您的补卡申请已通过审批。审批人：%s，审批时间：%s",
                approver.getNickName(), DateUtils.getTime()));
            notice.setType("2");
            notice.setStatus("0");
            userNoticeService.insertUserNotice(notice);

            // 获取通知ID用于推送跳转
            Long noticeId = notice.getNoticeId();

            // 发送推送通知
            try {
                pushNotificationService.sendApprovalResultPush(makeup.getEmployeeId(), "通过", "makeup_clock", noticeId, id);
            } catch (Exception e) {
                log.error("[推送通知] 发送补卡审批通过通知失败", e);
            }
        }

        return result;
    }

    /**
     * 审批拒绝补卡申请
     *
     * @param id 补卡申请主键
     * @param approverId 审批人ID
     * @param rejectReason 拒绝原因
     * @return 结果
     */
    @Override
    public int rejectMakeupClockApplication(Long id, Long approverId, String rejectReason)
    {
        MakeupClockApplication makeup = makeupClockApplicationMapper.selectMakeupClockApplicationById(id);
        if (makeup == null) {
            throw new ServiceException("补卡申请不存在");
        }

        SysUser approver = userService.selectUserById(approverId);
        boolean isAdmin = approver.isAdmin();
        boolean isAdminManager = approver.getRoles().stream()
            .anyMatch(role -> "admin_manager".equals(role.getRoleKey()));
        boolean isGeneralManager = approver.getRoles().stream()
            .anyMatch(role -> "general_manager".equals(role.getRoleKey()));

        if (makeup.getIsSpecialApproval() == 1L && !isGeneralManager && !isAdmin) {
            throw new ServiceException("特批申请需要总经理审批");
        }

        if (!isAdmin && !isAdminManager && !isGeneralManager) {
            throw new ServiceException("无权限审批此补卡申请");
        }

        int result = makeupClockApplicationMapper.rejectMakeupClockApplication(id, approverId, rejectReason);
        if (result == 0) {
            throw new ServiceException("补卡申请状态已变化，请刷新后重试");
        }

        if (result > 0) {
            // 删除待办任务
            todoTaskService.completeTodo(id, "makeup");

            SysUserNotice notice = new SysUserNotice();
            notice.setUserId(makeup.getEmployeeId());
            notice.setTitle("补卡申请审批通知");
            notice.setContent(String.format("您的补卡申请已被拒绝。审批人：%s，拒绝原因：%s，审批时间：%s",
                approver.getNickName(), rejectReason, DateUtils.getTime()));
            notice.setType("2");
            notice.setStatus("0");
            userNoticeService.insertUserNotice(notice);

            // 获取通知ID用于推送跳转
            Long noticeId = notice.getNoticeId();

            // 发送推送通知
            try {
                pushNotificationService.sendApprovalResultPush(makeup.getEmployeeId(), "拒绝", "makeup_clock", noticeId, id);
            } catch (Exception e) {
                log.error("[推送通知] 发送补卡审批拒绝通知失败", e);
            }
        }

        return result;
    }

    /**
     * 为审批人创建待办任务
     */
    @Override
    public int rejectExpiredPendingMakeupApplications()
    {
        Date currentMonthStart = Date.from(LocalDate.now().withDayOfMonth(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant());
        List<MakeupClockApplication> expiredApplications =
            makeupClockApplicationMapper.selectExpiredPendingMakeupApplications(currentMonthStart);
        int count = 0;
        for (MakeupClockApplication makeup : expiredApplications) {
            if (autoRejectExpiredMakeup(makeup)) {
                count++;
            }
        }
        if (count > 0) {
            log.info("[补卡自动拒绝] 已自动拒绝{}条跨月待审批补卡申请", count);
        }
        return count;
    }

    private boolean isExpiredPendingMakeup(MakeupClockApplication makeup)
    {
        if (makeup == null || makeup.getMakeupDate() == null || !Long.valueOf(0L).equals(makeup.getStatus())) {
            return false;
        }
        LocalDate makeupDate = makeup.getMakeupDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate currentMonthStart = LocalDate.now().withDayOfMonth(1);
        return makeupDate.isBefore(currentMonthStart);
    }

    private boolean autoRejectExpiredMakeup(MakeupClockApplication makeup)
    {
        if (makeup == null || makeup.getId() == null) {
            return false;
        }
        int result = makeupClockApplicationMapper.rejectExpiredMakeupClockApplication(
            makeup.getId(), EXPIRED_REJECT_REASON);
        if (result == 0) {
            return false;
        }
        todoTaskService.completeTodo(makeup.getId(), "makeup");
        createAutoRejectNotice(makeup);
        return true;
    }

    private void createAutoRejectNotice(MakeupClockApplication makeup)
    {
        SysUserNotice notice = new SysUserNotice();
        notice.setUserId(makeup.getEmployeeId());
        notice.setTitle("补卡申请自动拒绝通知");
        notice.setContent(String.format("您的%s补卡申请已跨月，系统已自动拒绝。",
            DateUtils.parseDateToStr("yyyy-MM-dd", makeup.getMakeupDate())));
        notice.setType("2");
        notice.setStatus("0");
        userNoticeService.insertUserNotice(notice);
    }

    private void createApprovalTodos(MakeupClockApplication makeup)
    {
        List<SysUser> approvers = userService.selectUserList(new SysUser());
        for (SysUser user : approvers) {
            boolean hasApprovalRole = user.getRoles().stream()
                .anyMatch(role -> "admin".equals(role.getRoleKey())
                    || "general_manager".equals(role.getRoleKey())
                    || "admin_manager".equals(role.getRoleKey()));

            if (hasApprovalRole) {
                String title = String.format("%s提交了补卡申请", makeup.getEmployeeName());
                String content = String.format("补卡日期：%s，补卡类型：%s",
                    DateUtils.parseDateToStr("yyyy-MM-dd", makeup.getMakeupDate()),
                    makeup.getClockType() == 1L ? "上班打卡" : "下班打卡");
                todoTaskService.createApprovalTodo(user.getUserId(), user.getNickName(),
                    "makeup", makeup.getId(), title, content);
            }
        }
    }
}
