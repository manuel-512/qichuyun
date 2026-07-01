package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import com.ruoyi.system.domain.SalesControlBuilding;
import com.ruoyi.system.domain.SalesControlImportBatch;
import com.ruoyi.system.domain.SalesControlSpace;
import com.ruoyi.system.domain.dto.SalesControlImportPreview;
import com.ruoyi.system.mapper.SalesControlMapper;

class SalesControlServiceImplTest
{
    @Test
    void previewExcelRecognizesAdjacentPowerRoomAndSplitsStandardFactoryGrid() throws Exception
    {
        SalesControlServiceImpl service = new SalesControlServiceImpl();

        SalesControlImportPreview preview = service.previewExcel(
                new ByteArrayInputStream(buildSalesControlWorkbook()), "sales-control.xlsx");
        assertNotNull(preview.getTemplateSnapshot());
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", preview.getTemplateContentType());

        SalesControlBuilding building7 = preview.getBuildings().stream()
                .filter(building -> "7#".equals(building.getBuildingCode()))
                .findFirst()
                .orElse(null);
        assertNotNull(building7);
        assertEquals(1, building7.getHasPowerRoom());

        List<SalesControlSpace> building7Spaces = preview.getSpaces().stream()
                .filter(space -> building7.getBuildingId().equals(space.getBuildingId()))
                .collect(Collectors.toList());
        assertEquals(8, building7Spaces.size());
        assertEquals(List.of("101", "102", "103", "104", "201", "301", "401", "501"),
                building7Spaces.stream().map(SalesControlSpace::getUnitName).sorted().collect(Collectors.toList()));
        assertEquals("7#已售", building7Spaces.stream()
                .filter(space -> "301".equals(space.getUnitName()))
                .findFirst()
                .orElseThrow()
                .getRawText());
        assertEquals(8, building7Spaces.stream().filter(space -> "sold".equals(space.getStatus())).count());

        SalesControlBuilding building4 = preview.getBuildings().stream()
                .filter(building -> "4#".equals(building.getBuildingCode()))
                .findFirst()
                .orElse(null);
        assertNotNull(building4);
        assertEquals(true, building4.getDescription().contains("可出租出售"));

        List<SalesControlSpace> building4Spaces = preview.getSpaces().stream()
                .filter(space -> building4.getBuildingId().equals(space.getBuildingId()))
                .collect(Collectors.toList());
        assertEquals(8, building4Spaces.size());
        assertEquals(List.of("101", "102", "103", "104", "201", "301", "401", "501"),
                building4Spaces.stream().map(SalesControlSpace::getUnitName).sorted().collect(Collectors.toList()));
        assertEquals(8, building4Spaces.stream().filter(space -> "sold".equals(space.getStatus())).count());
        assertEquals(8, building4Spaces.stream().filter(space -> "".equals(space.getRawText())).count());

        SalesControlBuilding building24 = preview.getBuildings().stream()
                .filter(building -> "24#".equals(building.getBuildingCode()))
                .findFirst()
                .orElse(null);
        assertNotNull(building24);
        assertEquals(true, building24.getDescription().contains("可出租出售"));

        List<SalesControlSpace> building24Spaces = preview.getSpaces().stream()
                .filter(space -> building24.getBuildingId().equals(space.getBuildingId()))
                .collect(Collectors.toList());
        assertEquals(8, building24Spaces.size());
        assertEquals(8, building24Spaces.stream().filter(space -> "sold".equals(space.getStatus())).count());
    }

    @Test
    void exportPreservesSourcedBlankTemplateCellsAndUnitOnlyStatusText() throws Exception
    {
        SalesControlServiceImpl service = new SalesControlServiceImpl();
        Method exportCellText = SalesControlServiceImpl.class.getDeclaredMethod("exportCellText", SalesControlSpace.class);
        exportCellText.setAccessible(true);
        Method exportFillColor = null;
        for (Method method : SalesControlServiceImpl.class.getDeclaredMethods())
        {
            if ("exportFillColor".equals(method.getName()))
            {
                exportFillColor = method;
                exportFillColor.setAccessible(true);
                break;
            }
        }
        assertNotNull(exportFillColor);

        SalesControlSpace blankSourced = new SalesControlSpace();
        blankSourced.setSourceCell("G67");
        blankSourced.setStatus("sold");
        assertNull(exportFillColor.invoke(service, null, blankSourced));

        SalesControlSpace areaDetailSourced = new SalesControlSpace();
        areaDetailSourced.setSourceCell("C267");
        areaDetailSourced.setStatus("sold");
        areaDetailSourced.setRawText("\u5df2\u552e");
        assertNull(exportFillColor.invoke(service, null, areaDetailSourced));

        SalesControlSpace unitOnly = new SalesControlSpace();
        unitOnly.setUnitName("103");
        unitOnly.setStatus("sold");
        unitOnly.setRawText("103");
        assertEquals("103\u5df2\u552e", exportCellText.invoke(service, unitOnly));

        SalesControlSpace spacedRawText = new SalesControlSpace();
        spacedRawText.setUnitName("6#");
        spacedRawText.setStatus("sold");
        spacedRawText.setRawText(" 6#\n\u5df2\u552e ");
        assertEquals(" 6#\n\u5df2\u552e ", exportCellText.invoke(service, spacedRawText));
    }

    @Test
    void exportTemplatePrefersLatestCommittedImportSnapshot() throws Exception
    {
        SalesControlServiceImpl service = new SalesControlServiceImpl();
        SalesControlImportBatch batch = new SalesControlImportBatch();
        batch.setTemplateSnapshot(buildWorkbookWithSheetName("source-snapshot"));

        SalesControlMapper mapper = (SalesControlMapper) Proxy.newProxyInstance(
                SalesControlMapper.class.getClassLoader(),
                new Class<?>[] { SalesControlMapper.class },
                (proxy, method, args) -> {
                    if ("selectLatestCommittedImportBatchWithSnapshot".equals(method.getName()))
                    {
                        return batch;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        Field mapperField = SalesControlServiceImpl.class.getDeclaredField("salesControlMapper");
        mapperField.setAccessible(true);
        mapperField.set(service, mapper);

        Method openExportTemplate = SalesControlServiceImpl.class.getDeclaredMethod("openExportTemplate", Long.class);
        openExportTemplate.setAccessible(true);
        try (InputStream input = (InputStream) openExportTemplate.invoke(service, 1L);
             Workbook workbook = WorkbookFactory.create(input))
        {
            assertEquals("source-snapshot", workbook.getSheetAt(0).getSheetName());
        }
    }

    private byte[] buildSalesControlWorkbook() throws Exception
    {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("销控图");
            XSSFCellStyle soldStyle = workbook.createCellStyle();
            soldStyle.setFillForegroundColor(new XSSFColor(new java.awt.Color(255, 0, 0), null));
            soldStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            for (int rowIndex = 21; rowIndex <= 25; rowIndex++)
            {
                Row row = sheet.createRow(rowIndex - 1);
                row.createCell(0).setCellValue((rowIndex - 20) + "F");
                for (int colIndex = 2; colIndex <= 5; colIndex++)
                {
                    row.createCell(colIndex - 1).setCellStyle(soldStyle);
                }
            }
            sheet.getRow(22).getCell(1).setCellValue("7#已售");
            for (int rowIndex = 22; rowIndex <= 25; rowIndex++)
            {
                sheet.addMergedRegion(new CellRangeAddress(rowIndex - 1, rowIndex - 1, 1, 4));
            }

            for (int rowIndex = 9; rowIndex <= 13; rowIndex++)
            {
                Row row = sheet.getRow(rowIndex - 1);
                if (row == null)
                {
                    row = sheet.createRow(rowIndex - 1);
                }
                for (int colIndex = 7; colIndex <= 10; colIndex++)
                {
                    row.createCell(colIndex - 1);
                }
            }
            sheet.getRow(10).getCell(6).setCellValue("4#已售可出租出售");
            for (int rowIndex = 10; rowIndex <= 13; rowIndex++)
            {
                sheet.addMergedRegion(new CellRangeAddress(rowIndex - 1, rowIndex - 1, 6, 9));
            }

            for (int rowIndex = 39; rowIndex <= 43; rowIndex++)
            {
                Row row = sheet.getRow(rowIndex - 1);
                if (row == null)
                {
                    row = sheet.createRow(rowIndex - 1);
                }
                for (int colIndex = 15; colIndex <= 18; colIndex++)
                {
                    row.createCell(colIndex - 1);
                }
            }
            sheet.getRow(39).getCell(14).setCellValue("24#已售可出租出售");
            sheet.getRow(40).getCell(14).setCellValue("竹木企业不能入驻");
            for (int rowIndex = 40; rowIndex <= 43; rowIndex++)
            {
                sheet.addMergedRegion(new CellRangeAddress(rowIndex - 1, rowIndex - 1, 14, 17));
            }

            Row row24 = sheet.getRow(23);
            XSSFCellStyle defaultAlignedStyle = workbook.createCellStyle();
            defaultAlignedStyle.setAlignment(HorizontalAlignment.GENERAL);
            row24.createCell(5).setCellValue("⚡");
            row24.getCell(5).setCellStyle(defaultAlignedStyle);

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private byte[] buildWorkbookWithSheetName(String sheetName) throws Exception
    {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            workbook.createSheet(sheetName);
            workbook.write(out);
            return out.toByteArray();
        }
    }
}
