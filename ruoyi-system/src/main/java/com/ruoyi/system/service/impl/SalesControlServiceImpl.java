package com.ruoyi.system.service.impl;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Color;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.BuildingInfo;
import com.ruoyi.system.domain.BuildingUnit;
import com.ruoyi.system.domain.SalesControlBuilding;
import com.ruoyi.system.domain.SalesControlChangeLog;
import com.ruoyi.system.domain.SalesControlImportBatch;
import com.ruoyi.system.domain.SalesControlImportIssue;
import com.ruoyi.system.domain.SalesControlSpace;
import com.ruoyi.system.domain.dto.SalesControlImportPreview;
import com.ruoyi.system.mapper.SalesControlMapper;
import com.ruoyi.system.service.ISalesControlService;

@Service
public class SalesControlServiceImpl implements ISalesControlService
{
    private static final Pattern UNIT_PATTERN = Pattern.compile("\\b(\\d{3})\\b");
    private static final Pattern AREA_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");
    private static final String EXPORT_TEMPLATE = "templates/sales-control-template.xlsx";
    private static final String EXPORT_FILE_NAME = "项目销控导出.xlsx";
    private static final String EXPORT_SHEET_NAME = "销控图";
    private static final String EMPTY_COLOR = "FF92D050";
    private static final String AVAILABLE_COLOR = "FFF8FAFC";
    private static final String DORMITORY_TITLE_COLOR = "FFD9D9D9";
    private static final String RENT_SALE_MARKER = "可出租出售";
    private static final String PROJECT_NAME = "龙泉项目";
    private static final double WHOLE_REGION_FILL_THRESHOLD = 0.75D;
    private static final String IMPORT_TYPE_LAYOUT_BOARD = "layout_board";
    private static final String IMPORT_TYPE_AREA_DETAIL = "area_detail";
    private static final Map<String, SalesControlImportPreview> PREVIEW_CACHE = new ConcurrentHashMap<>();

    @Autowired
    private SalesControlMapper salesControlMapper;

    @Override
    public Map<String, Object> getBoardData()
    {
        Long projectId = ensureProjectId();
        List<SalesControlBuilding> buildings = salesControlMapper.selectBuildingsByProjectId(projectId);
        List<SalesControlSpace> spaces = salesControlMapper.selectSpacesByProjectId(projectId);
        if (buildings == null || buildings.isEmpty())
        {
            return getLegacyBoardData(projectId);
        }
        normalizeRentSaleFlags(buildings, spaces);
        Map<String, Object> result = new HashMap<>();
        result.put("projectId", projectId);
        result.put("summary", buildSummary(buildings, spaces));
        result.put("statusSummary", salesControlMapper.selectStatusSummary(projectId));
        result.put("buildings", attachSpaces(buildings, groupSpaces(spaces)));
        result.put("source", "sales_control_v2");
        return result;
    }

    @Override
    public SalesControlImportPreview previewExcel(InputStream inputStream, String fileName) throws Exception
    {
        byte[] workbookBytes = inputStream.readAllBytes();
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(workbookBytes)))
        {
            if (isAreaDetailWorkbook(workbook))
            {
                return previewAreaDetailWorkbook(workbook, fileName);
            }
            Sheet sheet = workbook.getSheetAt(0);
            Map<String, SalesControlBuilding> buildingMap = seedBuildings();
            Map<String, SalesControlSpace> spaceMap = seedSpaces(buildingMap);
            List<Region> regions = buildRegions();

            for (Region region : regions)
            {
                if (region.dormitory)
                {
                    parseDormitoryRegion(sheet, region, buildingMap, spaceMap);
                }
                else
                {
                    parseFactoryRegion(sheet, region, buildingMap, spaceMap);
                }
            }
            parseSpecialFlags(sheet, regions, buildingMap);

            List<SalesControlBuilding> buildings = new ArrayList<>(buildingMap.values());
            List<SalesControlSpace> spaces = new ArrayList<>(spaceMap.values());
            buildings.sort(Comparator.comparing(SalesControlBuilding::getLayoutY).thenComparing(SalesControlBuilding::getLayoutX));
            spaces.sort(Comparator.comparing(SalesControlSpace::getBuildingId, Comparator.nullsLast(Long::compareTo))
                    .thenComparing(SalesControlSpace::getFloorNo, Comparator.nullsLast(Integer::compareTo))
                    .thenComparing(SalesControlSpace::getUnitName, Comparator.nullsLast(String::compareTo)));

            SalesControlImportPreview preview = new SalesControlImportPreview();
            preview.setFileName(fileName);
            preview.setImportType(IMPORT_TYPE_LAYOUT_BOARD);
            preview.setBuildings(buildings);
            preview.setSpaces(spaces);
            preview.setIssues(detectIssues(buildings, spaces));
            preview.setSummary(buildSummary(buildings, spaces));
            preview.setTemplateSnapshot(workbookBytes);
            preview.setTemplateContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            String token = UUID.randomUUID().toString();
            preview.getSummary().put("token", token);
            preview.getSummary().put("importType", IMPORT_TYPE_LAYOUT_BOARD);
            PREVIEW_CACHE.put(token, preview);
            return preview;
        }
    }

    @Override
    @Transactional
    public SalesControlImportBatch commitPreview(String token, String fileName, Long operatorId, String operatorName)
    {
        SalesControlImportPreview preview = PREVIEW_CACHE.get(token);
        if (preview == null)
        {
            throw new ServiceException("导入预览已过期，请重新上传解析");
        }

        if (IMPORT_TYPE_AREA_DETAIL.equals(preview.getImportType()))
        {
            return commitAreaDetailPreview(token, preview, fileName, operatorId, operatorName);
        }

        Long projectId = ensureProjectId();
        salesControlMapper.deleteSpacesByProjectId(projectId);
        salesControlMapper.deleteBuildingsByProjectId(projectId);

        SalesControlImportBatch batch = new SalesControlImportBatch();
        batch.setProjectId(projectId);
        batch.setFileName(fileName != null && !fileName.isEmpty() ? fileName : preview.getFileName());
        batch.setTotalBuildings(preview.getBuildings().size());
        batch.setTotalSpaces(preview.getSpaces().size());
        batch.setIssueCount(preview.getIssues().size());
        batch.setOperatorId(operatorId);
        batch.setOperatorName(operatorName);
        batch.setStatus("committed");
        batch.setTemplateSnapshot(preview.getTemplateSnapshot());
        batch.setTemplateContentType(preview.getTemplateContentType());
        salesControlMapper.insertImportBatch(batch);

        Map<String, Long> idMap = new HashMap<>();
        for (SalesControlBuilding building : preview.getBuildings())
        {
            building.setProjectId(projectId);
            Long tempId = building.getBuildingId();
            building.setBuildingId(null);
            salesControlMapper.insertBuilding(building);
            idMap.put(String.valueOf(tempId), building.getBuildingId());
        }

        for (SalesControlSpace space : preview.getSpaces())
        {
            space.setProjectId(projectId);
            space.setSpaceId(null);
            Long newBuildingId = idMap.get(String.valueOf(space.getBuildingId()));
            if (newBuildingId != null)
            {
                space.setBuildingId(newBuildingId);
            }
            salesControlMapper.insertSpace(space);
        }

        for (SalesControlImportIssue issue : preview.getIssues())
        {
            issue.setBatchId(batch.getBatchId());
            salesControlMapper.insertImportIssue(issue);
        }

        recordImportChange(projectId, batch, operatorId, operatorName);
        PREVIEW_CACHE.remove(token);
        return batch;
    }

    @Override
    public int updateBuilding(SalesControlBuilding building)
    {
        if (building == null || building.getBuildingId() == null)
        {
            throw new ServiceException("楼栋ID不能为空");
        }
        SalesControlBuilding before = salesControlMapper.selectBuildingById(building.getBuildingId());
        int rows = salesControlMapper.updateBuilding(building);
        if (rows > 0 && before != null)
        {
            recordBuildingChanges(before, building);
        }
        return rows;
    }

    @Override
    public int updateSpace(SalesControlSpace space)
    {
        if (space == null || space.getSpaceId() == null)
        {
            throw new ServiceException("房源ID不能为空");
        }
        SalesControlSpace before = salesControlMapper.selectSpaceById(space.getSpaceId());
        int rows = salesControlMapper.updateSpace(space);
        if (rows > 0 && before != null)
        {
            recordSpaceChanges(before, space);
        }
        return rows;
    }

    @Override
    public List<SalesControlImportBatch> selectImportBatchList(SalesControlImportBatch batch)
    {
        return salesControlMapper.selectImportBatchList(batch);
    }

    @Override
    public List<SalesControlChangeLog> selectChangeLogList(SalesControlChangeLog changeLog)
    {
        return salesControlMapper.selectChangeLogList(changeLog);
    }

    private void recordBuildingChanges(SalesControlBuilding before, SalesControlBuilding update)
    {
        if (update.getTotalArea() != null)
        {
            recordChange(before.getProjectId(), "building", before.getBuildingId(), before.getBuildingName(),
                    before.getBuildingId(), before.getBuildingName(), null, null,
                    "totalArea", "楼栋面积", before.getTotalArea(), update.getTotalArea(), "update", null, null);
        }
        if (update.getFloors() != null)
        {
            recordChange(before.getProjectId(), "building", before.getBuildingId(), before.getBuildingName(),
                    before.getBuildingId(), before.getBuildingName(), null, null,
                    "floors", "楼层数", before.getFloors(), update.getFloors(), "update", null, null);
        }
        if (update.getDescription() != null)
        {
            recordChange(before.getProjectId(), "building", before.getBuildingId(), before.getBuildingName(),
                    before.getBuildingId(), before.getBuildingName(), null, null,
                    "description", "楼栋说明", before.getDescription(), update.getDescription(), "update", null, null);
        }
        if (update.getRemark() != null)
        {
            recordChange(before.getProjectId(), "building", before.getBuildingId(), before.getBuildingName(),
                    before.getBuildingId(), before.getBuildingName(), null, null,
                    "remark", "备注", before.getRemark(), update.getRemark(), "update", null, null);
        }
    }

    private void recordSpaceChanges(SalesControlSpace before, SalesControlSpace update)
    {
        SalesControlBuilding building = salesControlMapper.selectBuildingById(before.getBuildingId());
        String buildingName = building == null ? null : building.getBuildingName();
        String spaceName = before.getUnitName();
        Long projectId = before.getProjectId();
        if (update.getFloorNo() != null)
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "floorNo", "楼层", before.getFloorNo(), update.getFloorNo(), "update", null, null);
        }
        if (update.getUnitName() != null && !update.getUnitName().isEmpty())
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "unitName", "房号", before.getUnitName(), update.getUnitName(), "update", null, null);
        }
        if (update.getArea() != null)
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "area", "面积", before.getArea(), update.getArea(), "update", null, null);
        }
        if (update.getStatus() != null && !update.getStatus().isEmpty())
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "status", "状态", changeStatusLabel(before.getStatus()), changeStatusLabel(update.getStatus()), "update", null, null);
        }
        if (update.getStatusText() != null)
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "statusText", "状态备注", before.getStatusText(), update.getStatusText(), "update", null, null);
        }
        if (update.getBuyerName() != null)
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "buyerName", "企业/客户", before.getBuyerName(), update.getBuyerName(), "update", null, null);
        }
        if (update.getBuyerCode() != null)
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "buyerCode", "企业编码", before.getBuyerCode(), update.getBuyerCode(), "update", null, null);
        }
        if (update.getFillColor() != null)
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "fillColor", "颜色", before.getFillColor(), update.getFillColor(), "update", null, null);
        }
        if (update.getRemark() != null)
        {
            recordChange(projectId, "space", before.getSpaceId(), spaceName, before.getBuildingId(), buildingName,
                    before.getSpaceId(), spaceName, "remark", "备注", before.getRemark(), update.getRemark(), "update", null, null);
        }
    }

    private void recordImportChange(Long projectId, SalesControlImportBatch batch, Long operatorId, String operatorName)
    {
        if (batch == null)
        {
            return;
        }
        String newValue = "文件：" + nvl(batch.getFileName())
                + "；楼栋：" + nvl(batch.getTotalBuildings())
                + "；房源：" + nvl(batch.getTotalSpaces())
                + "；问题：" + nvl(batch.getIssueCount());
        recordChange(projectId, "import", batch.getBatchId(), batch.getFileName(), null, null, null, null,
                "fileName", "导入文件", null, newValue, "import", operatorId, operatorName);
    }

    private void recordChange(Long projectId, String targetType, Long targetId, String targetName,
                              Long buildingId, String buildingName, Long spaceId, String spaceName,
                              String fieldName, String fieldLabel, Object oldValue, Object newValue,
                              String changeType, Long operatorId, String operatorName)
    {
        String oldText = valueText(oldValue);
        String newText = valueText(newValue);
        if (Objects.equals(oldText, newText))
        {
            return;
        }
        SalesControlChangeLog log = new SalesControlChangeLog();
        log.setProjectId(projectId);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setTargetName(targetName);
        log.setBuildingId(buildingId);
        log.setBuildingName(buildingName);
        log.setSpaceId(spaceId);
        log.setSpaceName(spaceName);
        log.setFieldName(fieldName);
        log.setFieldLabel(fieldLabel);
        log.setOldValue(limitText(oldText));
        log.setNewValue(limitText(newText));
        log.setChangeType(changeType);
        log.setSource("销控页面");
        log.setOperatorId(operatorId != null ? operatorId : currentOperatorId());
        log.setOperatorName(operatorName != null && !operatorName.isEmpty() ? operatorName : currentOperatorName());
        salesControlMapper.insertChangeLog(log);
    }

    private Long currentOperatorId()
    {
        try
        {
            return SecurityUtils.getUserId();
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String currentOperatorName()
    {
        try
        {
            return SecurityUtils.getLoginUser().getUser().getNickName();
        }
        catch (Exception e)
        {
            return "";
        }
    }

    private String valueText(Object value)
    {
        if (value == null)
        {
            return "";
        }
        if (value instanceof BigDecimal)
        {
            return ((BigDecimal) value).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value).trim();
    }

    private String limitText(String value)
    {
        if (value == null || value.length() <= 1000)
        {
            return value;
        }
        return value.substring(0, 1000);
    }

    private String nvl(Object value)
    {
        return value == null ? "" : String.valueOf(value);
    }

    private String changeStatusLabel(String status)
    {
        if ("available".equals(status)) return "空置";
        if ("sold".equals(status)) return "已售";
        if ("rented".equals(status)) return "已出租";
        if ("reserved".equals(status)) return "预留";
        if ("government_buyback".equals(status)) return "政府回购";
        if ("mixed".equals(status)) return "混合";
        if ("unknown".equals(status)) return "未知";
        return valueText(status);
    }

    @Override
    public void exportBoard(HttpServletResponse response) throws Exception
    {
        Map<String, Object> board = getBoardData();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> buildings = (List<Map<String, Object>>) board.get("buildings");
        exportBoardWithTemplate(response, ensureProjectId(), buildings);
    }

    private void exportBoardWithTemplate(HttpServletResponse response, Long projectId, List<Map<String, Object>> buildings) throws Exception
    {
        try (InputStream template = openExportTemplate(projectId))
        {
            try (XSSFWorkbook workbook = (XSSFWorkbook) WorkbookFactory.create(template))
            {
                Sheet sheet = workbook.getSheetAt(0);
                workbook.setSheetName(0, EXPORT_SHEET_NAME);
                renderSalesControlTemplate(workbook, sheet, buildings == null ? Collections.emptyList() : buildings);
                writeWorkbookResponse(response, workbook);
            }
        }
    }

    private void renderSalesControlTemplate(XSSFWorkbook workbook, Sheet sheet, List<Map<String, Object>> buildings)
    {
        Map<String, Map<String, Object>> buildingMap = mapBuildingsByCode(buildings);
        for (Region region : buildRegions())
        {
            Map<String, Object> building = buildingMap.get(region.code);
            if (building == null)
            {
                continue;
            }
            @SuppressWarnings("unchecked")
            List<SalesControlSpace> spaces = (List<SalesControlSpace>) building.get("spaces");
            if (spaces == null)
            {
                continue;
            }
            int fallbackIndex = 0;
            for (SalesControlSpace space : spaces)
            {
                Cell target = locateExportCell(sheet, region, space, fallbackIndex++);
                if (target == null)
                {
                    continue;
                }
                if (!shouldPreserveTemplateCell(region, space))
                {
                    target.setCellValue(exportCellText(space));
                }
                String fillColor = exportFillColor(region, space);
                if (fillColor != null)
                {
                    applyFillColor(workbook, target, fillColor);
                }
            }
            restoreDormitoryTitleFill(workbook, sheet, region);
        }
    }

    private InputStream openExportTemplate(Long projectId)
    {
        SalesControlImportBatch batch = salesControlMapper.selectLatestCommittedImportBatchWithSnapshot(projectId);
        if (batch != null && batch.getTemplateSnapshot() != null && batch.getTemplateSnapshot().length > 0)
        {
            return new ByteArrayInputStream(batch.getTemplateSnapshot());
        }
        InputStream template = getClass().getClassLoader().getResourceAsStream(EXPORT_TEMPLATE);
        if (template == null)
        {
            throw new ServiceException("销控导出模板不存在");
        }
        return template;
    }

    private Map<String, Map<String, Object>> mapBuildingsByCode(List<Map<String, Object>> buildings)
    {
        Map<String, Map<String, Object>> result = new HashMap<>();
        for (Map<String, Object> building : buildings)
        {
            String code = stringValue(building.get("buildingCode"));
            String name = stringValue(building.get("buildingName"));
            boolean dormitory = Integer.valueOf(1).equals(building.get("buildingType"));
            if (!code.isEmpty())
            {
                result.put(code, building);
            }
            if (!name.isEmpty())
            {
                result.put(name, building);
                Matcher matcher = Pattern.compile("(\\d+)").matcher(name);
                if (matcher.find())
                {
                    String number = matcher.group(1);
                    if (dormitory)
                    {
                        result.put("D" + number, building);
                    }
                    else if (name.contains("#"))
                    {
                        result.put(number + "#", building);
                    }
                }
            }
        }
        return result;
    }

    private void clearRegion(XSSFWorkbook workbook, Sheet sheet, Region region)
    {
        for (int rowIndex = region.r1; rowIndex <= region.r2; rowIndex++)
        {
            Row row = getOrCreateRow(sheet, rowIndex - 1);
            for (int colIndex = region.c1; colIndex <= region.c2; colIndex++)
            {
                Cell cell = getOrCreateCell(row, colIndex - 1);
                cell.setBlank();
                applyFillColor(workbook, cell, EMPTY_COLOR);
            }
        }
    }

    private void writeArea(Sheet sheet, Region region, Object totalArea)
    {
        if (totalArea == null)
        {
            return;
        }
        Row row = sheet.getRow(region.r1 - 3);
        if (row == null)
        {
            return;
        }
        Cell cell = row.getCell(region.c1 - 1);
        if (cell == null)
        {
            return;
        }
        BigDecimal area = toBigDecimal(totalArea);
        if (area != null)
        {
            cell.setCellValue(area.setScale(2, RoundingMode.HALF_UP).toPlainString());
        }
    }

    private Cell locateExportCell(Sheet sheet, Region region, SalesControlSpace space, int fallbackIndex)
    {
        Cell cell = cellBySourceRef(sheet, region, space.getSourceCell());
        if (cell != null)
        {
            return cell;
        }
        int row = exportRow(region, space);
        int col = exportCol(region, space, fallbackIndex);
        if (row < region.r1 || row > region.r2 || col < region.c1 || col > region.c2)
        {
            return null;
        }
        return displayCellAt(sheet, row, col);
    }

    private Cell cellBySourceRef(Sheet sheet, Region region, String sourceCell)
    {
        if (sourceCell == null || sourceCell.isEmpty())
        {
            return null;
        }
        try
        {
            CellReference reference = new CellReference(sourceCell);
            int row = reference.getRow() + 1;
            int col = reference.getCol() + 1;
            if (row < region.r1 || row > region.r2 || col < region.c1 || col > region.c2)
            {
                return null;
            }
            return displayCellAt(sheet, row, col);
        }
        catch (IllegalArgumentException e)
        {
            return null;
        }
    }

    private int exportRow(Region region, SalesControlSpace space)
    {
        int floor = space.getFloorNo() == null ? 1 : space.getFloorNo();
        if (region.dormitory)
        {
            return region.r1 + Math.max(2, Math.min(region.r2 - region.r1, floor + 1));
        }
        return region.r1 + Math.max(0, Math.min(region.r2 - region.r1, floor - 1));
    }

    private int exportCol(Region region, SalesControlSpace space, int fallbackIndex)
    {
        String unit = space.getUnitName();
        if (unit != null && unit.matches("\\d{3}"))
        {
            int room = Integer.parseInt(unit.substring(1));
            if (room >= 1 && room <= (region.c2 - region.c1 + 1))
            {
                if (!region.dormitory)
                {
                    return region.c1 + (region.c2 - region.c1 + 1) - room;
                }
                return region.c1 + room - 1;
            }
        }
        return region.c1 + Math.floorMod(fallbackIndex, Math.max(1, region.c2 - region.c1 + 1));
    }

    private String exportCellText(SalesControlSpace space)
    {
        String raw = cleanRentSaleSpaceText(space.getRawText());
        String rawForMatch = trimCellText(raw);
        if (!rawForMatch.isEmpty())
        {
            String unit = stringValue(space.getUnitName());
            if (!"available".equals(space.getStatus()) && !unit.isEmpty() && rawForMatch.equals(unit))
            {
                return rawForMatch + exportStatusLabel(space.getStatus());
            }
            return raw;
        }
        String statusText = cleanRentSaleSpaceText(space.getStatusText());
        if (!trimCellText(statusText).isEmpty())
        {
            return statusText;
        }
        if (!"available".equals(space.getStatus()))
        {
            String unit = stringValue(space.getUnitName());
            String label = exportStatusLabel(space.getStatus());
            return unit.isEmpty() ? label : unit + label;
        }
        return "";
    }

    private boolean shouldPreserveTemplateCell(Region region, SalesControlSpace space)
    {
        return hasSourceCell(space) && (!hasStoredCellText(space) || !isSourceCellInsideRegion(region, space.getSourceCell()));
    }

    private boolean hasSourceCell(SalesControlSpace space)
    {
        return space != null && space.getSourceCell() != null && !space.getSourceCell().isEmpty();
    }

    private boolean hasStoredCellText(SalesControlSpace space)
    {
        if (space == null)
        {
            return false;
        }
        return !trimCellText(cleanRentSaleSpaceText(space.getRawText())).isEmpty()
                || !trimCellText(cleanRentSaleSpaceText(space.getStatusText())).isEmpty();
    }

    private String trimCellText(String text)
    {
        return text == null ? "" : text.replace("\r\n", "\n").replace('\r', '\n').trim();
    }

    private String formattedCellText(Cell cell)
    {
        return cell == null ? "" : normalizeLineEndings(new DataFormatter().formatCellValue(cell));
    }

    private String normalizeLineEndings(String text)
    {
        return text == null ? "" : text.replace("\r\n", "\n").replace('\r', '\n');
    }

    private Cell displayCellAt(Sheet sheet, int row, int col)
    {
        CellRangeAddress merged = mergedRegionAt(sheet, row, col);
        int targetRow = merged == null ? row : merged.getFirstRow() + 1;
        int targetCol = merged == null ? col : merged.getFirstColumn() + 1;
        return getOrCreateCell(getOrCreateRow(sheet, targetRow - 1), targetCol - 1);
    }

    private String exportStatusLabel(String status)
    {
        if ("sold".equals(status)) return "\u5df2\u552e";
        if ("rented".equals(status)) return "\u5df2\u51fa\u79df";
        if ("reserved".equals(status)) return "\u9884\u7559";
        if ("government_buyback".equals(status)) return "\u653f\u5e9c\u56de\u8d2d";
        if ("available".equals(status)) return "\u7a7a\u7f6e";
        return "\u672a\u77e5";
    }

    private String exportFillColor(Region region, SalesControlSpace space)
    {
        if ("available".equals(space.getStatus()))
        {
            String color = space.getFillColor();
            return color != null && color.matches("[0-9A-Fa-f]{8}") ? color.toUpperCase() : null;
        }
        String color = space.getFillColor();
        if (color != null && color.matches("[0-9A-Fa-f]{8}"))
        {
            return color.toUpperCase();
        }
        if (shouldPreserveTemplateCell(region, space))
        {
            return null;
        }
        return "FFFFFF00";
    }

    private boolean isSourceCellInsideRegion(Region region, String sourceCell)
    {
        if (region == null || sourceCell == null || sourceCell.isEmpty())
        {
            return false;
        }
        try
        {
            CellReference reference = new CellReference(sourceCell);
            int row = reference.getRow() + 1;
            int col = reference.getCol() + 1;
            return row >= region.r1 && row <= region.r2 && col >= region.c1 && col <= region.c2;
        }
        catch (IllegalArgumentException e)
        {
            return false;
        }
    }

    private void replaceAvailableFill(XSSFWorkbook workbook, Sheet sheet, Region region)
    {
        if (region.dormitory)
        {
            return;
        }
        for (int rowIndex = region.r1; rowIndex <= region.r2; rowIndex++)
        {
            Row row = sheet.getRow(rowIndex - 1);
            if (row == null)
            {
                continue;
            }
            for (int colIndex = region.c1; colIndex <= region.c2; colIndex++)
            {
                Cell cell = row.getCell(colIndex - 1);
                if (cell != null && EMPTY_COLOR.equals(getFillColor(cell)))
                {
                    applyFillColor(workbook, cell, AVAILABLE_COLOR);
                }
            }
        }
    }

    private void restoreDormitoryTitleFill(XSSFWorkbook workbook, Sheet sheet, Region region)
    {
        if (!region.dormitory)
        {
            return;
        }
        Cell titleCell = displayCellAt(sheet, region.r1, region.c1);
        applyFillColor(workbook, titleCell, DORMITORY_TITLE_COLOR);
    }

    private void applyFillColor(XSSFWorkbook workbook, Cell cell, String argb)
    {
        if (cell == null || argb == null || !argb.matches("[0-9A-Fa-f]{8}"))
        {
            return;
        }
        XSSFCellStyle style = workbook.createCellStyle();
        CellStyle original = cell.getCellStyle();
        if (original != null)
        {
            style.cloneStyleFrom(original);
        }
        int red = Integer.parseInt(argb.substring(2, 4), 16);
        int green = Integer.parseInt(argb.substring(4, 6), 16);
        int blue = Integer.parseInt(argb.substring(6, 8), 16);
        style.setFillForegroundColor(new XSSFColor(new java.awt.Color(red, green, blue), null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        cell.setCellStyle(style);
    }

    private Row getOrCreateRow(Sheet sheet, int rowIndex)
    {
        Row row = sheet.getRow(rowIndex);
        return row == null ? sheet.createRow(rowIndex) : row;
    }

    private Cell getOrCreateCell(Row row, int colIndex)
    {
        Cell cell = row.getCell(colIndex);
        return cell == null ? row.createCell(colIndex) : cell;
    }

    private BigDecimal toBigDecimal(Object value)
    {
        if (value instanceof BigDecimal)
        {
            return (BigDecimal) value;
        }
        if (value instanceof Number)
        {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        try
        {
            String text = stringValue(value);
            return text.isEmpty() ? null : new BigDecimal(text);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private void writeWorkbookResponse(HttpServletResponse response, XSSFWorkbook workbook) throws Exception
    {
        String encoded = URLEncoder.encode(EXPORT_FILE_NAME, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        try (ServletOutputStream os = response.getOutputStream())
        {
            workbook.write(os);
        }
    }

    private boolean isAreaDetailWorkbook(Workbook workbook)
    {
        return workbook != null
                && workbook.getSheet("\u5c55\u5385\uff0c\u5382\u623f") != null
                && workbook.getSheet("1\u53f7\u804c\u5de5\u5bbf\u820d") != null
                && workbook.getSheet("5\u53f7\u804c\u5de5\u5bbf\u820d") != null;
    }

    private SalesControlImportPreview previewAreaDetailWorkbook(Workbook workbook, String fileName)
    {
        Map<String, SalesControlBuilding> buildingMap = seedBuildings();
        Map<String, SalesControlSpace> spaceMap = new LinkedHashMap<>();
        List<SalesControlImportIssue> issues = new ArrayList<>();

        for (int dormNo = 1; dormNo <= 5; dormNo++)
        {
            Sheet sheet = workbook.getSheet(dormNo + "\u53f7\u804c\u5de5\u5bbf\u820d");
            if (sheet == null)
            {
                addImportIssue(issues, "missing_sheet", "warning", "", "", "missing dormitory sheet");
                continue;
            }
            parseDormAreaDetailSheet(workbook, sheet, dormNo, buildingMap, spaceMap, issues);
        }

        Sheet factorySheet = workbook.getSheet("\u5c55\u5385\uff0c\u5382\u623f");
        if (factorySheet == null)
        {
            addImportIssue(issues, "missing_sheet", "error", "", "", "missing factory area sheet");
        }
        else
        {
            parseFactoryAreaDetailSheet(workbook, factorySheet, buildingMap, spaceMap, issues);
        }

        List<SalesControlBuilding> buildings = new ArrayList<>();
        for (SalesControlBuilding building : buildingMap.values())
        {
            if (hasParsedAreaDetailBuilding(spaceMap, building))
            {
                buildings.add(building);
            }
        }
        List<SalesControlSpace> spaces = new ArrayList<>(spaceMap.values());
        buildings.sort(Comparator.comparing(SalesControlBuilding::getBuildingType, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(SalesControlBuilding::getLayoutY, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(SalesControlBuilding::getLayoutX, Comparator.nullsLast(Integer::compareTo)));
        spaces.sort(Comparator.comparing(SalesControlSpace::getBuildingId, Comparator.nullsLast(Long::compareTo))
                .thenComparing(SalesControlSpace::getFloorNo, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(SalesControlSpace::getUnitName, Comparator.nullsLast(String::compareTo)));

        SalesControlImportPreview preview = new SalesControlImportPreview();
        preview.setFileName(fileName);
        preview.setImportType(IMPORT_TYPE_AREA_DETAIL);
        preview.setBuildings(buildings);
        preview.setSpaces(spaces);
        preview.setIssues(issues);
        preview.setSummary(buildSummary(buildings, spaces));
        String token = UUID.randomUUID().toString();
        preview.getSummary().put("token", token);
        preview.getSummary().put("importType", IMPORT_TYPE_AREA_DETAIL);
        preview.getSummary().put("updateMode", "area_detail_update");
        PREVIEW_CACHE.put(token, preview);
        return preview;
    }

    private boolean hasParsedAreaDetailBuilding(Map<String, SalesControlSpace> spaceMap, SalesControlBuilding building)
    {
        if (building == null || building.getBuildingId() == null)
        {
            return false;
        }
        for (SalesControlSpace space : spaceMap.values())
        {
            if (building.getBuildingId().equals(space.getBuildingId()))
            {
                return true;
            }
        }
        return false;
    }

    private void parseDormAreaDetailSheet(Workbook workbook, Sheet sheet, int dormNo,
                                          Map<String, SalesControlBuilding> buildingMap,
                                          Map<String, SalesControlSpace> spaceMap,
                                          List<SalesControlImportIssue> issues)
    {
        SalesControlBuilding building = buildingMap.get("D" + dormNo);
        if (building == null)
        {
            return;
        }
        List<int[]> tables = findDormAreaDetailTables(workbook, sheet);
        if (tables.isEmpty())
        {
            addImportIssue(issues, "invalid_sheet", "warning", sheet.getSheetName(), "", "missing room/area headers");
            return;
        }
        BigDecimal totalArea = BigDecimal.ZERO;
        boolean hasArea = false;
        for (int rowIndex = 2; rowIndex <= sheet.getLastRowNum(); rowIndex++)
        {
            for (int[] table : tables)
            {
                String fullRoom = getCellText(workbook, sheet, rowIndex, table[0]);
                if (fullRoom.isEmpty() || !fullRoom.contains("-"))
                {
                    continue;
                }
                BigDecimal area = parseDecimal(getCellText(workbook, sheet, rowIndex, table[1]));
                String remark = table[2] >= 0 ? getCellText(workbook, sheet, rowIndex, table[2]) : "";
                String shortRoom = shortRoomName(fullRoom);
                SalesControlSpace space = areaDetailSpace(building, fullRoom, shortRoom, area, remark,
                        new CellReference(rowIndex, table[0]).formatAsString());
                spaceMap.put(spaceKey(building.getBuildingCode(), space.getFloorNo(), shortRoom), space);
                if (area != null)
                {
                    totalArea = totalArea.add(area);
                    hasArea = true;
                }
            }
        }
        if (hasArea)
        {
            building.setTotalArea(totalArea.setScale(2, RoundingMode.HALF_UP));
        }
    }

    private List<int[]> findDormAreaDetailTables(Workbook workbook, Sheet sheet)
    {
        List<int[]> tables = new ArrayList<>();
        Row header = sheet.getRow(1);
        if (header == null)
        {
            return tables;
        }
        int lastCell = Math.max(header.getLastCellNum(), 0);
        for (int col = 0; col < lastCell; col++)
        {
            String title = getCellText(workbook, sheet, 1, col);
            if (!title.contains("\u623f\u53f7"))
            {
                continue;
            }
            int areaCol = findHeaderCol(workbook, sheet, 1, col + 1, Math.min(lastCell - 1, col + 3), "\u9762\u79ef");
            int remarkCol = findHeaderCol(workbook, sheet, 1, col + 1, Math.min(lastCell - 1, col + 5), "\u5907\u6ce8");
            tables.add(new int[] {col, areaCol >= 0 ? areaCol : col + 1, remarkCol});
        }
        return tables;
    }

    private void parseFactoryAreaDetailSheet(Workbook workbook, Sheet sheet,
                                             Map<String, SalesControlBuilding> buildingMap,
                                             Map<String, SalesControlSpace> spaceMap,
                                             List<SalesControlImportIssue> issues)
    {
        Row header = sheet.getRow(1);
        if (header == null)
        {
            addImportIssue(issues, "invalid_sheet", "error", sheet.getSheetName(), "", "missing factory headers");
            return;
        }
        int lastCell = Math.max(header.getLastCellNum(), 0);
        int buildingCol = findHeaderCol(workbook, sheet, 1, 0, lastCell - 1, "\u5e62\u53f7");
        int roomCol = findHeaderCol(workbook, sheet, 1, 0, lastCell - 1, "\u623f\u53f7");
        int areaCol = findHeaderCol(workbook, sheet, 1, 0, lastCell - 1, "\u5efa\u7b51\u9762\u79ef");
        int totalCol = findHeaderCol(workbook, sheet, 1, 0, lastCell - 1, "\u6574\u5e62\u9762\u79ef");
        int remarkCol = findHeaderCol(workbook, sheet, 1, 0, lastCell - 1, "\u5907\u6ce8");
        if (buildingCol < 0 || roomCol < 0 || areaCol < 0)
        {
            addImportIssue(issues, "invalid_sheet", "error", sheet.getSheetName(), "", "missing building/room/area columns");
            return;
        }

        Map<String, BigDecimal> totalByCode = new HashMap<>();
        Map<String, BigDecimal> sumByCode = new HashMap<>();
        for (int rowIndex = 2; rowIndex <= sheet.getLastRowNum(); rowIndex++)
        {
            String buildingNo = getCellText(workbook, sheet, rowIndex, buildingCol);
            String fullRoom = getCellText(workbook, sheet, rowIndex, roomCol);
            if (buildingNo.isEmpty() || fullRoom.isEmpty())
            {
                continue;
            }
            String buildingCode = buildingNo.replace("#", "").trim() + "#";
            SalesControlBuilding building = buildingMap.get(buildingCode);
            if (building == null)
            {
                addImportIssue(issues, "unknown_building", "warning",
                        new CellReference(rowIndex, buildingCol).formatAsString(), buildingNo, "unknown building");
                continue;
            }
            BigDecimal area = parseDecimal(getCellText(workbook, sheet, rowIndex, areaCol));
            BigDecimal wholeArea = totalCol >= 0 ? parseDecimal(getCellText(workbook, sheet, rowIndex, totalCol)) : null;
            if (wholeArea != null && wholeArea.compareTo(BigDecimal.ZERO) > 0)
            {
                totalByCode.put(buildingCode, wholeArea);
            }
            if (area != null)
            {
                sumByCode.put(buildingCode, sumByCode.getOrDefault(buildingCode, BigDecimal.ZERO).add(area));
            }
            String remark = remarkCol >= 0 ? getCellText(workbook, sheet, rowIndex, remarkCol) : "";
            String shortRoom = shortRoomName(fullRoom);
            SalesControlSpace space = areaDetailSpace(building, fullRoom, shortRoom, area, remark,
                    new CellReference(rowIndex, roomCol).formatAsString());
            spaceMap.put(spaceKey(buildingCode, space.getFloorNo(), shortRoom), space);
        }
        for (Map.Entry<String, BigDecimal> entry : sumByCode.entrySet())
        {
            SalesControlBuilding building = buildingMap.get(entry.getKey());
            if (building != null)
            {
                BigDecimal area = totalByCode.getOrDefault(entry.getKey(), entry.getValue());
                building.setTotalArea(area.setScale(2, RoundingMode.HALF_UP));
            }
        }
    }

    private int findHeaderCol(Workbook workbook, Sheet sheet, int rowIndex, int startCol, int endCol, String keyword)
    {
        for (int col = Math.max(0, startCol); col <= endCol; col++)
        {
            if (getCellText(workbook, sheet, rowIndex, col).contains(keyword))
            {
                return col;
            }
        }
        return -1;
    }

    private SalesControlSpace areaDetailSpace(SalesControlBuilding building, String fullRoom, String unitName,
                                              BigDecimal area, String remark, String sourceCell)
    {
        SalesControlSpace space = new SalesControlSpace();
        space.setBuildingId(building.getBuildingId());
        space.setFloorNo(floorFromRoom(unitName));
        space.setUnitName(unitName);
        space.setArea(area);
        space.setSourceCell(sourceCell);
        space.setRemark(fullRoom);
        String text = normalizeText(remark);
        if (!text.isEmpty())
        {
            space.setStatus(resolveAreaDetailStatus(text));
            space.setStatusText(text);
            space.setRawText(text);
        }
        return space;
    }

    private String getCellText(Workbook workbook, Sheet sheet, int rowIndex, int colIndex)
    {
        if (sheet == null || rowIndex < 0 || colIndex < 0)
        {
            return "";
        }
        Cell cell = sourceCell(sheet, rowIndex + 1, colIndex + 1);
        if (cell == null)
        {
            return "";
        }
        DataFormatter formatter = new DataFormatter();
        try
        {
            return normalizeText(formatter.formatCellValue(cell, workbook.getCreationHelper().createFormulaEvaluator()));
        }
        catch (RuntimeException e)
        {
            return normalizeText(formatter.formatCellValue(cell));
        }
    }

    private BigDecimal parseDecimal(String text)
    {
        String value = normalizeText(text).replace(",", "");
        Matcher matcher = AREA_PATTERN.matcher(value);
        if (!matcher.find())
        {
            return null;
        }
        try
        {
            return new BigDecimal(matcher.group(1));
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private String shortRoomName(String fullRoom)
    {
        String text = normalizeText(fullRoom);
        int split = text.lastIndexOf('-');
        return split >= 0 && split + 1 < text.length() ? text.substring(split + 1).trim() : text;
    }

    private Integer floorFromRoom(String unitName)
    {
        String text = normalizeText(unitName);
        Matcher matcher = Pattern.compile("(\\d+)").matcher(text);
        if (matcher.find())
        {
            String digits = matcher.group(1);
            if (digits.length() >= 3)
            {
                return Integer.valueOf(digits.substring(0, digits.length() - 2));
            }
        }
        return null;
    }

    private String resolveAreaDetailStatus(String remark)
    {
        String text = normalizeText(remark);
        if (text.contains("\u653f\u5e9c\u56de\u8d2d")) return "government_buyback";
        if (text.contains("\u9884\u7559") || text.contains("\u9884\u5b9a") || text.contains("\u9884\u8ba2")) return "reserved";
        if (text.contains("\u51fa\u79df") || text.contains("\u5df2\u79df")) return "rented";
        if (text.contains("\u5df2\u552e") || text.contains("\u5df2\u51fa\u552e")) return "sold";
        return "reserved";
    }

    private void addImportIssue(List<SalesControlImportIssue> issues, String issueType, String severity,
                                String sourceCell, String rawText, String message)
    {
        SalesControlImportIssue issue = new SalesControlImportIssue();
        issue.setIssueType(issueType);
        issue.setSeverity(severity);
        issue.setSourceCell(sourceCell);
        issue.setRawText(rawText);
        issue.setMessage(message);
        issues.add(issue);
    }

    private SalesControlImportBatch commitAreaDetailPreview(String token, SalesControlImportPreview preview,
                                                            String fileName, Long operatorId, String operatorName)
    {
        Long projectId = ensureProjectId();
        SalesControlImportBatch batch = new SalesControlImportBatch();
        batch.setProjectId(projectId);
        batch.setFileName(fileName != null && !fileName.isEmpty() ? fileName : preview.getFileName());
        batch.setTotalBuildings(preview.getBuildings().size());
        batch.setTotalSpaces(preview.getSpaces().size());
        batch.setIssueCount(preview.getIssues().size());
        batch.setOperatorId(operatorId);
        batch.setOperatorName(operatorName);
        batch.setStatus("committed_area_detail");
        salesControlMapper.insertImportBatch(batch);

        Map<Long, Long> buildingIdMap = new HashMap<>();
        for (SalesControlBuilding building : preview.getBuildings())
        {
            Long previewBuildingId = building.getBuildingId();
            SalesControlBuilding existing = salesControlMapper.selectBuildingByCode(projectId, building.getBuildingCode());
            if (existing == null)
            {
                building.setProjectId(projectId);
                building.setBuildingId(null);
                salesControlMapper.insertBuilding(building);
                buildingIdMap.put(previewBuildingId, building.getBuildingId());
            }
            else
            {
                SalesControlBuilding update = new SalesControlBuilding();
                update.setBuildingId(existing.getBuildingId());
                update.setTotalArea(building.getTotalArea());
                update.setFloors(building.getFloors());
                salesControlMapper.updateBuilding(update);
                buildingIdMap.put(previewBuildingId, existing.getBuildingId());
            }
        }

        for (SalesControlSpace space : preview.getSpaces())
        {
            Long actualBuildingId = buildingIdMap.get(space.getBuildingId());
            if (actualBuildingId != null)
            {
                commitAreaDetailSpace(projectId, actualBuildingId, space);
            }
        }

        for (SalesControlImportIssue issue : preview.getIssues())
        {
            issue.setBatchId(batch.getBatchId());
            salesControlMapper.insertImportIssue(issue);
        }
        recordImportChange(projectId, batch, operatorId, operatorName);
        PREVIEW_CACHE.remove(token);
        return batch;
    }

    private void commitAreaDetailSpace(Long projectId, Long buildingId, SalesControlSpace source)
    {
        String fullRoom = normalizeText(source.getRemark());
        String unitName = normalizeText(source.getUnitName());
        SalesControlSpace existing = salesControlMapper.selectSpaceByRoomAliases(projectId, buildingId, fullRoom, unitName);
        if (existing == null && !unitName.isEmpty())
        {
            existing = salesControlMapper.selectSpaceByNaturalKey(projectId, buildingId, unitName);
        }

        if (existing == null)
        {
            source.setProjectId(projectId);
            source.setBuildingId(buildingId);
            if (source.getStatus() == null || source.getStatus().isEmpty())
            {
                source.setStatus("available");
            }
            salesControlMapper.insertSpace(source);
            return;
        }

        SalesControlSpace update = new SalesControlSpace();
        update.setSpaceId(existing.getSpaceId());
        update.setFloorNo(source.getFloorNo());
        update.setArea(source.getArea());
        update.setRemark(fullRoom);
        salesControlMapper.updateSpace(update);
    }

    private void parseFactoryRegion(Sheet sheet, Region region, Map<String, SalesControlBuilding> buildingMap, Map<String, SalesControlSpace> spaceMap)
    {
        SalesControlBuilding building = buildingMap.get(region.code);
        if (building == null)
        {
            return;
        }
        building.setSourceCell(region.sourceCell);
        BigDecimal parsedArea = parseRegionArea(sheet, region);
        if (parsedArea != null)
        {
            building.setTotalArea(parsedArea);
        }
        if (parseStandardFactoryGridRegion(sheet, region, building, spaceMap))
        {
            return;
        }
        if (parseWholeFactoryRegion(sheet, region, building, spaceMap))
        {
            return;
        }
        for (int rowIndex = region.r1; rowIndex <= region.r2; rowIndex++)
        {
            int floor = floorForRow(sheet, rowIndex, region);
            List<Segment> segments = collectSegments(sheet, rowIndex, region);
            if (segments.isEmpty())
            {
                continue;
            }

            if (hasMultipleMeaningfulSegments(segments))
            {
                int index = 0;
                int count = meaningfulSegmentCount(segments);
                for (Segment segment : segments)
                {
                    if (!segment.hasSignal())
                    {
                        continue;
                    }
                    String unit = unitForSegment(segment, floor, index, count);
                    upsertSpace(spaceMap, region, building, floor, unit, segment.text, segment.color, segment.cellRef);
                    index++;
                }
            }
            else
            {
                Segment dominant = dominantSegment(segments);
                if (dominant == null || !dominant.hasSignal())
                {
                    continue;
                }
                String unit = unitForSegment(dominant, floor, 0, 1);
                upsertSpace(spaceMap, region, building, floor, unit, dominant.text, dominant.color, dominant.cellRef);
            }
        }
    }

    private boolean parseStandardFactoryGridRegion(Sheet sheet, Region region, SalesControlBuilding building,
                                                   Map<String, SalesControlSpace> spaceMap)
    {
        if (region.dormitory || region.c2 - region.c1 + 1 != 4 || region.r2 - region.r1 + 1 != 5)
        {
            return false;
        }

        List<Segment> firstFloorSignals = signalSegments(collectSegments(sheet, region.r1, region));
        List<Segment> upperFloorSignals = new ArrayList<>();
        Segment wholeBuildingStatus = null;
        for (Segment segment : firstFloorSignals)
        {
            if (wholeBuildingStatus == null && isWholeBuildingStatusForRegion(region, segment.text))
            {
                wholeBuildingStatus = segment;
            }
        }
        for (int rowIndex = region.r1 + 1; rowIndex <= region.r2; rowIndex++)
        {
            Segment dominant = dominantSegment(collectSegments(sheet, rowIndex, region));
            if (dominant != null && dominant.hasSignal())
            {
                upperFloorSignals.add(dominant);
                if (wholeBuildingStatus == null && isWholeBuildingStatusForRegion(region, dominant.text))
                {
                    wholeBuildingStatus = dominant;
                }
            }
        }
        if (wholeBuildingStatus != null && firstFloorSignals.size() < (region.c2 - region.c1 + 1))
        {
            inheritWholeFactoryStatusToGrid(sheet, region, building, spaceMap, wholeBuildingStatus);
            return true;
        }
        if (firstFloorSignals.size() + upperFloorSignals.size() < 2)
        {
            if (wholeBuildingStatus == null)
            {
                return false;
            }
            inheritWholeFactoryStatusToGrid(sheet, region, building, spaceMap, wholeBuildingStatus);
            return true;
        }

        int index = 0;
        int count = firstFloorSignals.size();
        for (Segment segment : firstFloorSignals)
        {
            String unit = unitForSegment(segment, 1, index, count);
            upsertSpace(spaceMap, region, building, 1, unit, segment.text, segment.color, segment.cellRef);
            index++;
        }

        for (int rowIndex = region.r1 + 1; rowIndex <= region.r2; rowIndex++)
        {
            int floor = floorForRow(sheet, rowIndex, region);
            Segment dominant = dominantSegment(collectSegments(sheet, rowIndex, region));
            if (dominant == null || !dominant.hasSignal())
            {
                continue;
            }
            String unit = unitForSegment(dominant, floor, 0, 1);
            upsertSpace(spaceMap, region, building, floor, unit, dominant.text, dominant.color, dominant.cellRef);
        }
        return true;
    }

    private void inheritWholeFactoryStatusToGrid(Sheet sheet, Region region, SalesControlBuilding building,
                                                 Map<String, SalesControlSpace> spaceMap, Segment wholeBuildingStatus)
    {
        for (int colIndex = region.c1; colIndex <= region.c2; colIndex++)
        {
            int index = colIndex - region.c1;
            String unit = String.valueOf(100 + (region.c2 - region.c1 + 1 - index));
            upsertInheritedSpace(spaceMap, region, building, 1, unit,
                    wholeBuildingStatus.text, wholeBuildingStatus.color, cellRefAt(sheet, region.r1, colIndex));
        }
        for (int rowIndex = region.r1 + 1; rowIndex <= region.r2; rowIndex++)
        {
            int floor = floorForRow(sheet, rowIndex, region);
            upsertInheritedSpace(spaceMap, region, building, floor, String.valueOf(floor * 100 + 1),
                    wholeBuildingStatus.text, wholeBuildingStatus.color, cellRefAt(sheet, rowIndex, region.c1));
        }
    }

    private void upsertInheritedSpace(Map<String, SalesControlSpace> spaceMap, Region region, SalesControlBuilding building,
                                      Integer floor, String unit, String statusSource, String color, String cellRef)
    {
        if (containsRentSaleMarker(statusSource))
        {
            markRentSale(building);
        }
        String key = spaceKey(region.code, floor, unit);
        SalesControlSpace space = spaceMap.get(key);
        if (space == null)
        {
            space = new SalesControlSpace();
            space.setBuildingId(building.getBuildingId());
            space.setFloorNo(floor);
            space.setUnitName(unit);
            spaceMap.put(key, space);
        }
        space.setStatus(resolveStatus(statusSource, color));
        space.setStatusText("");
        space.setBuyerName(resolveBuyerName(color));
        space.setBuyerCode(resolveBuyerName(color));
        space.setFillColor(color);
        space.setSourceCell(cellRef);
        space.setRawText("");
    }

    private String cellRefAt(Sheet sheet, int row, int col)
    {
        Cell source = sourceCell(sheet, row, col);
        return source == null ? new CellReference(row - 1, col - 1).formatAsString() : new CellReference(source).formatAsString();
    }

    private boolean isWholeBuildingStatusForRegion(Region region, String text)
    {
        String value = normalizeText(text);
        return value.contains(region.code) && firstUnit(value) == null && isWholeBuildingStatusText(value);
    }

    private List<Segment> signalSegments(List<Segment> segments)
    {
        List<Segment> result = new ArrayList<>();
        for (Segment segment : segments)
        {
            if (segment.hasSignal())
            {
                result.add(segment);
            }
        }
        return result;
    }

    private void parseDormitoryRegion(Sheet sheet, Region region, Map<String, SalesControlBuilding> buildingMap, Map<String, SalesControlSpace> spaceMap)
    {
        SalesControlBuilding building = buildingMap.get(region.code);
        if (building == null)
        {
            return;
        }
        building.setSourceCell(region.sourceCell);
        for (int rowIndex = region.r1; rowIndex <= region.r2; rowIndex++)
        {
            List<Segment> segments = collectSegments(sheet, rowIndex, region);
            Segment dominant = dominantSegment(segments);
            if (dominant == null || !dominant.hasSignal())
            {
                continue;
            }
            if ("FF92D050".equals(dominant.color))
            {
                building.setDescription(dominant.text);
                continue;
            }
            int floor = floorForRow(sheet, rowIndex, region);
            String unit = firstUnit(dominant.text);
            if (unit == null)
            {
                unit = floor + "F";
            }
            upsertSpace(spaceMap, region, building, floor, unit, dominant.text, dominant.color, dominant.cellRef);
        }
    }

    private void parseSpecialFlags(Sheet sheet, List<Region> regions, Map<String, SalesControlBuilding> buildingMap)
    {
        DataFormatter formatter = new DataFormatter();
        for (Row row : sheet)
        {
            for (Cell cell : row)
            {
                String text = normalizeText(formatter.formatCellValue(cell));
                if (!"▼".equals(text) && !"‖".equals(text) && !"⚡".equals(text))
                {
                    continue;
                }
                HorizontalAlignment alignment = cell.getCellStyle() == null ? null : cell.getCellStyle().getAlignment();
                Region target = flagTarget(regions, cell.getRowIndex() + 1, cell.getColumnIndex() + 1, alignment);
                if (target == null)
                {
                    continue;
                }
                SalesControlBuilding building = buildingMap.get(target.code);
                if (building == null)
                {
                    continue;
                }
                if ("▼".equals(text))
                {
                    building.setHasBasement(1);
                }
                else if ("‖".equals(text))
                {
                    building.setSplittable(1);
                }
                else
                {
                    building.setHasPowerRoom(1);
                }
            }
        }
    }

    private Region flagTarget(List<Region> regions, int row, int col, HorizontalAlignment alignment)
    {
        Region best = null;
        int bestDistance = Integer.MAX_VALUE;
        boolean defaultAlignment = alignment == null || alignment == HorizontalAlignment.GENERAL;
        for (Region region : regions)
        {
            if (region.dormitory || row < region.r1 || row > region.r2)
            {
                continue;
            }
            int distance;
            if (alignment == HorizontalAlignment.LEFT && region.c2 < col)
            {
                distance = col - region.c2;
            }
            else if (alignment == HorizontalAlignment.RIGHT && region.c1 > col)
            {
                distance = region.c1 - col;
            }
            else if (defaultAlignment && region.c2 < col)
            {
                distance = col - region.c2;
            }
            else if (defaultAlignment && region.c1 > col)
            {
                distance = (region.c1 - col) + 1000;
            }
            else
            {
                continue;
            }
            if (distance < bestDistance)
            {
                best = region;
                bestDistance = distance;
            }
        }
        return best;
    }

    private List<Segment> collectSegments(Sheet sheet, int rowIndex, Region region)
    {
        List<Segment> segments = new ArrayList<>();
        int col = region.c1;
        while (col <= region.c2)
        {
            CellRangeAddress merged = mergedRegionAt(sheet, rowIndex, col);
            int startCol = merged == null ? col : Math.max(region.c1, merged.getFirstColumn() + 1);
            int endCol = merged == null ? col : Math.min(region.c2, merged.getLastColumn() + 1);
            if (merged != null && merged.getFirstRow() != merged.getLastRow() && rowIndex > merged.getFirstRow() + 1)
            {
                col = endCol + 1;
                continue;
            }
            Cell source = sourceCell(sheet, rowIndex, col);
            String text = formattedCellText(source);
            String color = getFillColor(source);
            segments.add(new Segment(startCol, endCol, text, color, source == null ? "" : new CellReference(source).formatAsString()));
            col = endCol + 1;
        }
        return segments;
    }

    private boolean hasMultipleMeaningfulSegments(List<Segment> segments)
    {
        return meaningfulSegmentCount(segments) > 1;
    }

    private int meaningfulSegmentCount(List<Segment> segments)
    {
        int count = 0;
        for (Segment segment : segments)
        {
            if (segment.hasSignal())
            {
                count++;
            }
        }
        return count;
    }

    private Segment dominantSegment(List<Segment> segments)
    {
        Segment best = null;
        int bestWidth = -1;
        for (Segment segment : segments)
        {
            if (!segment.hasSignal())
            {
                continue;
            }
            int width = segment.c2 - segment.c1 + 1;
            if (best == null || width > bestWidth || (segment.text != null && segment.text.contains("已售")))
            {
                best = segment;
                bestWidth = width;
            }
        }
        return best;
    }

    private void upsertSpace(Map<String, SalesControlSpace> spaceMap, Region region, SalesControlBuilding building,
                             Integer floor, String unit, String text, String color, String cellRef)
    {
        if (containsRentSaleMarker(text))
        {
            markRentSale(building);
        }
        String cleanedText = cleanRentSaleSpaceText(text);
        String statusSource = stripRentSaleMarker(text);
        String key = spaceKey(region.code, floor, unit);
        SalesControlSpace space = spaceMap.get(key);
        if (space == null)
        {
            space = new SalesControlSpace();
            space.setBuildingId(building.getBuildingId());
            space.setFloorNo(floor);
            space.setUnitName(unit);
            spaceMap.put(key, space);
        }
        space.setStatus(resolveStatus(statusSource, color));
        space.setStatusText(extractStatusText(cleanedText));
        space.setBuyerName(resolveBuyerName(color));
        space.setBuyerCode(resolveBuyerName(color));
        space.setFillColor(color);
        space.setSourceCell(cellRef);
        space.setRawText(cleanedText);
    }

    private int floorForRow(Sheet sheet, int rowIndex, Region region)
    {
        Integer floor = readFloorFromRow(sheet, rowIndex - 1);
        if (floor != null)
        {
            return floor;
        }
        return Math.max(1, Math.min(region.floors, rowIndex - region.r1 + 1));
    }

    private BigDecimal parseRegionArea(Sheet sheet, Region region)
    {
        Row row = sheet.getRow(region.r1 - 2);
        if (row == null)
        {
            return null;
        }
        DataFormatter formatter = new DataFormatter();
        BigDecimal total = BigDecimal.ZERO;
        boolean found = false;
        for (int col = region.c1; col <= region.c2; col++)
        {
            Cell cell = row.getCell(col - 1);
            String text = cell == null ? "" : normalizeText(formatter.formatCellValue(cell));
            Matcher matcher = AREA_PATTERN.matcher(text);
            if (!matcher.find())
            {
                continue;
            }
            BigDecimal value = new BigDecimal(matcher.group(1));
            if (value.compareTo(BigDecimal.valueOf(1000)) <= 0)
            {
                continue;
            }
            total = total.add(value);
            found = true;
        }
        return found ? total : null;
    }

    private String firstUnit(String text)
    {
        if (text == null)
        {
            return null;
        }
        Matcher matcher = UNIT_PATTERN.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String unitForSegment(Segment segment, int floor, int index, int count)
    {
        String unit = firstUnit(segment.text);
        if (unit != null && unit.length() == 3)
        {
            int unitFloor = unit.charAt(0) - '0';
            if (unitFloor == floor || floor == 1)
            {
                return unit;
            }
        }
        int suffix = count > 1 ? count - index : 1;
        return String.valueOf(floor * 100 + suffix);
    }

    private String resolveStatus(String text, String color)
    {
        String value = stripRentSaleMarker(text);
        if (value.contains("政府回购")) return "government_buyback";
        if (value.contains("预留")) return "reserved";
        if (value.contains("出租")) return "rented";
        if (value.contains("已售") || isBuyerColor(color)) return "sold";
        return "available";
    }

    private String resolveBuyerName(String color)
    {
        if (!isBuyerColor(color))
        {
            return "";
        }
        return "企业批次-" + color.substring(Math.max(0, color.length() - 6));
    }

    private boolean isBuyerColor(String color)
    {
        return color != null
                && !EMPTY_COLOR.equals(color)
                && !AVAILABLE_COLOR.equals(color)
                && !"FFFFFFFF".equals(color);
    }

    private Cell sourceCell(Sheet sheet, int row, int col)
    {
        CellRangeAddress merged = mergedRegionAt(sheet, row, col);
        int sourceRow = merged == null ? row : merged.getFirstRow() + 1;
        int sourceCol = merged == null ? col : merged.getFirstColumn() + 1;
        Row r = sheet.getRow(sourceRow - 1);
        return r == null ? null : r.getCell(sourceCol - 1);
    }

    private CellRangeAddress mergedRegionAt(Sheet sheet, int row, int col)
    {
        for (CellRangeAddress region : sheet.getMergedRegions())
        {
            if (region.isInRange(row - 1, col - 1))
            {
                return region;
            }
        }
        return null;
    }

    private String getFillColor(Cell cell)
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
        if (color instanceof XSSFColor)
        {
            byte[] rgb = ((XSSFColor) color).getRGB();
            if (rgb != null && rgb.length >= 3)
            {
                return String.format("FF%02X%02X%02X", rgb[0] & 0xFF, rgb[1] & 0xFF, rgb[2] & 0xFF);
            }
        }
        return null;
    }

    private Integer readFloorFromRow(Sheet sheet, int rowIndex)
    {
        Row row = sheet.getRow(rowIndex);
        if (row == null)
        {
            return null;
        }
        DataFormatter formatter = new DataFormatter();
        for (int col : new int[] {0, 23})
        {
            Cell cell = row.getCell(col);
            String text = cell == null ? "" : formatter.formatCellValue(cell);
            if (text != null && text.matches("\\d+F"))
            {
                return Integer.valueOf(text.substring(0, text.length() - 1));
            }
        }
        return null;
    }

    private List<Region> buildRegions()
    {
        List<Region> list = new ArrayList<>();
        addFactory(list, "1#", 2, 5, 3, 7, 0, 0);
        addFactory(list, "2#", 7, 10, 3, 7, 1, 0);
        addFactory(list, "12#", 15, 18, 3, 7, 2, 0);
        addFactory(list, "13#", 20, 23, 3, 7, 3, 0);
        addFactory(list, "3#", 2, 5, 9, 13, 0, 1);
        addFactory(list, "4#", 7, 10, 9, 13, 1, 1);
        addFactory(list, "14#", 15, 18, 9, 13, 2, 1);
        addFactory(list, "15#", 20, 23, 9, 13, 3, 1);
        addFactory(list, "5#", 2, 5, 15, 19, 0, 2);
        addFactory(list, "6#", 7, 10, 15, 19, 1, 2);
        addFactory(list, "16#", 15, 18, 15, 19, 2, 2);
        addFactory(list, "17#", 20, 23, 15, 19, 3, 2);
        addFactory(list, "7#", 2, 5, 21, 25, 0, 3);
        addFactory(list, "8#", 7, 10, 21, 25, 1, 3);
        addFactory(list, "18#", 15, 18, 21, 25, 2, 3);
        addFactory(list, "19#", 20, 23, 21, 25, 3, 3);
        addFactory(list, "9#", 2, 5, 27, 31, 0, 4);
        addFactory(list, "10#", 7, 10, 27, 31, 1, 4);
        addFactory(list, "20#", 15, 18, 27, 31, 2, 4);
        addFactory(list, "21#", 20, 23, 27, 31, 3, 4);
        addFactory(list, "11#", 2, 5, 33, 37, 0, 5);
        addDorm(list, "D1", 7, 10, 33, 39, 1, 5);
        addFactory(list, "22#", 15, 18, 33, 37, 2, 5);
        addFactory(list, "23#", 20, 23, 33, 37, 3, 5);
        addFactory(list, "24#", 15, 18, 39, 43, 2, 6);
        addFactory(list, "25#", 20, 23, 39, 43, 3, 6);
        addFactory(list, "26#", 2, 5, 43, 47, 0, 6);
        addDorm(list, "D2", 7, 10, 42, 45, 1, 6);
        addFactory(list, "39#", 20, 23, 47, 62, 3, 7);
        addFactory(list, "27#", 2, 5, 49, 53, 0, 7);
        addFactory(list, "28#", 7, 10, 49, 53, 1, 7);
        addDorm(list, "D3", 15, 18, 48, 53, 2, 7);
        addFactory(list, "29#", 2, 5, 55, 59, 0, 8);
        addFactory(list, "30#", 7, 10, 55, 59, 1, 8);
        addDorm(list, "D4", 15, 18, 55, 62, 2, 8);
        addFactory(list, "31#", 2, 5, 61, 65, 0, 9);
        addFactory(list, "32#", 7, 10, 61, 65, 1, 9);
        addFactory(list, "33#", 2, 5, 67, 71, 0, 10);
        addFactory(list, "34#", 7, 10, 67, 71, 1, 10);
        addDorm(list, "D5", 15, 18, 67, 75, 2, 10);
        addFactory(list, "35#", 2, 5, 73, 77, 0, 11);
        addFactory(list, "36#", 7, 10, 73, 77, 1, 11);
        addFactory(list, "37#", 2, 5, 79, 83, 0, 12);
        addFactory(list, "38#", 7, 10, 79, 83, 1, 12);
        return list;
    }

    private void addFactory(List<Region> list, String code, int c1, int c2, int r1, int r2, int x, int y)
    {
        list.add(new Region(code, c1, c2, r1, r2, x, y, false, 5));
    }

    private void addDorm(List<Region> list, String code, int c1, int c2, int r1, int r2, int x, int y)
    {
        list.add(new Region(code, c1, c2, r1, r2, x, y, true, code.equals("D4") || code.equals("D5") ? 6 : 9));
    }

    private Map<String, SalesControlBuilding> seedBuildings()
    {
        Map<String, SalesControlBuilding> map = new LinkedHashMap<>();
        BigDecimal[] areas = factoryAreas();
        for (int i = 1; i <= 39; i++)
        {
            SalesControlBuilding b = new SalesControlBuilding();
            b.setBuildingId((long) i);
            b.setBuildingCode(i + "#");
            b.setBuildingName(i + "#");
            b.setBuildingType(0);
            b.setTotalArea(areas[i]);
            b.setFloors((i == 5 || i == 29) ? 2 : 5);
            b.setHasBasement(0);
            b.setHasPowerRoom(0);
            b.setSplittable(0);
            b.setLayoutX((i - 1) % 4);
            b.setLayoutY((i - 1) / 4);
            b.setLayoutW(1);
            b.setLayoutH(1);
            map.put(b.getBuildingCode(), b);
        }
        for (int i = 1; i <= 5; i++)
        {
            SalesControlBuilding b = new SalesControlBuilding();
            b.setBuildingId(100L + i);
            b.setBuildingCode("D" + i);
            b.setBuildingName(i + "号宿舍楼");
            b.setBuildingType(1);
            b.setTotalArea(BigDecimal.ZERO);
            b.setFloors(i <= 3 ? 9 : 6);
            b.setHasBasement(0);
            b.setHasPowerRoom(0);
            b.setSplittable(0);
            b.setLayoutX(4 + ((i - 1) % 2));
            b.setLayoutY((i - 1) / 2);
            b.setLayoutW(1);
            b.setLayoutH(1);
            map.put(b.getBuildingCode(), b);
        }
        for (Region region : buildRegions())
        {
            SalesControlBuilding b = map.get(region.code);
            if (b != null)
            {
                b.setLayoutX(region.layoutX);
                b.setLayoutY(region.layoutY);
                b.setSourceCell(region.sourceCell);
            }
        }
        return map;
    }

    private Map<String, SalesControlSpace> seedSpaces(Map<String, SalesControlBuilding> buildings)
    {
        return new LinkedHashMap<>();
    }

    private void normalizeRentSaleFlags(List<SalesControlBuilding> buildings, List<SalesControlSpace> spaces)
    {
        if (buildings == null || spaces == null)
        {
            return;
        }
        Map<Long, SalesControlBuilding> buildingById = new HashMap<>();
        for (SalesControlBuilding building : buildings)
        {
            if (building.getBuildingId() != null)
            {
                buildingById.put(building.getBuildingId(), building);
            }
        }
        for (SalesControlSpace space : spaces)
        {
            if (!containsRentSaleMarker(space.getRawText()) && !containsRentSaleMarker(space.getStatusText()))
            {
                continue;
            }
            SalesControlBuilding building = buildingById.get(space.getBuildingId());
            if (building != null)
            {
                markRentSale(building);
            }
            String originalText = containsRentSaleMarker(space.getRawText()) ? space.getRawText() : space.getStatusText();
            String statusSource = stripRentSaleMarker(originalText);
            String cleanedRawText = cleanRentSaleSpaceText(space.getRawText());
            String cleanedStatusText = cleanRentSaleSpaceText(space.getStatusText());
            space.setRawText(cleanedRawText);
            space.setStatusText(cleanedStatusText);
            space.setStatus(resolveStatus(statusSource, space.getFillColor()));
        }
    }

    private boolean parseWholeFactoryRegion(Sheet sheet, Region region, SalesControlBuilding building,
                                            Map<String, SalesControlSpace> spaceMap)
    {
        Map<String, Integer> fillCounts = new HashMap<>();
        Map<String, Segment> textSegments = new LinkedHashMap<>();
        int cellCount = 0;
        for (int rowIndex = region.r1; rowIndex <= region.r2; rowIndex++)
        {
            for (int colIndex = region.c1; colIndex <= region.c2; colIndex++)
            {
                cellCount++;
                Cell source = sourceCell(sheet, rowIndex, colIndex);
                String color = getFillColor(source);
                if (color != null)
                {
                    fillCounts.put(color, fillCounts.getOrDefault(color, 0) + 1);
                }
                if (source == null)
                {
                    continue;
                }
                String cellRef = new CellReference(source).formatAsString();
                if (textSegments.containsKey(cellRef))
                {
                    continue;
                }
                String text = formattedCellText(source);
                if (!normalizeText(text).isEmpty())
                {
                    textSegments.put(cellRef, new Segment(colIndex, colIndex, text, color, cellRef));
                }
            }
        }

        String dominantColor = null;
        int dominantCount = 0;
        for (Map.Entry<String, Integer> entry : fillCounts.entrySet())
        {
            if (entry.getValue() > dominantCount)
            {
                dominantColor = entry.getKey();
                dominantCount = entry.getValue();
            }
        }
        if (dominantColor == null || cellCount == 0 || dominantCount < Math.ceil(cellCount * WHOLE_REGION_FILL_THRESHOLD))
        {
            return false;
        }

        Segment label = null;
        for (Segment segment : textSegments.values())
        {
            String text = normalizeText(segment.text);
            if (text.contains(region.code) && isWholeBuildingStatusText(text))
            {
                label = segment;
                break;
            }
        }
        if (label == null)
        {
            return false;
        }

        int floor = floorForRow(sheet, new CellReference(label.cellRef).getRow() + 1, region);
        upsertSpace(spaceMap, region, building, floor, region.code, label.text, dominantColor, label.cellRef);
        return true;
    }

    private boolean isWholeBuildingStatusText(String text)
    {
        String value = normalizeText(text);
        return value.contains("已售")
                || value.contains("已租")
                || value.contains("出租")
                || value.contains("预留")
                || value.contains("政府回购")
                || value.contains(RENT_SALE_MARKER);
    }

    private boolean containsRentSaleMarker(String text)
    {
        return text != null && text.contains(RENT_SALE_MARKER);
    }

    private void markRentSale(SalesControlBuilding building)
    {
        if (building == null)
        {
            return;
        }
        String description = normalizeText(building.getDescription());
        if (description.contains(RENT_SALE_MARKER))
        {
            return;
        }
        building.setDescription(description.isEmpty() ? RENT_SALE_MARKER : description + " " + RENT_SALE_MARKER);
    }

    private String stripRentSaleMarker(String text)
    {
        if (text == null)
        {
            return "";
        }
        return normalizeText(text.replace(RENT_SALE_MARKER, " "));
    }

    private String cleanRentSaleSpaceText(String text)
    {
        if (isRentSaleOnlySpaceText(text))
        {
            return "";
        }
        if (containsRentSaleMarker(text))
        {
            return stripRentSaleMarker(text);
        }
        return normalizeLineEndings(text);
    }

    private boolean isRentSaleOnlySpaceText(String text)
    {
        if (!containsRentSaleMarker(text))
        {
            return false;
        }
        String textWithoutMarker = stripRentSaleMarker(text);
        return textWithoutMarker.matches("\\d{1,2}#\\s*(已售)?");
    }

    private List<SalesControlImportIssue> detectIssues(List<SalesControlBuilding> buildings, List<SalesControlSpace> spaces)
    {
        return new ArrayList<>();
    }

    private Long ensureProjectId()
    {
        Long projectId = salesControlMapper.selectActiveProjectId();
        if (projectId == null)
        {
            salesControlMapper.insertDefaultProject(PROJECT_NAME);
            projectId = salesControlMapper.selectActiveProjectId();
        }
        return projectId;
    }

    private Map<String, Object> getLegacyBoardData(Long projectId)
    {
        List<BuildingInfo> legacyBuildings = salesControlMapper.selectLegacyBuildings();
        List<Map<String, Object>> buildings = new ArrayList<>();
        List<SalesControlSpace> allSpaces = new ArrayList<>();
        for (BuildingInfo b : legacyBuildings)
        {
            Map<String, Object> item = new HashMap<>();
            item.put("buildingId", b.getBuildingId());
            item.put("projectId", projectId);
            item.put("buildingCode", b.getBuildingName());
            item.put("buildingName", b.getBuildingName());
            item.put("buildingType", b.getBuildingType());
            item.put("totalArea", b.getTotalArea());
            item.put("floors", b.getFloors());
            item.put("hasBasement", b.getHasBasement());
            item.put("hasPowerRoom", b.getHasPowerRoom());
            item.put("splittable", b.getSplittable());
            item.put("layoutX", legacyLayoutX(b.getBuildingId()));
            item.put("layoutY", legacyLayoutY(b.getBuildingId()));
            item.put("description", b.getRemark());
            List<SalesControlSpace> spaces = new ArrayList<>();
            for (BuildingUnit u : salesControlMapper.selectLegacyUnitsByBuildingId(b.getBuildingId()))
            {
                SalesControlSpace space = new SalesControlSpace();
                space.setSpaceId(u.getUnitId());
                space.setProjectId(projectId);
                space.setBuildingId(b.getBuildingId());
                space.setFloorNo(u.getFloor());
                space.setUnitName(u.getUnitName());
                space.setArea(u.getArea());
                space.setStatus(legacyStatus(u.getStatus()));
                space.setStatusText(u.getStatusDetail());
                space.setBuyerName(u.getBuyerName());
                spaces.add(space);
                allSpaces.add(space);
            }
            item.put("spaces", spaces);
            buildings.add(item);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("projectId", projectId);
        result.put("summary", buildLegacySummary(legacyBuildings, allSpaces));
        result.put("statusSummary", Collections.emptyList());
        result.put("buildings", buildings);
        result.put("source", "legacy_building");
        return result;
    }

    private Map<Long, List<SalesControlSpace>> groupSpaces(List<SalesControlSpace> spaces)
    {
        Map<Long, List<SalesControlSpace>> map = new HashMap<>();
        if (spaces != null)
        {
            for (SalesControlSpace space : spaces)
            {
                map.computeIfAbsent(space.getBuildingId(), k -> new ArrayList<>()).add(space);
            }
        }
        return map;
    }

    private List<Map<String, Object>> attachSpaces(List<SalesControlBuilding> buildings, Map<Long, List<SalesControlSpace>> spaceMap)
    {
        List<Map<String, Object>> list = new ArrayList<>();
        for (SalesControlBuilding b : buildings)
        {
            Map<String, Object> item = new HashMap<>();
            item.put("buildingId", b.getBuildingId());
            item.put("projectId", b.getProjectId());
            item.put("buildingCode", b.getBuildingCode());
            item.put("buildingName", b.getBuildingName());
            item.put("buildingType", b.getBuildingType());
            item.put("totalArea", b.getTotalArea());
            item.put("floors", b.getFloors());
            item.put("hasBasement", b.getHasBasement());
            item.put("hasPowerRoom", b.getHasPowerRoom());
            item.put("splittable", b.getSplittable());
            item.put("layoutX", b.getLayoutX());
            item.put("layoutY", b.getLayoutY());
            item.put("layoutW", b.getLayoutW());
            item.put("layoutH", b.getLayoutH());
            item.put("sourceCell", b.getSourceCell());
            item.put("description", b.getDescription());
            item.put("spaces", spaceMap.getOrDefault(b.getBuildingId(), Collections.emptyList()));
            list.add(item);
        }
        return list;
    }

    private Map<String, Object> buildSummary(List<SalesControlBuilding> buildings, List<SalesControlSpace> spaces)
    {
        Map<String, Object> summary = new HashMap<>();
        BigDecimal totalArea = BigDecimal.ZERO;
        int factoryCount = 0, dormCount = 0, basementCount = 0, powerCount = 0, splittableCount = 0;
        for (SalesControlBuilding b : buildings)
        {
            if (b.getBuildingType() != null && b.getBuildingType() == 1)
            {
                dormCount++;
            }
            else
            {
                factoryCount++;
                if (b.getTotalArea() != null)
                {
                    totalArea = totalArea.add(b.getTotalArea());
                }
            }
            if (Integer.valueOf(1).equals(b.getHasBasement())) basementCount++;
            if (Integer.valueOf(1).equals(b.getHasPowerRoom())) powerCount++;
            if (Integer.valueOf(1).equals(b.getSplittable())) splittableCount++;
        }
        Map<String, Integer> status = new HashMap<>();
        if (spaces != null)
        {
            for (SalesControlSpace s : spaces)
            {
                status.put(s.getStatus(), status.getOrDefault(s.getStatus(), 0) + 1);
            }
        }
        summary.put("factoryCount", factoryCount);
        summary.put("dormCount", dormCount);
        summary.put("totalArea", totalArea);
        summary.put("spaceCount", spaces == null ? 0 : spaces.size());
        summary.put("basementCount", basementCount);
        summary.put("powerRoomCount", powerCount);
        summary.put("splittableCount", splittableCount);
        summary.put("soldCount", status.getOrDefault("sold", 0));
        summary.put("availableCount", status.getOrDefault("available", 0));
        summary.put("rentedCount", status.getOrDefault("rented", 0));
        summary.put("reservedCount", status.getOrDefault("reserved", 0));
        summary.put("governmentBuybackCount", status.getOrDefault("government_buyback", 0));
        return summary;
    }

    private Map<String, Object> buildLegacySummary(List<BuildingInfo> buildings, List<SalesControlSpace> spaces)
    {
        List<SalesControlBuilding> converted = new ArrayList<>();
        for (BuildingInfo b : buildings)
        {
            SalesControlBuilding item = new SalesControlBuilding();
            item.setBuildingType(b.getBuildingType());
            item.setTotalArea(b.getTotalArea());
            item.setHasBasement(b.getHasBasement());
            item.setHasPowerRoom(b.getHasPowerRoom());
            item.setSplittable(b.getSplittable());
            converted.add(item);
        }
        return buildSummary(converted, spaces);
    }

    private String legacyStatus(Integer status)
    {
        if (status == null) return "unknown";
        switch (status)
        {
            case 0: return "available";
            case 1: return "sold";
            case 2: return "rented";
            case 3: return "government_buyback";
            case 4: return "reserved";
            default: return "unknown";
        }
    }

    private int legacyLayoutX(Long buildingId)
    {
        return (int) ((buildingId == null ? 1 : buildingId) - 1) % 4;
    }

    private int legacyLayoutY(Long buildingId)
    {
        return (int) ((buildingId == null ? 1 : buildingId) - 1) / 4;
    }

    private BigDecimal[] factoryAreas()
    {
        BigDecimal[] areas = new BigDecimal[40];
        double[] values = {0, 9258.33, 9258.33, 9258.33, 8869.92, 9074.90, 9251.61, 8699.55, 9256.10,
                8874.33, 8246.12, 7818.60, 8874.33, 7818.61, 8874.44, 8250.61, 8699.54, 8243.85,
                8699.57, 8869.79, 8869.79, 8240.13, 8240.13, 8869.83, 8869.83, 6676.21, 8250.63,
                9256.06, 9252.56, 9073.96, 9253.26, 9073.96, 9252.00, 9256.06, 9254.66, 9254.66,
                9254.66, 9254.66, 9254.66, 8250.63};
        for (int i = 1; i < values.length; i++)
        {
            areas[i] = BigDecimal.valueOf(values[i]);
        }
        return areas;
    }

    private String statusLabel(String status)
    {
        if ("sold".equals(status)) return "已售";
        if ("rented".equals(status)) return "已出租";
        if ("reserved".equals(status)) return "预留";
        if ("government_buyback".equals(status)) return "政府回购";
        if ("available".equals(status)) return "空置";
        return "未知";
    }

    private String extractStatusText(String text)
    {
        return text == null ? "" : text.replaceAll("\\s+", " ").trim();
    }

    private String normalizeText(String text)
    {
        return text == null ? "" : text.replace('\n', ' ').replace('\r', ' ').replaceAll("\\s+", " ").trim();
    }

    private String spaceKey(String code, Integer floor, String unit)
    {
        return code + "|" + (floor == null ? "" : floor) + "|" + (unit == null ? "" : unit);
    }

    private String stringValue(Object value)
    {
        return value == null ? "" : String.valueOf(value);
    }

    private static class Region
    {
        final String code;
        final int c1;
        final int c2;
        final int r1;
        final int r2;
        final int layoutX;
        final int layoutY;
        final boolean dormitory;
        final int floors;
        final String sourceCell;

        Region(String code, int c1, int c2, int r1, int r2, int layoutX, int layoutY, boolean dormitory, int floors)
        {
            this.code = code;
            this.c1 = c1;
            this.c2 = c2;
            this.r1 = r1;
            this.r2 = r2;
            this.layoutX = layoutX;
            this.layoutY = layoutY;
            this.dormitory = dormitory;
            this.floors = floors;
            this.sourceCell = new CellReference(r1 - 1, c1 - 1).formatAsString();
        }
    }

    private static class Segment
    {
        final int c1;
        final int c2;
        final String text;
        final String color;
        final String cellRef;

        Segment(int c1, int c2, String text, String color, String cellRef)
        {
            this.c1 = c1;
            this.c2 = c2;
            this.text = text;
            this.color = color;
            this.cellRef = cellRef;
        }

        boolean hasSignal()
        {
            return (text != null && !text.isEmpty()) || color != null;
        }
    }
}
