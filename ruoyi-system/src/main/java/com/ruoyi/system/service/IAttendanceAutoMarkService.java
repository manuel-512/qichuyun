package com.ruoyi.system.service;

/**
 * 考勤自动标记Service接口
 */
public interface IAttendanceAutoMarkService {
    /**
     * 自动标记缺勤（全量，保留兼容）
     */
    void markAbsence();

    /**
     * 自动标记上班缺勤（签到截止后执行）
     */
    void markMorningAbsence();

    /**
     * 自动标记下班缺勤（签退截止后执行）
     */
    void markEveningAbsence();
}
