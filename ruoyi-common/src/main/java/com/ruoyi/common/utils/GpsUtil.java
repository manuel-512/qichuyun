package com.ruoyi.common.utils;

/**
 * GPS坐标工具类
 *
 * @author ruoyi
 */
public class GpsUtil
{
    private static final double EARTH_RADIUS = 6371000; // 地球半径(米)

    /**
     * 计算两个GPS坐标之间的距离(米)
     * 使用Haversine公式
     *
     * @param lat1 纬度1
     * @param lng1 经度1
     * @param lat2 纬度2
     * @param lng2 经度2
     * @return 距离(米)
     */
    public static double getDistance(double lat1, double lng1, double lat2, double lng2)
    {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLng / 2) * Math.sin(dLng / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS * c;
    }

    /**
     * 验证GPS坐标是否有效
     *
     * @param lat 纬度
     * @param lng 经度
     * @return true=有效, false=无效
     */
    public static boolean isValidCoordinate(double lat, double lng)
    {
        return lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180;
    }

    /**
     * 判断坐标是否在指定范围内
     *
     * @param lat 目标纬度
     * @param lng 目标经度
     * @param centerLat 中心点纬度
     * @param centerLng 中心点经度
     * @param radius 半径(米)
     * @return true=在范围内, false=不在范围内
     */
    public static boolean isInRange(double lat, double lng, double centerLat, double centerLng, double radius)
    {
        double distance = getDistance(lat, lng, centerLat, centerLng);
        return distance <= radius;
    }
}
