package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.DayOffRequest;
import com.ruoyi.system.domain.DingTalkApprovalRaw;
import com.ruoyi.system.domain.DingTalkAttendanceRaw;
import com.ruoyi.system.domain.DingTalkSyncLog;
import com.ruoyi.system.domain.DingTalkUserBinding;
import com.ruoyi.system.domain.LeaveApplication;
import com.ruoyi.system.domain.MakeupClockApplication;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.DayOffRequestMapper;
import com.ruoyi.system.mapper.DingTalkApprovalRawMapper;
import com.ruoyi.system.mapper.DingTalkAttendanceRawMapper;
import com.ruoyi.system.mapper.DingTalkSyncLogMapper;
import com.ruoyi.system.mapper.DingTalkUserBindingMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import com.ruoyi.system.mapper.MakeupClockApplicationMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IDingTalkAttendanceSyncService;
import com.ruoyi.system.service.ISysConfigService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DingTalkAttendanceSyncServiceImpl implements IDingTalkAttendanceSyncService
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final int USER_CHUNK_SIZE = 50;
    private static final long MAX_WINDOW_MILLIS = 7L * 24 * 60 * 60 * 1000;
    private static final Pattern DATE_TIME_PATTERN = Pattern.compile("\\d{4}-\\d{1,2}-\\d{1,2}(?:\\s+\\d{1,2}:\\d{1,2}(?::\\d{1,2})?)?");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("-?\\d+(?:\\.\\d+)?");

    @Autowired
    private DingTalkOpenClient dingTalkOpenClient;

    @Autowired
    private DingTalkUserBindingMapper userBindingMapper;

    @Autowired
    private DingTalkAttendanceRawMapper attendanceRawMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private DingTalkApprovalRawMapper approvalRawMapper;

    @Autowired
    private LeaveApplicationMapper leaveApplicationMapper;

    @Autowired
    private DayOffRequestMapper dayOffRequestMapper;

    @Autowired
    private MakeupClockApplicationMapper makeupClockApplicationMapper;

    @Autowired
    private DingTalkSyncLogMapper syncLogMapper;

    @Autowired
    private ISysConfigService configService;

    @Override
    public int saveUserBinding(DingTalkUserBinding binding)
    {
        if (binding == null || binding.getUserId() == null || StringUtils.isBlank(binding.getDingUserId())) {
            throw new ServiceException("钉钉用户绑定缺少系统用户或 dingUserId");
        }
        if (StringUtils.isBlank(binding.getCorpId())) {
            binding.setCorpId(corpId());
        }
        if (binding.getActiveFlag() == null) {
            binding.setActiveFlag(1);
        }
        binding.setDingUserId(StringUtils.left(binding.getDingUserId().trim(), 128));
        binding.setUnionId(StringUtils.left(StringUtils.trimToNull(binding.getUnionId()), 128));
        binding.setMobile(StringUtils.left(StringUtils.trimToNull(binding.getMobile()), 30));
        binding.setDingName(StringUtils.left(StringUtils.trimToNull(binding.getDingName()), 64));
        return userBindingMapper.upsert(binding);
    }

    @Override
    public List<DingTalkUserBinding> selectUserBindings(DingTalkUserBinding query)
    {
        return userBindingMapper.selectList(query);
    }

    @Override
    @Transactional
    public DingTalkSyncLog syncAttendanceRecords(Date beginTime, Date endTime, String operator)
    {
        validateWindow(beginTime, endTime);
        DingTalkSyncLog log = beginLog("attendance_record", beginTime, endTime, operator);
        int total = 0;
        int success = 0;
        int fail = 0;
        String lastResponse = "";
        try {
            List<DingTalkUserBinding> bindings = userBindingMapper.selectActiveList();
            Map<String, DingTalkUserBinding> bindingMap = new HashMap<>();
            List<String> dingUserIds = new ArrayList<>();
            for (DingTalkUserBinding binding : bindings) {
                if (binding != null && StringUtils.isNotBlank(binding.getDingUserId())) {
                    String dingUserId = binding.getDingUserId().trim();
                    bindingMap.put(dingUserId, binding);
                    dingUserIds.add(dingUserId);
                }
            }
            if (dingUserIds.isEmpty()) {
                throw new ServiceException("没有可同步的钉钉用户绑定");
            }
            for (int i = 0; i < dingUserIds.size(); i += USER_CHUNK_SIZE) {
                List<String> chunk = dingUserIds.subList(i, Math.min(i + USER_CHUNK_SIZE, dingUserIds.size()));
                JsonNode response = dingTalkOpenClient.listAttendanceRecords(chunk, beginTime, endTime);
                lastResponse = StringUtils.left(response.toString(), 4000);
                JsonNode records = resolveRecordArray(response);
                if (records == null || !records.isArray()) {
                    continue;
                }
                for (JsonNode item : records) {
                    total++;
                    try {
                        DingTalkAttendanceRaw record = buildAttendanceRaw(item, bindingMap, log.getId());
                        attendanceRawMapper.upsert(record);
                        success++;
                    } catch (Exception e) {
                        fail++;
                    }
                }
            }
            finishLog(log, DingTalkSyncLog.STATUS_SUCCESS, total, success, fail, lastResponse, null);
        } catch (Exception e) {
            finishLog(log, DingTalkSyncLog.STATUS_FAILED, total, success, fail, lastResponse, e.getMessage());
            if (e instanceof ServiceException) {
                throw (ServiceException) e;
            }
            throw new ServiceException("钉钉考勤同步失败: " + e.getMessage());
        }
        return syncLogMapper.selectById(log.getId());
    }

    @Override
    public DingTalkSyncLog syncRecentAttendanceRecords()
    {
        int minutes = intConfig("dingtalk_attendance_sync_recent_minutes", 180);
        Date end = DateUtils.getNowDate();
        Date begin = new Date(end.getTime() - Math.max(10, minutes) * 60L * 1000L);
        return syncAttendanceRecords(begin, end, "system");
    }

    @Override
    @Transactional
    public DingTalkSyncLog syncApprovalRecords(Date beginTime, Date endTime, String operator)
    {
        validateWindow(beginTime, endTime);
        DingTalkSyncLog log = beginLog("approval", beginTime, endTime, operator);
        int total = 0;
        int success = 0;
        int fail = 0;
        String lastResponse = "";
        try {
            Set<String> processCodes = approvalProcessCodes();
            if (processCodes.isEmpty()) {
                throw new ServiceException("未配置钉钉审批流程码");
            }
            for (String processCode : processCodes) {
                long cursor = 0L;
                boolean more = true;
                while (more) {
                    JsonNode listResponse = dingTalkOpenClient.listApprovalInstanceIds(processCode, beginTime, endTime, cursor, 20);
                    lastResponse = StringUtils.left(listResponse.toString(), 4000);
                    JsonNode idArray = resolveApprovalIdArray(listResponse);
                    if (idArray == null || !idArray.isArray() || idArray.isEmpty()) {
                        break;
                    }
                    for (JsonNode idNode : idArray) {
                        total++;
                        try {
                            String instanceId = idNode.asText("");
                            JsonNode detailResponse = dingTalkOpenClient.getApprovalInstance(instanceId);
                            lastResponse = StringUtils.left(detailResponse.toString(), 4000);
                            DingTalkApprovalRaw raw = buildApprovalRaw(detailResponse, processCode, log.getId());
                            approvalRawMapper.upsert(raw);
                            success++;
                        } catch (Exception e) {
                            fail++;
                        }
                    }
                    long nextCursor = resolveNextCursor(listResponse);
                    more = nextCursor > cursor;
                    cursor = nextCursor;
                }
            }
            finishLog(log, DingTalkSyncLog.STATUS_SUCCESS, total, success, fail, lastResponse, null);
        } catch (Exception e) {
            finishLog(log, DingTalkSyncLog.STATUS_FAILED, total, success, fail, lastResponse, e.getMessage());
            if (e instanceof ServiceException) {
                throw (ServiceException) e;
            }
            throw new ServiceException("钉钉审批同步失败: " + e.getMessage());
        }
        return syncLogMapper.selectById(log.getId());
    }

    @Override
    public DingTalkSyncLog syncRecentApprovalRecords()
    {
        int minutes = intConfig("dingtalk_approval_sync_recent_minutes", 24 * 60);
        Date end = DateUtils.getNowDate();
        Date begin = new Date(end.getTime() - Math.max(10, minutes) * 60L * 1000L);
        return syncApprovalRecords(begin, end, "system");
    }

    @Override
    @Transactional
    public DingTalkSyncLog interpretAttendanceRaw(Date beginTime, Date endTime, String operator)
    {
        validateWindow(beginTime, endTime);
        DingTalkSyncLog log = beginLog("attendance_interpret", beginTime, endTime, operator);
        int total = 0;
        int success = 0;
        int fail = 0;
        try {
            DingTalkAttendanceRaw query = new DingTalkAttendanceRaw();
            query.setBeginWorkDate(DateUtils.parseDateToStr("yyyy-MM-dd", beginTime));
            query.setEndWorkDate(DateUtils.parseDateToStr("yyyy-MM-dd", endTime));
            List<DingTalkAttendanceRaw> raws = attendanceRawMapper.selectList(query);
            for (DingTalkAttendanceRaw raw : raws) {
                if (raw == null || "success".equals(raw.getInterpretStatus())) {
                    continue;
                }
                total++;
                try {
                    AttendanceRecord record = buildLocalAttendanceRecord(raw);
                    AttendanceRecord existing = attendanceRecordMapper.selectByEmployeeAndRequestId(
                        record.getEmployeeId(), record.getClockRequestId());
                    if (existing == null) {
                        attendanceRecordMapper.insertAttendanceRecord(record);
                    } else {
                        record.setId(existing.getId());
                        attendanceRecordMapper.updateAttendanceRecord(record);
                    }
                    raw.setLocalRecordId(record.getId());
                    raw.setInterpretStatus("success");
                    raw.setInterpretError(null);
                    attendanceRawMapper.updateInterpretResult(raw);
                    success++;
                } catch (Exception e) {
                    raw.setInterpretStatus("failed");
                    raw.setInterpretError(StringUtils.left(e.getMessage(), 1000));
                    attendanceRawMapper.updateInterpretResult(raw);
                    fail++;
                }
            }
            finishLog(log, DingTalkSyncLog.STATUS_SUCCESS, total, success, fail, "", null);
        } catch (Exception e) {
            finishLog(log, DingTalkSyncLog.STATUS_FAILED, total, success, fail, "", e.getMessage());
            if (e instanceof ServiceException) {
                throw (ServiceException) e;
            }
            throw new ServiceException("钉钉打卡解释失败: " + e.getMessage());
        }
        return syncLogMapper.selectById(log.getId());
    }

    @Override
    public DingTalkSyncLog interpretRecentAttendanceRaw()
    {
        int minutes = intConfig("dingtalk_attendance_sync_recent_minutes", 180);
        Date end = DateUtils.getNowDate();
        Date begin = new Date(end.getTime() - Math.max(10, minutes) * 60L * 1000L);
        return interpretAttendanceRaw(begin, end, "system");
    }

    @Override
    @Transactional
    public DingTalkSyncLog interpretApprovalRaw(Date beginTime, Date endTime, String operator)
    {
        validateWindow(beginTime, endTime);
        DingTalkSyncLog log = beginLog("approval_interpret", beginTime, endTime, operator);
        int total = 0;
        int success = 0;
        int fail = 0;
        try {
            DingTalkApprovalRaw query = new DingTalkApprovalRaw();
            query.setBeginStartTime(DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", beginTime));
            query.setEndStartTime(DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", endTime));
            List<DingTalkApprovalRaw> raws = approvalRawMapper.selectList(query);
            for (DingTalkApprovalRaw raw : raws) {
                if (raw == null || "success".equals(raw.getInterpretStatus())) {
                    continue;
                }
                total++;
                try {
                    String bizType = resolveApprovalBizType(raw);
                    if (StringUtils.isBlank(bizType)) {
                        throw new ServiceException("未配置或无法识别审批类型: " + raw.getProcessCode() + "/" + raw.getTitle());
                    }
                    Long localId = saveApprovalBiz(raw, bizType);
                    raw.setLocalBizType(bizType);
                    raw.setLocalBizId(localId);
                    raw.setInterpretStatus("success");
                    raw.setInterpretError(null);
                    approvalRawMapper.updateInterpretResult(raw);
                    success++;
                } catch (Exception e) {
                    raw.setInterpretStatus("failed");
                    raw.setInterpretError(StringUtils.left(e.getMessage(), 1000));
                    approvalRawMapper.updateInterpretResult(raw);
                    fail++;
                }
            }
            finishLog(log, DingTalkSyncLog.STATUS_SUCCESS, total, success, fail, "", null);
        } catch (Exception e) {
            finishLog(log, DingTalkSyncLog.STATUS_FAILED, total, success, fail, "", e.getMessage());
            if (e instanceof ServiceException) {
                throw (ServiceException) e;
            }
            throw new ServiceException("钉钉审批解释失败: " + e.getMessage());
        }
        return syncLogMapper.selectById(log.getId());
    }

    @Override
    public DingTalkSyncLog interpretRecentApprovalRaw()
    {
        int minutes = intConfig("dingtalk_approval_interpret_recent_minutes", 24 * 60);
        Date end = DateUtils.getNowDate();
        Date begin = new Date(end.getTime() - Math.max(10, minutes) * 60L * 1000L);
        return interpretApprovalRaw(begin, end, "system");
    }

    @Override
    public List<DingTalkAttendanceRaw> selectAttendanceRawList(DingTalkAttendanceRaw query)
    {
        return attendanceRawMapper.selectList(query);
    }

    @Override
    public List<DingTalkApprovalRaw> selectApprovalRawList(DingTalkApprovalRaw query)
    {
        return approvalRawMapper.selectList(query);
    }

    @Override
    public List<DingTalkSyncLog> selectSyncLogs(DingTalkSyncLog query)
    {
        return syncLogMapper.selectList(query);
    }

    private DingTalkSyncLog beginLog(String syncType, Date beginTime, Date endTime, String operator)
    {
        DingTalkSyncLog log = new DingTalkSyncLog();
        log.setSyncType(syncType);
        log.setStatus(DingTalkSyncLog.STATUS_RUNNING);
        log.setWindowStart(beginTime);
        log.setWindowEnd(endTime);
        log.setTotalCount(0);
        log.setSuccessCount(0);
        log.setFailCount(0);
        log.setCreateBy(StringUtils.left(StringUtils.defaultIfBlank(operator, "system"), 64));
        log.setRequestPayload(StringUtils.left("{\"beginTime\":\"" + DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", beginTime)
            + "\",\"endTime\":\"" + DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", endTime) + "\"}", 4000));
        syncLogMapper.insert(log);
        return log;
    }

    private void finishLog(DingTalkSyncLog log, String status, int total, int success, int fail, String response, String error)
    {
        log.setStatus(status);
        log.setTotalCount(total);
        log.setSuccessCount(success);
        log.setFailCount(fail);
        log.setResponsePayload(StringUtils.left(response, 4000));
        log.setErrorMessage(StringUtils.left(error, 1000));
        syncLogMapper.update(log);
    }

    private DingTalkAttendanceRaw buildAttendanceRaw(JsonNode item, Map<String, DingTalkUserBinding> bindingMap, Long logId)
    {
        String dingUserId = text(item, "userId", "userid", "dingUserId");
        DingTalkUserBinding binding = bindingMap.get(dingUserId);
        DingTalkAttendanceRaw record = new DingTalkAttendanceRaw();
        record.setCorpId(corpId());
        record.setDingUserId(StringUtils.left(dingUserId, 128));
        record.setUserId(binding == null ? null : binding.getUserId());
        record.setCheckType(StringUtils.left(text(item, "checkType"), 32));
        record.setSourceType(StringUtils.left(text(item, "sourceType"), 32));
        record.setTimeResult(StringUtils.left(text(item, "timeResult"), 32));
        record.setLocationResult(StringUtils.left(text(item, "locationResult"), 32));
        record.setApproveId(StringUtils.left(text(item, "approveId"), 128));
        record.setProcInstId(StringUtils.left(text(item, "procInstId"), 128));
        record.setUserCheckTime(dateMillis(item, "userCheckTime"));
        record.setBaseCheckTime(dateMillis(item, "baseCheckTime"));
        record.setWorkDate(dateMillis(item, "workDate"));
        record.setGpsLat(decimal(item, "userLatitude", "latitude", "lat"));
        record.setGpsLng(decimal(item, "userLongitude", "longitude", "lng"));
        record.setAddress(StringUtils.left(text(item, "userAddress", "address"), 500));
        record.setDeviceId(StringUtils.left(text(item, "deviceId"), 128));
        record.setSyncLogId(logId);
        record.setRawPayload(StringUtils.left(item.toString(), 4000));
        record.setRecordKey(recordKey(record));
        return record;
    }

    private DingTalkApprovalRaw buildApprovalRaw(JsonNode response, String fallbackProcessCode, Long logId)
    {
        JsonNode instance = resolveApprovalInstance(response);
        String instanceId = text(instance, "process_instance_id", "processInstanceId");
        String dingUserId = text(instance, "originator_userid", "originator_user_id", "userid", "userId");
        DingTalkUserBinding binding = StringUtils.isBlank(dingUserId) ? null
            : userBindingMapper.selectByDingUserId(corpId(), dingUserId);

        DingTalkApprovalRaw raw = new DingTalkApprovalRaw();
        raw.setCorpId(corpId());
        raw.setProcessInstanceId(StringUtils.left(instanceId, 128));
        raw.setProcessCode(StringUtils.left(StringUtils.defaultIfBlank(text(instance, "process_code", "processCode"), fallbackProcessCode), 128));
        raw.setTitle(StringUtils.left(text(instance, "title", "process_instance_title", "processInstanceTitle"), 200));
        raw.setDingUserId(StringUtils.left(dingUserId, 128));
        raw.setUserId(binding == null ? null : binding.getUserId());
        raw.setStatus(StringUtils.left(text(instance, "status"), 32));
        raw.setResult(StringUtils.left(text(instance, "result"), 32));
        raw.setStartTime(dateMillis(instance, "create_time"));
        if (raw.getStartTime() == null) {
            raw.setStartTime(dateMillis(instance, "start_time"));
        }
        raw.setFinishTime(dateMillis(instance, "finish_time"));
        raw.setSyncLogId(logId);
        raw.setRawPayload(StringUtils.left(instance.toString(), 4000));
        return raw;
    }

    private JsonNode resolveApprovalInstance(JsonNode response)
    {
        if (response == null) {
            return OBJECT_MAPPER.createObjectNode();
        }
        if (response.path("process_instance").isObject()) {
            return response.path("process_instance");
        }
        if (response.path("result").path("process_instance").isObject()) {
            return response.path("result").path("process_instance");
        }
        if (response.path("result").isObject()) {
            return response.path("result");
        }
        return response;
    }

    private JsonNode resolveApprovalIdArray(JsonNode response)
    {
        if (response == null) {
            return null;
        }
        if (response.path("result").path("list").isArray()) {
            return response.path("result").path("list");
        }
        if (response.path("result").path("listid").isArray()) {
            return response.path("result").path("listid");
        }
        if (response.path("result").isArray()) {
            return response.path("result");
        }
        return null;
    }

    private long resolveNextCursor(JsonNode response)
    {
        if (response == null) {
            return 0L;
        }
        JsonNode result = response.path("result");
        if (result.has("next_cursor")) {
            return result.path("next_cursor").asLong(0L);
        }
        if (result.has("nextCursor")) {
            return result.path("nextCursor").asLong(0L);
        }
        return 0L;
    }

    private AttendanceRecord buildLocalAttendanceRecord(DingTalkAttendanceRaw raw)
    {
        if (raw.getUserId() == null) {
            throw new ServiceException("钉钉用户未绑定本地员工: " + raw.getDingUserId());
        }
        if (raw.getUserCheckTime() == null) {
            throw new ServiceException("钉钉打卡记录缺少 userCheckTime");
        }
        Long clockType = resolveClockType(raw.getCheckType());
        if (clockType == null) {
            throw new ServiceException("钉钉打卡类型无法识别: " + raw.getCheckType());
        }
        SysUser user = sysUserMapper.selectUserById(raw.getUserId());
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(raw.getUserId());
        record.setEmployeeName(resolveEmployeeName(user));
        if (user != null) {
            SysDept dept = user.getDept();
            record.setDeptId(user.getDeptId());
            if (dept != null) {
                record.setDeptId(dept.getDeptId());
                record.setDeptName(dept.getDeptName());
            }
        }
        record.setClockType(clockType);
        record.setAttendanceType(resolveAttendanceType(raw));
        record.setClockTime(raw.getUserCheckTime());
        record.setGpsLat(raw.getGpsLat());
        record.setGpsLng(raw.getGpsLng());
        record.setAddress(StringUtils.left(raw.getAddress(), 500));
        record.setIsFieldWork(Long.valueOf(2L).equals(record.getAttendanceType()) ? 1L : 0L);
        record.setStatus(resolveLocalStatus(raw, clockType));
        record.setClockRequestId("dingtalk:" + raw.getRecordKey());
        record.setRiskLevel("low");
        record.setAbnormalProcessStatus("none");
        record.setRemark(buildLocalRemark(raw));
        record.setCreateTime(DateUtils.getNowDate());
        record.setUpdateTime(DateUtils.getNowDate());
        return record;
    }

    private Long resolveClockType(String checkType)
    {
        if ("OnDuty".equalsIgnoreCase(checkType) || "OnDutyCheck".equalsIgnoreCase(checkType)) {
            return 1L;
        }
        if ("OffDuty".equalsIgnoreCase(checkType) || "OffDutyCheck".equalsIgnoreCase(checkType)) {
            return 2L;
        }
        return null;
    }

    private Long resolveAttendanceType(DingTalkAttendanceRaw raw)
    {
        String location = StringUtils.defaultString(raw.getLocationResult());
        String source = StringUtils.defaultString(raw.getSourceType());
        if (StringUtils.containsIgnoreCase(location, "Outside")
            || StringUtils.containsIgnoreCase(location, "NotSigned")
            || StringUtils.containsIgnoreCase(source, "Outside")) {
            return 2L;
        }
        return 1L;
    }

    private Long resolveLocalStatus(DingTalkAttendanceRaw raw, Long clockType)
    {
        String result = StringUtils.defaultString(raw.getTimeResult());
        if (StringUtils.equalsAnyIgnoreCase(result, "Normal")) {
            return 0L;
        }
        if (StringUtils.equalsAnyIgnoreCase(result, "Late", "SeriousLate")
            && Long.valueOf(1L).equals(clockType)) {
            return 1L;
        }
        if (StringUtils.equalsAnyIgnoreCase(result, "Early")
            && Long.valueOf(2L).equals(clockType)) {
            return 2L;
        }
        if (StringUtils.equalsAnyIgnoreCase(result, "Absenteeism")) {
            return 4L;
        }
        if (StringUtils.equalsAnyIgnoreCase(result, "NotSigned")) {
            return 3L;
        }
        return 0L;
    }

    private String resolveEmployeeName(SysUser user)
    {
        if (user == null) {
            return "";
        }
        return StringUtils.defaultIfBlank(user.getNickName(), user.getUserName());
    }

    private String buildLocalRemark(DingTalkAttendanceRaw raw)
    {
        return StringUtils.left("DingTalk sync: rawId=" + raw.getId()
            + ", checkType=" + StringUtils.defaultString(raw.getCheckType())
            + ", timeResult=" + StringUtils.defaultString(raw.getTimeResult())
            + ", locationResult=" + StringUtils.defaultString(raw.getLocationResult())
            + ", sourceType=" + StringUtils.defaultString(raw.getSourceType()), 500);
    }

    private Long saveApprovalBiz(DingTalkApprovalRaw raw, String bizType)
    {
        SysUser user = resolveApprovalUser(raw);
        Map<String, String> form = parseApprovalForm(raw.getRawPayload());
        if ("leave".equals(bizType)) {
            LeaveApplication leave = buildLeaveApplication(raw, user, form);
            leaveApplicationMapper.insertLeaveApplication(leave);
            return leave.getId();
        }
        if ("day_off".equals(bizType)) {
            DayOffRequest dayOff = buildDayOffRequest(raw, user, form);
            dayOffRequestMapper.insertDayOffRequest(dayOff);
            return dayOff.getId();
        }
        if ("makeup".equals(bizType)) {
            MakeupClockApplication makeup = buildMakeupClockApplication(raw, user, form);
            makeupClockApplicationMapper.insertMakeupClockApplication(makeup);
            return makeup.getId();
        }
        throw new ServiceException("不支持的审批业务类型: " + bizType);
    }

    private LeaveApplication buildLeaveApplication(DingTalkApprovalRaw raw, SysUser user, Map<String, String> form)
    {
        Date start = firstDate(form, "开始", "开始时间", "请假开始");
        Date end = firstDate(form, "结束", "结束时间", "请假结束");
        if (start == null) {
            start = raw.getStartTime();
        }
        if (end == null) {
            end = start;
        }
        LeaveApplication leave = new LeaveApplication();
        fillEmployee(leave, user);
        leave.setLeaveType(resolveLeaveType(firstText(form, "请假类型", "假期类型", "类型")));
        leave.setStartTime(start);
        leave.setEndTime(end);
        leave.setLeaveDays(resolveDays(firstText(form, "时长", "天数", "请假天数"), start, end));
        leave.setStartPeriod(resolveLeavePeriod(firstText(form, "开始时段", "时段", "上午", "下午")));
        leave.setEndPeriod(resolveLeavePeriod(firstText(form, "结束时段", "时段", "上午", "下午")));
        leave.setIsPaid(isPaidLeave(leave.getLeaveType()) ? 1L : 0L);
        leave.setReason(StringUtils.left(firstText(form, "原因", "事由", "说明", "备注"), 500));
        leave.setApplyTime(raw.getStartTime());
        leave.setApproveTime(raw.getFinishTime());
        leave.setStatus(resolveLeaveStatus(raw));
        leave.setRejectReason(resolveRejectReason(raw));
        leave.setApprovalLevel(2);
        leave.setApprovalComment(StringUtils.left("DingTalk approval: " + raw.getProcessInstanceId(), 500));
        leave.setRemark(approvalRemark(raw));
        leave.setCreateBy("dingtalk");
        leave.setCreateTime(DateUtils.getNowDate());
        return leave;
    }

    private DayOffRequest buildDayOffRequest(DingTalkApprovalRaw raw, SysUser user, Map<String, String> form)
    {
        Date start = firstDate(form, "开始", "调休日期", "调休开始");
        Date end = firstDate(form, "结束", "调休结束");
        if (start == null) {
            start = raw.getStartTime();
        }
        if (end == null) {
            end = start;
        }
        BigDecimal days = resolveDays(firstText(form, "时长", "天数", "调休天数"), start, end);
        DayOffRequest dayOff = new DayOffRequest();
        fillEmployee(dayOff, user);
        dayOff.setDayOffDate(start);
        dayOff.setDayOffEndDate(end);
        dayOff.setDayOffDays(days);
        dayOff.setDayOffType(days.compareTo(BigDecimal.ONE) < 0 ? 2 : 1);
        dayOff.setQuotaType(resolveQuotaType(firstText(form, "额度", "调休类型", "假期类型")));
        dayOff.setReason(StringUtils.left(firstText(form, "原因", "事由", "说明", "备注"), 500));
        dayOff.setStatus(resolveIntApprovalStatus(raw));
        dayOff.setApplyType(1);
        dayOff.setApproveTime(raw.getFinishTime());
        dayOff.setApproveRemark(StringUtils.left("DingTalk approval: " + raw.getProcessInstanceId(), 500));
        dayOff.setStartPeriod(resolveDayOffPeriod(firstText(form, "开始时段", "时段", "上午", "下午")));
        dayOff.setEndPeriod(resolveDayOffPeriod(firstText(form, "结束时段", "时段", "上午", "下午")));
        dayOff.setRemark(approvalRemark(raw));
        dayOff.setCreateBy("dingtalk");
        dayOff.setCreateTime(DateUtils.getNowDate());
        return dayOff;
    }

    private MakeupClockApplication buildMakeupClockApplication(DingTalkApprovalRaw raw, SysUser user, Map<String, String> form)
    {
        Date makeupTime = firstDate(form, "补卡时间", "打卡时间", "漏打卡时间", "补卡日期");
        if (makeupTime == null) {
            makeupTime = raw.getStartTime();
        }
        MakeupClockApplication makeup = new MakeupClockApplication();
        fillEmployee(makeup, user);
        makeup.setMakeupDate(startOfDay(makeupTime));
        makeup.setMakeupTime(makeupTime == null ? null : DateUtils.parseDateToStr("HH:mm:ss", makeupTime));
        makeup.setClockType(resolveMakeupClockType(firstText(form, "打卡类型", "补卡类型", "上班", "下班"), makeupTime));
        makeup.setReason(StringUtils.left(firstText(form, "原因", "事由", "说明", "备注"), 500));
        makeup.setApplyTime(raw.getStartTime());
        makeup.setMonthCount(0L);
        makeup.setIsSpecialApproval(0L);
        makeup.setIsApprovedAsSpecial(0L);
        makeup.setApproveTime(raw.getFinishTime());
        makeup.setStatus(resolveLongApprovalStatus(raw));
        makeup.setRejectReason(resolveRejectReason(raw));
        makeup.setRemark(approvalRemark(raw));
        makeup.setCreateBy("dingtalk");
        makeup.setCreateTime(DateUtils.getNowDate());
        return makeup;
    }

    private SysUser resolveApprovalUser(DingTalkApprovalRaw raw)
    {
        Long userId = raw.getUserId();
        if (userId == null && StringUtils.isNotBlank(raw.getDingUserId())) {
            DingTalkUserBinding binding = userBindingMapper.selectByDingUserId(corpId(), raw.getDingUserId());
            userId = binding == null ? null : binding.getUserId();
        }
        if (userId == null) {
            throw new ServiceException("钉钉审批发起人未绑定本地员工: " + raw.getDingUserId());
        }
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("本地员工不存在: " + userId);
        }
        return user;
    }

    private String resolveApprovalBizType(DingTalkApprovalRaw raw)
    {
        String processCode = StringUtils.trimToEmpty(raw.getProcessCode());
        if (containsConfigCode("dingtalk_leave_process_codes", processCode)
            || StringUtils.contains(raw.getTitle(), "请假")) {
            return "leave";
        }
        if (containsConfigCode("dingtalk_dayoff_process_codes", processCode)
            || StringUtils.contains(raw.getTitle(), "调休")) {
            return "day_off";
        }
        if (containsConfigCode("dingtalk_makeup_process_codes", processCode)
            || StringUtils.contains(raw.getTitle(), "补卡")) {
            return "makeup";
        }
        return "";
    }

    private Map<String, String> parseApprovalForm(String rawPayload)
    {
        Map<String, String> form = new HashMap<>();
        if (StringUtils.isBlank(rawPayload)) {
            return form;
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(rawPayload);
            collectFormValues(root, form);
        } catch (Exception ignored) {
        }
        return form;
    }

    private void collectFormValues(JsonNode node, Map<String, String> form)
    {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                collectFormValues(item, form);
            }
            return;
        }
        if (node.isObject()) {
            if (node.has("name") && node.has("value")) {
                String name = node.path("name").asText("");
                String value = node.path("value").asText("");
                if (StringUtils.isNotBlank(name) && StringUtils.isNotBlank(value)) {
                    form.put(name, value);
                }
            }
            node.fields().forEachRemaining(entry -> collectFormValues(entry.getValue(), form));
        }
    }

    private String firstText(Map<String, String> form, String... keys)
    {
        if (form == null || form.isEmpty()) {
            return "";
        }
        for (String key : keys) {
            for (Map.Entry<String, String> entry : form.entrySet()) {
                if (StringUtils.containsIgnoreCase(entry.getKey(), key)
                    || StringUtils.containsIgnoreCase(entry.getValue(), key)) {
                    return StringUtils.trimToEmpty(entry.getValue());
                }
            }
        }
        return "";
    }

    private Date firstDate(Map<String, String> form, String... keys)
    {
        String text = firstText(form, keys);
        if (StringUtils.isBlank(text)) {
            return null;
        }
        Matcher matcher = DATE_TIME_PATTERN.matcher(text.replace('/', '-'));
        if (!matcher.find()) {
            return null;
        }
        String value = matcher.group();
        if (value.length() == 10) {
            value += " 00:00:00";
        } else if (value.length() == 16) {
            value += ":00";
        }
        return DateUtils.parseDate(value);
    }

    private BigDecimal resolveDays(String text, Date start, Date end)
    {
        if (StringUtils.isNotBlank(text)) {
            Matcher matcher = NUMBER_PATTERN.matcher(text);
            if (matcher.find()) {
                try {
                    return new BigDecimal(matcher.group());
                } catch (Exception ignored) {
                }
            }
        }
        if (start != null && end != null) {
            LocalDate s = start.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate e = end.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            long days = java.time.temporal.ChronoUnit.DAYS.between(s, e) + 1;
            return BigDecimal.valueOf(Math.max(1, days));
        }
        return BigDecimal.ONE;
    }

    private void fillEmployee(LeaveApplication target, SysUser user)
    {
        target.setEmployeeId(user.getUserId());
        target.setEmployeeName(resolveEmployeeName(user));
        fillDept(target, user);
    }

    private void fillEmployee(DayOffRequest target, SysUser user)
    {
        target.setEmployeeId(user.getUserId());
        target.setEmployeeName(resolveEmployeeName(user));
        target.setDeptId(user.getDeptId());
        if (user.getDept() != null) {
            target.setDeptId(user.getDept().getDeptId());
            target.setDeptName(user.getDept().getDeptName());
        }
    }

    private void fillEmployee(MakeupClockApplication target, SysUser user)
    {
        target.setEmployeeId(user.getUserId());
        target.setEmployeeName(resolveEmployeeName(user));
        target.setDeptId(user.getDeptId());
        if (user.getDept() != null) {
            target.setDeptId(user.getDept().getDeptId());
            target.setDeptName(user.getDept().getDeptName());
        }
    }

    private void fillDept(LeaveApplication target, SysUser user)
    {
        target.setDeptId(user.getDeptId());
        if (user.getDept() != null) {
            target.setDeptId(user.getDept().getDeptId());
            target.setDeptName(user.getDept().getDeptName());
        }
    }

    private Long resolveLeaveType(String text)
    {
        if (StringUtils.contains(text, "病")) return 1L;
        if (StringUtils.contains(text, "年")) return 3L;
        if (StringUtils.contains(text, "婚")) return 4L;
        if (StringUtils.contains(text, "产")) return 5L;
        return 2L;
    }

    private boolean isPaidLeave(Long leaveType)
    {
        return Long.valueOf(3L).equals(leaveType)
            || Long.valueOf(4L).equals(leaveType)
            || Long.valueOf(5L).equals(leaveType);
    }

    private Integer resolveLeavePeriod(String text)
    {
        if (StringUtils.contains(text, "上午")) return 1;
        if (StringUtils.contains(text, "下午")) return 2;
        return 3;
    }

    private Integer resolveDayOffPeriod(String text)
    {
        if (StringUtils.contains(text, "下午")) return 2;
        return 1;
    }

    private Integer resolveQuotaType(String text)
    {
        return StringUtils.contains(text, "法定") || StringUtils.contains(text, "带薪") ? 2 : 1;
    }

    private Long resolveMakeupClockType(String text, Date makeupTime)
    {
        if (StringUtils.contains(text, "下班")) return 2L;
        if (StringUtils.contains(text, "上班")) return 1L;
        if (makeupTime == null) return 1L;
        int hour = makeupTime.toInstant().atZone(ZoneId.systemDefault()).getHour();
        return hour >= 12 ? 2L : 1L;
    }

    private Long resolveLeaveStatus(DingTalkApprovalRaw raw)
    {
        if (isApproved(raw)) return 1L;
        if (isRejected(raw)) return 2L;
        if (isCanceled(raw)) return 3L;
        return 0L;
    }

    private Integer resolveIntApprovalStatus(DingTalkApprovalRaw raw)
    {
        if (isApproved(raw)) return 1;
        if (isRejected(raw) || isCanceled(raw)) return 2;
        return 0;
    }

    private Long resolveLongApprovalStatus(DingTalkApprovalRaw raw)
    {
        return Long.valueOf(resolveIntApprovalStatus(raw));
    }

    private boolean isApproved(DingTalkApprovalRaw raw)
    {
        return StringUtils.equalsAnyIgnoreCase(raw.getResult(), "agree", "同意", "approved", "pass")
            || StringUtils.equalsAnyIgnoreCase(raw.getStatus(), "COMPLETED", "completed")
            && !isRejected(raw);
    }

    private boolean isRejected(DingTalkApprovalRaw raw)
    {
        return StringUtils.equalsAnyIgnoreCase(raw.getResult(), "refuse", "拒绝", "reject", "rejected");
    }

    private boolean isCanceled(DingTalkApprovalRaw raw)
    {
        return StringUtils.equalsAnyIgnoreCase(raw.getStatus(), "CANCELED", "cancel", "canceled", "terminated");
    }

    private String resolveRejectReason(DingTalkApprovalRaw raw)
    {
        return isRejected(raw) ? StringUtils.left("DingTalk rejected: " + raw.getProcessInstanceId(), 500) : null;
    }

    private String approvalRemark(DingTalkApprovalRaw raw)
    {
        return StringUtils.left("DingTalk approval: instance=" + raw.getProcessInstanceId()
            + ", processCode=" + StringUtils.defaultString(raw.getProcessCode())
            + ", result=" + StringUtils.defaultString(raw.getResult())
            + ", status=" + StringUtils.defaultString(raw.getStatus()), 500);
    }

    private boolean containsConfigCode(String key, String processCode)
    {
        if (StringUtils.isBlank(processCode)) {
            return false;
        }
        Set<String> codes = splitConfig(configService.selectConfigByKey(key));
        return codes.contains(processCode.trim());
    }

    private Set<String> splitConfig(String value)
    {
        Set<String> items = new HashSet<>();
        if (StringUtils.isBlank(value)) {
            return items;
        }
        for (String item : value.split(",")) {
            String clean = StringUtils.trimToEmpty(item);
            if (StringUtils.isNotBlank(clean)) {
                items.add(clean);
            }
        }
        return items;
    }

    private Set<String> approvalProcessCodes()
    {
        Set<String> codes = new HashSet<>();
        codes.addAll(splitConfig(configService.selectConfigByKey("dingtalk_leave_process_codes")));
        codes.addAll(splitConfig(configService.selectConfigByKey("dingtalk_dayoff_process_codes")));
        codes.addAll(splitConfig(configService.selectConfigByKey("dingtalk_makeup_process_codes")));
        return codes;
    }

    private Date startOfDay(Date date)
    {
        if (date == null) {
            return null;
        }
        LocalDate localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private JsonNode resolveRecordArray(JsonNode response)
    {
        if (response == null) {
            return null;
        }
        if (response.path("recordresult").isArray()) {
            return response.path("recordresult");
        }
        if (response.path("result").isArray()) {
            return response.path("result");
        }
        if (response.path("result").path("recordresult").isArray()) {
            return response.path("result").path("recordresult");
        }
        return null;
    }

    private String recordKey(DingTalkAttendanceRaw record)
    {
        String text = StringUtils.defaultString(record.getCorpId()) + "|"
            + StringUtils.defaultString(record.getDingUserId()) + "|"
            + StringUtils.defaultString(record.getCheckType()) + "|"
            + millis(record.getUserCheckTime()) + "|"
            + millis(record.getBaseCheckTime());
        return sha256(text);
    }

    private void validateWindow(Date beginTime, Date endTime)
    {
        if (beginTime == null || endTime == null || !beginTime.before(endTime)) {
            throw new ServiceException("同步时间范围不正确");
        }
        if (endTime.getTime() - beginTime.getTime() > MAX_WINDOW_MILLIS) {
            throw new ServiceException("钉钉打卡明细同步窗口请控制在7天内");
        }
    }

    private String corpId()
    {
        return StringUtils.defaultIfBlank(configService.selectConfigByKey("dingtalk_corp_id"), "default");
    }

    private int intConfig(String key, int fallback)
    {
        String value = configService.selectConfigByKey(key);
        try {
            return StringUtils.isBlank(value) ? fallback : Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private Date dateMillis(JsonNode node, String field)
    {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isNumber()) {
            long millis = value.asLong();
            return millis <= 0 ? null : new Date(millis);
        }
        String text = value.asText("");
        if (StringUtils.isBlank(text)) {
            return null;
        }
        try {
            long millis = Long.parseLong(text);
            return millis <= 0 ? null : new Date(millis);
        } catch (Exception ignored) {
            return DateUtils.parseDate(text);
        }
    }

    private BigDecimal decimal(JsonNode node, String... fields)
    {
        String value = text(node, fields);
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (Exception e) {
            return null;
        }
    }

    private String text(JsonNode node, String... fields)
    {
        if (node == null || fields == null) {
            return "";
        }
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value != null && !value.isNull() && StringUtils.isNotBlank(value.asText())) {
                return value.asText();
            }
        }
        return "";
    }

    private long millis(Date date)
    {
        return date == null ? 0L : date.getTime();
    }

    private String sha256(String value)
    {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte b : bytes) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception e) {
            return StringUtils.left(value, 128);
        }
    }
}
