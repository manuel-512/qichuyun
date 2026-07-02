package com.ruoyi.quartz.task;

import com.ruoyi.common.utils.spring.SpringUtils;
import org.springframework.stereotype.Component;

/**
 * 考勤自动统计定时任务
 */
@Component("attendanceTask")
public class AttendanceTask {

    /**
     * 每日自动标记缺勤（全量，保留兼容）
     */
    public void markAbsence() {
        invoke("markAbsence");
    }

    /**
     * 上班签到截止后标记缺勤
     */
    public void markMorningAbsence() {
        invoke("markMorningAbsence");
    }

    /**
     * 下班签退截止后标记缺勤
     */
    public void markEveningAbsence() {
        invoke("markEveningAbsence");
    }

    /**
     * 自动拒绝已跨月但仍待审批的补卡申请
     */
    public void rejectExpiredPendingMakeupApplications() {
        invoke("makeupClockApplicationServiceImpl", "rejectExpiredPendingMakeupApplications");
    }

    /**
     * Mark DingTalk H5 track sessions interrupted when heartbeat stops.
     */
    public void markInterruptedTrackSessions() {
        invoke("attendanceTrackServiceImpl", "markInterruptedSessions");
    }

    /**
     * Pull recent DingTalk clock records into local raw sync tables.
     */
    public void syncRecentDingTalkAttendanceRecords() {
        invoke("dingTalkAttendanceSyncServiceImpl", "syncRecentAttendanceRecords");
    }

    /**
     * Pull recent DingTalk approval records into local raw sync tables.
     */
    public void syncRecentDingTalkApprovalRecords() {
        invoke("dingTalkAttendanceSyncServiceImpl", "syncRecentApprovalRecords");
    }

    /**
     * Convert recent DingTalk raw clock records into local attendance records.
     */
    public void interpretRecentDingTalkAttendanceRaw() {
        invoke("dingTalkAttendanceSyncServiceImpl", "interpretRecentAttendanceRaw");
    }

    /**
     * Convert recent DingTalk approval raw records into local leave/day-off/makeup records.
     */
    public void interpretRecentDingTalkApprovalRaw() {
        invoke("dingTalkAttendanceSyncServiceImpl", "interpretRecentApprovalRaw");
    }

    private void invoke(String method) {
        invoke("attendanceAutoMarkServiceImpl", method);
    }

    private void invoke(String beanName, String method) {
        Object service = SpringUtils.getBean(beanName);
        try {
            service.getClass().getMethod(method).invoke(service);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
