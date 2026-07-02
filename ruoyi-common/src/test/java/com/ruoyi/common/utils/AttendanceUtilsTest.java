package com.ruoyi.common.utils;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalTime;
import org.junit.Test;

public class AttendanceUtilsTest
{
    @Test
    public void isLateShouldCompareAtMinutePrecision()
    {
        assertFalse(AttendanceUtils.isLate(LocalTime.parse("08:45:59"), "08:45", 0));
        assertTrue(AttendanceUtils.isLate(LocalTime.parse("08:46:00"), "08:45", 0));
    }

    @Test
    public void isEarlyLeaveShouldCompareAtMinutePrecision()
    {
        assertFalse(AttendanceUtils.isEarlyLeave(LocalTime.parse("17:30:59"), "17:30", 0));
        assertTrue(AttendanceUtils.isEarlyLeave(LocalTime.parse("17:29:59"), "17:30", 0));
    }
}
