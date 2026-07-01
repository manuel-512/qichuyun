package com.ruoyi.common.utils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * 考勤工具类
 */
public class AttendanceUtils
{
    /**
     * 判断是否迟到
     *
     * @param clockTime 打卡时间
     * @param workStartTime 上班时间 (HH:mm或HH:mm:ss格式)
     * @param graceMinutes 宽限时间(分钟)
     * @return true-迟到 false-正常
     */
    public static boolean isLate(LocalTime clockTime, String workStartTime, int graceMinutes)
    {
        // 支持HH:mm:ss格式，截取前5位
        if (workStartTime != null && workStartTime.length() > 5)
        {
            workStartTime = workStartTime.substring(0, 5);
        }
        LocalTime startTime = LocalTime.parse(workStartTime, DateTimeFormatter.ofPattern("HH:mm"));
        LocalTime lateTime = startTime.plusMinutes(graceMinutes);
        return toMinute(clockTime).isAfter(lateTime);
    }

    /**
     * 判断是否早退
     *
     * @param clockTime 打卡时间
     * @param workEndTime 下班时间 (HH:mm或HH:mm:ss格式)
     * @param graceMinutes 宽限时间(分钟)
     * @return true-早退 false-正常
     */
    public static boolean isEarlyLeave(LocalTime clockTime, String workEndTime, int graceMinutes)
    {
        // 支持HH:mm:ss格式，截取前5位
        if (workEndTime != null && workEndTime.length() > 5)
        {
            workEndTime = workEndTime.substring(0, 5);
        }
        LocalTime endTime = LocalTime.parse(workEndTime, DateTimeFormatter.ofPattern("HH:mm"));
        LocalTime earlyTime = endTime.minusMinutes(graceMinutes);
        return toMinute(clockTime).isBefore(earlyTime);
    }

    /**
     * 考勤规则按分钟粒度生效，忽略秒和毫秒，避免前后端分钟展示与后端秒级判断不一致。
     */
    public static LocalTime toMinute(LocalTime time)
    {
        return time.truncatedTo(ChronoUnit.MINUTES);
    }

    /**
     * 判断是否周末
     *
     * @param date 日期
     * @return true-周末 false-工作日
     */
    public static boolean isWeekend(LocalDate date)
    {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }
}
