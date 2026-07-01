package com.ruoyi.common.utils.poi;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * ExcelColorUtil 单元测试
 */
public class ExcelColorUtilTest
{
    // ========== matchColorToStatus 精确颜色测试 ==========

    @Test
    public void testMatchOrangeToLate()
    {
        assertEquals(ExcelColorUtil.STATUS_LATE, ExcelColorUtil.matchColorToStatus(new int[]{255, 165, 0}));
        assertEquals(ExcelColorUtil.STATUS_LATE, ExcelColorUtil.matchColorToStatus(new int[]{255, 192, 0}));
        assertEquals(ExcelColorUtil.STATUS_LATE, ExcelColorUtil.matchColorToStatus(new int[]{237, 125, 49}));
    }

    @Test
    public void testMatchYellowToEarlyLeave()
    {
        assertEquals(ExcelColorUtil.STATUS_EARLY_LEAVE, ExcelColorUtil.matchColorToStatus(new int[]{255, 255, 0}));
        assertEquals(ExcelColorUtil.STATUS_EARLY_LEAVE, ExcelColorUtil.matchColorToStatus(new int[]{255, 230, 153}));
    }

    @Test
    public void testMatchRedToMissingPunch()
    {
        assertEquals(ExcelColorUtil.STATUS_MISSING_PUNCH, ExcelColorUtil.matchColorToStatus(new int[]{255, 0, 0}));
        assertEquals(ExcelColorUtil.STATUS_MISSING_PUNCH, ExcelColorUtil.matchColorToStatus(new int[]{255, 80, 80}));
    }

    @Test
    public void testMatchDarkRedToAbsent()
    {
        assertEquals(ExcelColorUtil.STATUS_ABSENT, ExcelColorUtil.matchColorToStatus(new int[]{192, 0, 0}));
        assertEquals(ExcelColorUtil.STATUS_ABSENT, ExcelColorUtil.matchColorToStatus(new int[]{139, 0, 0}));
    }

    @Test
    public void testMatchBlueToLeave()
    {
        assertEquals(ExcelColorUtil.STATUS_LEAVE, ExcelColorUtil.matchColorToStatus(new int[]{0, 112, 192}));
        assertEquals(ExcelColorUtil.STATUS_LEAVE, ExcelColorUtil.matchColorToStatus(new int[]{0, 0, 255}));
        assertEquals(ExcelColorUtil.STATUS_LEAVE, ExcelColorUtil.matchColorToStatus(new int[]{128, 0, 128}));
    }

    // ========== 白色/null/边界 测试 ==========

    @Test
    public void testWhiteColorReturnsNormal()
    {
        assertEquals(ExcelColorUtil.STATUS_NORMAL, ExcelColorUtil.matchColorToStatus(new int[]{255, 255, 255}));
        assertEquals(ExcelColorUtil.STATUS_NORMAL, ExcelColorUtil.matchColorToStatus(new int[]{245, 245, 245}));
    }

    @Test
    public void testNullReturnsNormal()
    {
        assertEquals(ExcelColorUtil.STATUS_NORMAL, ExcelColorUtil.matchColorToStatus(null));
    }

    @Test
    public void testInvalidArrayReturnsNormal()
    {
        assertEquals(ExcelColorUtil.STATUS_NORMAL, ExcelColorUtil.matchColorToStatus(new int[]{100}));
        assertEquals(ExcelColorUtil.STATUS_NORMAL, ExcelColorUtil.matchColorToStatus(new int[]{}));
    }

    // ========== 近似颜色容差测试 ==========

    @Test
    public void testNearOrangeStillMatchesLate()
    {
        // 接近标准橙色(255,165,0)，偏差在容差内
        assertEquals(ExcelColorUtil.STATUS_LATE, ExcelColorUtil.matchColorToStatus(new int[]{250, 170, 10}));
    }

    @Test
    public void testNearRedStillMatchesMissingPunch()
    {
        // 接近标准红色(255,0,0)
        assertEquals(ExcelColorUtil.STATUS_MISSING_PUNCH, ExcelColorUtil.matchColorToStatus(new int[]{245, 10, 10}));
    }

    @Test
    public void testFarColorReturnsNormal()
    {
        // 绿色(0,255,0)不在任何预定义颜色附近，应返回正常
        assertEquals(ExcelColorUtil.STATUS_NORMAL, ExcelColorUtil.matchColorToStatus(new int[]{0, 255, 0}));
    }

    // ========== rgbToHex 测试 ==========

    @Test
    public void testRgbToHex()
    {
        assertEquals("#FF0000", ExcelColorUtil.rgbToHex(new int[]{255, 0, 0}));
        assertEquals("#00FF00", ExcelColorUtil.rgbToHex(new int[]{0, 255, 0}));
        assertEquals("#0070C0", ExcelColorUtil.rgbToHex(new int[]{0, 112, 192}));
    }

    @Test
    public void testRgbToHexNull()
    {
        assertEquals("#000000", ExcelColorUtil.rgbToHex(null));
    }

    // ========== 真实Excel单元格测试（XSSF/.xlsx） ==========

    @Test
    public void testGetAttendanceStatusWithRedCell()
    {
        XSSFWorkbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet();
        Row row = sheet.createRow(0);
        Cell cell = row.createCell(0);

        XSSFCellStyle style = wb.createCellStyle();
        style.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 255, 0, 0}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cell.setCellStyle(style);

        assertEquals(ExcelColorUtil.STATUS_MISSING_PUNCH, ExcelColorUtil.getAttendanceStatus(cell));
    }

    @Test
    public void testGetAttendanceStatusWithBlueCell()
    {
        XSSFWorkbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet();
        Row row = sheet.createRow(0);
        Cell cell = row.createCell(0);

        XSSFCellStyle style = wb.createCellStyle();
        style.setFillForegroundColor(new XSSFColor(new byte[]{0, 112, (byte) 192}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cell.setCellStyle(style);

        assertEquals(ExcelColorUtil.STATUS_LEAVE, ExcelColorUtil.getAttendanceStatus(cell));
    }

    @Test
    public void testGetAttendanceStatusWithNoFill()
    {
        XSSFWorkbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet();
        Row row = sheet.createRow(0);
        Cell cell = row.createCell(0);
        // 不设置任何背景色
        assertEquals(ExcelColorUtil.STATUS_NORMAL, ExcelColorUtil.getAttendanceStatus(cell));
    }

    @Test
    public void testGetAttendanceStatusWithNullCell()
    {
        assertEquals(ExcelColorUtil.STATUS_NORMAL, ExcelColorUtil.getAttendanceStatus(null));
    }
}
