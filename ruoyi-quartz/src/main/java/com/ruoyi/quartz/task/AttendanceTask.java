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

    private void invoke(String method) {
        Object service = SpringUtils.getBean("attendanceAutoMarkServiceImpl");
        try {
            service.getClass().getMethod(method).invoke(service);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
