package com.ruoyi.system.service;

import java.time.LocalTime;

/**
 * 考勤打卡时间窗口测试
 */
public class AttendanceClockTest {

    /**
     * 测试时间窗口逻辑
     */
    public static void main(String[] args) {
        System.out.println("=== 考勤打卡时间窗口测试 ===\n");

        // 测试场景1：上班打卡时间窗口
        testMorningClockWindow();

        // 测试场景2：下班打卡时间窗口
        testEveningClockWindow();

        // 测试场景3：迟到判断
        testLateArrival();

        // 测试场景4：早退判断
        testEarlyLeave();
    }

    /**
     * 测试上班打卡时间窗口
     */
    private static void testMorningClockWindow() {
        System.out.println("【测试1】上班打卡时间窗口（9:00上班，窗口8:30-9:30）");

        LocalTime workStartTime = LocalTime.parse("09:00:00");
        LocalTime windowStart = workStartTime.minusMinutes(30);
        LocalTime windowEnd = workStartTime.plusMinutes(30);

        // 测试用例
        testClockTime("08:20", windowStart, windowEnd, false, "窗口前");
        testClockTime("08:30", windowStart, windowEnd, true, "窗口开始");
        testClockTime("08:45", windowStart, windowEnd, true, "窗口内-正常");
        testClockTime("09:00", windowStart, windowEnd, true, "准点");
        testClockTime("09:15", windowStart, windowEnd, true, "窗口内-迟到");
        testClockTime("09:30", windowStart, windowEnd, true, "窗口结束");
        testClockTime("09:31", windowStart, windowEnd, false, "窗口后");

        System.out.println();
    }

    /**
     * 测试下班打卡时间窗口
     */
    private static void testEveningClockWindow() {
        System.out.println("【测试2】下班打卡时间窗口（17:30下班，窗口17:00-18:00）");

        LocalTime workEndTime = LocalTime.parse("17:30:00");
        LocalTime windowStart = workEndTime.minusMinutes(30);
        LocalTime windowEnd = workEndTime.plusMinutes(30);

        // 测试用例
        testClockTime("16:50", windowStart, windowEnd, false, "窗口前");
        testClockTime("17:00", windowStart, windowEnd, true, "窗口开始");
        testClockTime("17:15", windowStart, windowEnd, true, "窗口内-早退");
        testClockTime("17:30", windowStart, windowEnd, true, "准点");
        testClockTime("17:45", windowStart, windowEnd, true, "窗口内-正常");
        testClockTime("18:00", windowStart, windowEnd, true, "窗口结束");
        testClockTime("18:01", windowStart, windowEnd, false, "窗口后");

        System.out.println();
    }

    /**
     * 测试迟到判断
     */
    private static void testLateArrival() {
        System.out.println("【测试3】迟到判断（9:00上班，宽限5分钟）");

        LocalTime workStartTime = LocalTime.parse("09:00:00");
        int lateGrace = 5;

        testLateStatus("08:55", workStartTime, lateGrace, false, "正常");
        testLateStatus("09:00", workStartTime, lateGrace, false, "准点");
        testLateStatus("09:05", workStartTime, lateGrace, false, "宽限内");
        testLateStatus("09:06", workStartTime, lateGrace, true, "迟到");
        testLateStatus("09:15", workStartTime, lateGrace, true, "迟到");

        System.out.println();
    }

    /**
     * 测试早退判断
     */
    private static void testEarlyLeave() {
        System.out.println("【测试4】早退判断（17:30下班，宽限5分钟）");

        LocalTime workEndTime = LocalTime.parse("17:30:00");
        int earlyGrace = 5;

        testEarlyStatus("17:15", workEndTime, earlyGrace, true, "早退");
        testEarlyStatus("17:24", workEndTime, earlyGrace, true, "早退");
        testEarlyStatus("17:25", workEndTime, earlyGrace, false, "宽限内");
        testEarlyStatus("17:30", workEndTime, earlyGrace, false, "准点");
        testEarlyStatus("17:35", workEndTime, earlyGrace, false, "正常");

        System.out.println();
    }

    /**
     * 测试打卡时间是否在窗口内
     */
    private static void testClockTime(String timeStr, LocalTime windowStart,
                                      LocalTime windowEnd, boolean expected, String desc) {
        LocalTime clockTime = LocalTime.parse(timeStr + ":00");
        boolean inWindow = !clockTime.isBefore(windowStart) && !clockTime.isAfter(windowEnd);
        String result = inWindow == expected ? "✓" : "✗";
        System.out.printf("  %s %s: %s (预期:%s, 实际:%s)\n",
            result, timeStr, desc, expected ? "允许" : "拒绝", inWindow ? "允许" : "拒绝");
    }

    /**
     * 测试迟到状态
     */
    private static void testLateStatus(String timeStr, LocalTime workStartTime,
                                       int lateGrace, boolean expected, String desc) {
        LocalTime clockTime = LocalTime.parse(timeStr + ":00");
        LocalTime graceEndTime = workStartTime.plusMinutes(lateGrace);
        boolean isLate = clockTime.isAfter(graceEndTime);
        String result = isLate == expected ? "✓" : "✗";
        System.out.printf("  %s %s: %s (预期:%s, 实际:%s)\n",
            result, timeStr, desc, expected ? "迟到" : "正常", isLate ? "迟到" : "正常");
    }

    /**
     * 测试早退状态
     */
    private static void testEarlyStatus(String timeStr, LocalTime workEndTime,
                                        int earlyGrace, boolean expected, String desc) {
        LocalTime clockTime = LocalTime.parse(timeStr + ":00");
        LocalTime graceStartTime = workEndTime.minusMinutes(earlyGrace);
        boolean isEarly = clockTime.isBefore(graceStartTime);
        String result = isEarly == expected ? "✓" : "✗";
        System.out.printf("  %s %s: %s (预期:%s, 实际:%s)\n",
            result, timeStr, desc, expected ? "早退" : "正常", isEarly ? "早退" : "正常");
    }
}
