package com.ruoyi.common.utils.poi;

import org.apache.poi.hssf.util.HSSFColor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Color;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Excel单元格颜色识别工具类
 * <p>
 * 用于从考勤表Excel中读取单元格背景色，并映射为考勤状态。
 * 支持 .xls (HSSF) 和 .xlsx (XSSF) 两种格式。
 * </p>
 * <p>颜色与考勤状态映射规则：</p>
 * <ul>
 *   <li>橘色/橙色 → 1（迟到）</li>
 *   <li>黄色 → 2（早退）</li>
 *   <li>红色 → 3（缺卡）</li>
 *   <li>深红/暗红 → 4（缺勤）</li>
 *   <li>蓝色/紫色 → 5（请假）</li>
 *   <li>白色/无色 → 0（正常）</li>
 * </ul>
 *
 * @author ruoyi
 */
public class ExcelColorUtil
{
    private static final Logger log = LoggerFactory.getLogger(ExcelColorUtil.class);

    /** 考勤状态：正常 */
    public static final int STATUS_NORMAL = 0;
    /** 考勤状态：迟到 */
    public static final int STATUS_LATE = 1;
    /** 考勤状态：早退 */
    public static final int STATUS_EARLY_LEAVE = 2;
    /** 考勤状态：缺卡 */
    public static final int STATUS_MISSING_PUNCH = 3;
    /** 考勤状态：缺勤 */
    public static final int STATUS_ABSENT = 4;
    /** 考勤状态：请假 */
    public static final int STATUS_LEAVE = 5;

    /** 颜色匹配最大容差（欧氏距离），超过此值视为不匹配 */
    private static final double COLOR_TOLERANCE = 80.0;

    /**
     * 预定义的颜色-状态映射表。
     * key = RGB int数组 [r, g, b]，value = 考勤状态码。
     * 使用 LinkedHashMap 保证匹配顺序（优先匹配更具体的颜色）。
     */
    private static final Map<int[], Integer> COLOR_STATUS_MAP = new LinkedHashMap<>();

    static
    {
        // 橘色/橙色 → 迟到(1)
        COLOR_STATUS_MAP.put(new int[]{255, 165, 0}, STATUS_LATE);       // 标准橙色
        COLOR_STATUS_MAP.put(new int[]{255, 192, 0}, STATUS_LATE);       // Excel常见橙色
        COLOR_STATUS_MAP.put(new int[]{237, 125, 49}, STATUS_LATE);      // Excel主题橙色
        COLOR_STATUS_MAP.put(new int[]{255, 153, 0}, STATUS_LATE);       // 深橙色

        // 黄色 → 早退(2)
        COLOR_STATUS_MAP.put(new int[]{255, 255, 0}, STATUS_EARLY_LEAVE);   // 标准黄色
        COLOR_STATUS_MAP.put(new int[]{255, 230, 153}, STATUS_EARLY_LEAVE); // 浅黄色
        COLOR_STATUS_MAP.put(new int[]{255, 242, 204}, STATUS_EARLY_LEAVE); // Excel浅黄

        // 红色 → 缺卡(3)
        COLOR_STATUS_MAP.put(new int[]{255, 0, 0}, STATUS_MISSING_PUNCH);   // 标准红色
        COLOR_STATUS_MAP.put(new int[]{255, 80, 80}, STATUS_MISSING_PUNCH); // 浅红色
        COLOR_STATUS_MAP.put(new int[]{255, 99, 71}, STATUS_MISSING_PUNCH); // 番茄红

        // 深红/暗红 → 缺勤(4)
        COLOR_STATUS_MAP.put(new int[]{192, 0, 0}, STATUS_ABSENT);      // 深红色
        COLOR_STATUS_MAP.put(new int[]{139, 0, 0}, STATUS_ABSENT);      // 暗红色
        COLOR_STATUS_MAP.put(new int[]{128, 0, 0}, STATUS_ABSENT);      // 栗色

        // 蓝色/紫色 → 请假(5)
        COLOR_STATUS_MAP.put(new int[]{0, 112, 192}, STATUS_LEAVE);     // Excel蓝色
        COLOR_STATUS_MAP.put(new int[]{68, 114, 196}, STATUS_LEAVE);    // Excel主题蓝
        COLOR_STATUS_MAP.put(new int[]{0, 0, 255}, STATUS_LEAVE);       // 标准蓝色
        COLOR_STATUS_MAP.put(new int[]{128, 0, 128}, STATUS_LEAVE);     // 紫色
        COLOR_STATUS_MAP.put(new int[]{112, 48, 160}, STATUS_LEAVE);    // Excel紫色
    }

    /**
     * 从单元格中提取背景色的RGB值。
     * 同时兼容 .xls (HSSF) 和 .xlsx (XSSF) 格式。
     *
     * @param cell 单元格
     * @return RGB数组 [r, g, b]，无背景色时返回 null
     */
    public static int[] getCellBackgroundRGB(Cell cell)
    {
        if (cell == null)
        {
            return null;
        }
        CellStyle style = cell.getCellStyle();
        if (style == null || style.getFillPattern() == FillPatternType.NO_FILL)
        {
            return null;
        }

        Color color = style.getFillForegroundColorColor();
        if (color == null)
        {
            return null;
        }

        return extractRGB(color);
    }

    /**
     * 从POI Color对象中提取RGB值，兼容HSSF和XSSF。
     */
    private static int[] extractRGB(Color color)
    {
        if (color instanceof XSSFColor)
        {
            return extractFromXSSF((XSSFColor) color);
        }
        else if (color instanceof HSSFColor)
        {
            return extractFromHSSF((HSSFColor) color);
        }
        return null;
    }

    /**
     * 从XSSF颜色（.xlsx格式）提取RGB。
     */
    private static int[] extractFromXSSF(XSSFColor xssfColor)
    {
        if (xssfColor == null)
        {
            return null;
        }
        byte[] rgb = xssfColor.getRGB();
        if (rgb == null || rgb.length < 3)
        {
            return null;
        }
        return new int[]{rgb[0] & 0xFF, rgb[1] & 0xFF, rgb[2] & 0xFF};
    }

    /**
     * 从HSSF颜色（.xls格式）提取RGB。
     */
    private static int[] extractFromHSSF(HSSFColor hssfColor)
    {
        if (hssfColor == null)
        {
            return null;
        }
        short[] triplet = hssfColor.getTriplet();
        if (triplet == null || triplet.length < 3)
        {
            return null;
        }
        return new int[]{triplet[0], triplet[1], triplet[2]};
    }

    /**
     * 计算两个RGB颜色之间的欧氏距离。
     *
     * @param rgb1 颜色1 [r, g, b]
     * @param rgb2 颜色2 [r, g, b]
     * @return 欧氏距离
     */
    private static double colorDistance(int[] rgb1, int[] rgb2)
    {
        int dr = rgb1[0] - rgb2[0];
        int dg = rgb1[1] - rgb2[1];
        int db = rgb1[2] - rgb2[2];
        return Math.sqrt((double) dr * dr + (double) dg * dg + (double) db * db);
    }

    /**
     * 判断颜色是否为白色或接近白色（无背景色）。
     * RGB三个分量都大于240视为白色。
     *
     * @param rgb RGB数组
     * @return 是否为白色/无色
     */
    private static boolean isWhiteOrNoColor(int[] rgb)
    {
        return rgb[0] > 240 && rgb[1] > 240 && rgb[2] > 240;
    }

    /**
     * 将RGB颜色匹配到最接近的考勤状态。
     * 遍历预定义颜色表，找到欧氏距离最小且在容差范围内的颜色。
     *
     * @param rgb 待匹配的RGB数组 [r, g, b]
     * @return 考勤状态码，无法匹配时返回 STATUS_NORMAL(0)
     */
    public static int matchColorToStatus(int[] rgb)
    {
        if (rgb == null || rgb.length < 3)
        {
            return STATUS_NORMAL;
        }

        // 白色/无色 → 正常
        if (isWhiteOrNoColor(rgb))
        {
            return STATUS_NORMAL;
        }

        double minDistance = Double.MAX_VALUE;
        int matchedStatus = STATUS_NORMAL;

        for (Map.Entry<int[], Integer> entry : COLOR_STATUS_MAP.entrySet())
        {
            double dist = colorDistance(rgb, entry.getKey());
            if (dist < minDistance)
            {
                minDistance = dist;
                matchedStatus = entry.getValue();
            }
        }

        // 超出容差范围，视为无法识别，返回正常
        if (minDistance > COLOR_TOLERANCE)
        {
            log.warn("单元格颜色 RGB({},{},{}) 无法匹配，最近距离={}", rgb[0], rgb[1], rgb[2], String.format("%.1f", minDistance));
            return STATUS_NORMAL;
        }

        return matchedStatus;
    }

    /**
     * 从单元格直接获取考勤状态（高层便捷方法）。
     * 提取背景色 → 匹配颜色 → 返回状态码。
     *
     * @param cell Excel单元格
     * @return 考勤状态码（0-5），无法识别时返回0（正常）
     */
    public static int getAttendanceStatus(Cell cell)
    {
        int[] rgb = getCellBackgroundRGB(cell);
        if (rgb == null)
        {
            return STATUS_NORMAL;
        }
        int status = matchColorToStatus(rgb);
        if (log.isDebugEnabled())
        {
            log.debug("单元格颜色 {} → 状态 {}", rgbToHex(rgb), status);
        }
        return status;
    }

    /**
     * 将RGB数组转为十六进制字符串，用于日志输出。
     *
     * @param rgb RGB数组 [r, g, b]
     * @return 十六进制颜色字符串，如 "#FF6600"
     */
    public static String rgbToHex(int[] rgb)
    {
        if (rgb == null || rgb.length < 3)
        {
            return "#000000";
        }
        return String.format("#%02X%02X%02X", rgb[0], rgb[1], rgb[2]);
    }
}
