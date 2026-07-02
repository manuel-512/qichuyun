package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

public class LeaveApplicationServiceImplTest
{
    @Test
    public void dayOffSegmentShouldIncludeAfternoonStartMinute() throws Exception
    {
        LeaveApplicationServiceImpl service = new LeaveApplicationServiceImpl();
        LocalDate today = LocalDate.of(2026, 5, 6);

        assertFalse(isInDayOffSegment(service, today, LocalTime.of(13, 29),
            today, today, 2, 2));
        assertTrue(isInDayOffSegment(service, today, LocalTime.of(13, 30),
            today, today, 2, 2));
    }

    @Test
    public void dayOffSegmentShouldCoverMorningAndAfternoonPeriodsOnSameDay() throws Exception
    {
        LeaveApplicationServiceImpl service = new LeaveApplicationServiceImpl();
        LocalDate today = LocalDate.of(2026, 5, 6);

        assertTrue(isInDayOffSegment(service, today, LocalTime.of(11, 30),
            today, today, 1, 2));
        assertTrue(isInDayOffSegment(service, today, LocalTime.of(13, 30),
            today, today, 1, 2));
    }

    private boolean isInDayOffSegment(LeaveApplicationServiceImpl service, LocalDate today,
        LocalTime nowTime, LocalDate start, LocalDate end, int sp, int ep) throws Exception
    {
        Method method = LeaveApplicationServiceImpl.class.getDeclaredMethod("isInDayOffSegment",
            LocalDate.class, LocalTime.class, LocalDate.class, LocalDate.class,
            int.class, int.class, LocalTime.class, LocalTime.class);
        method.setAccessible(true);
        return (Boolean) method.invoke(service, today, nowTime, start, end, sp, ep,
            LocalTime.of(11, 30), LocalTime.of(13, 30));
    }
}
