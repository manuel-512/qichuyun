package com.ruoyi.common.utils;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * GPS工具类测试
 */
public class GpsUtilTest
{
    @Test
    public void testGetDistance()
    {
        // 北京天安门到上海外滩的距离约1067公里
        double distance = GpsUtil.getDistance(39.9087, 116.3975, 31.2397, 121.4994);
        assertTrue(distance > 1060000 && distance < 1070000);
    }

    @Test
    public void testIsValidCoordinate()
    {
        assertTrue(GpsUtil.isValidCoordinate(39.9087, 116.3975));
        assertFalse(GpsUtil.isValidCoordinate(91, 116.3975));
        assertFalse(GpsUtil.isValidCoordinate(39.9087, 181));
    }

    @Test
    public void testIsInRange()
    {
        // 测试100米范围内
        assertTrue(GpsUtil.isInRange(39.9087, 116.3975, 39.9087, 116.3975, 100));
        assertFalse(GpsUtil.isInRange(39.9087, 116.3975, 39.9187, 116.3975, 100));
    }
}
