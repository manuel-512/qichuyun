package com.ruoyi.system.service;

import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.DingTalkAttendanceRaw;
import com.ruoyi.system.domain.DingTalkApprovalRaw;
import com.ruoyi.system.domain.DingTalkSyncLog;
import com.ruoyi.system.domain.DingTalkUserBinding;

public interface IDingTalkAttendanceSyncService
{
    int saveUserBinding(DingTalkUserBinding binding);

    List<DingTalkUserBinding> selectUserBindings(DingTalkUserBinding query);

    DingTalkSyncLog syncAttendanceRecords(Date beginTime, Date endTime, String operator);

    DingTalkSyncLog syncRecentAttendanceRecords();

    DingTalkSyncLog syncApprovalRecords(Date beginTime, Date endTime, String operator);

    DingTalkSyncLog syncRecentApprovalRecords();

    DingTalkSyncLog interpretAttendanceRaw(Date beginTime, Date endTime, String operator);

    DingTalkSyncLog interpretRecentAttendanceRaw();

    DingTalkSyncLog interpretApprovalRaw(Date beginTime, Date endTime, String operator);

    DingTalkSyncLog interpretRecentApprovalRaw();

    List<DingTalkAttendanceRaw> selectAttendanceRawList(DingTalkAttendanceRaw query);

    List<DingTalkApprovalRaw> selectApprovalRawList(DingTalkApprovalRaw query);

    List<DingTalkSyncLog> selectSyncLogs(DingTalkSyncLog query);
}
