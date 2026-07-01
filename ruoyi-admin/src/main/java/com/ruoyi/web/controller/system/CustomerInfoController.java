package com.ruoyi.web.controller.system;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CustomerLedgerImportBatch;
import com.ruoyi.system.domain.CustomerLedgerImportIssue;
import com.ruoyi.system.domain.CustomerChangeLog;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.dto.CustomerLedgerImportCommitRequest;
import com.ruoyi.system.domain.dto.CustomerLedgerImportCommitResult;
import com.ruoyi.system.domain.dto.CustomerLedgerImportPreview;
import com.ruoyi.system.domain.dto.CustomerExportDTO;
import com.ruoyi.system.service.ICustomerLedgerImportService;
import com.ruoyi.system.service.ICustomerChangeLogService;
import com.ruoyi.system.service.ICustomerInfoService;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.utils.ConstellationUtils;
import com.ruoyi.common.utils.StringUtils;

/**
 * 客户信息Controller
 * @author 阿然
 */
@RestController
@RequestMapping("/system/customer")
public class CustomerInfoController extends BaseController {
    private static final Pattern FULL_DATE_TOKEN_PATTERN = Pattern.compile("(?<!\\d)((?:20)?\\d{2})[./\\-年]+\\s*(\\d{1,2})[./\\-月]+\\s*(\\d{1,2})(?:日)?(?!\\d)");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final Pattern RANGE_SEPARATOR_PATTERN = Pattern.compile("[-~～至到—]+");
    private static final BigDecimal MU_TO_SQUARE_METER = new BigDecimal("666.67");

    @Autowired
    private ICustomerInfoService customerInfoService;

    @Autowired
    private ICustomerLedgerImportService customerLedgerImportService;

    @Autowired
    private ICustomerChangeLogService customerChangeLogService;

    @PreAuthorize("@ss.hasPermi('system:customer:list')")
    @GetMapping("/list")
    public TableDataInfo list(CustomerInfo customerInfo) {
        startPage();
        List<CustomerInfo> list = customerInfoService.selectCustomerInfoList(customerInfo);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasRole('admin')")
    @GetMapping("/changeLog/list")
    public TableDataInfo changeLogList(CustomerChangeLog customerChangeLog) {
        startPage();
        List<CustomerChangeLog> list = customerChangeLogService.selectCustomerChangeLogList(customerChangeLog);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:list')")
    @GetMapping("/statistics")
    public AjaxResult statistics(CustomerInfo customerInfo) {
        return success(customerInfoService.getCustomerStatistics(customerInfo));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:list')")
    @GetMapping("/portrait/statistics")
    public AjaxResult portraitStatistics(CustomerInfo customerInfo) {
        return success(customerInfoService.getCustomerPortraitStatistics(customerInfo));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "认领客户", businessType = BusinessType.UPDATE)
    @PostMapping("/claim/{id}")
    public AjaxResult claimCustomer(@PathVariable Long id) {
        Long userId = getUserId();
        String userName = getUsername();
        return toAjax(customerInfoService.claimCustomer(id, userId, userName));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "释放客户", businessType = BusinessType.UPDATE)
    @PostMapping("/release/{id}")
    public AjaxResult releaseCustomer(@PathVariable Long id) {
        return toAjax(customerInfoService.releaseCustomerToPool(id));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "转移客户", businessType = BusinessType.UPDATE)
    @PostMapping("/transfer/{id}")
    public AjaxResult transferCustomer(@PathVariable Long id, @RequestParam Long targetUserId, @RequestParam String targetUserName) {
        return toAjax(customerInfoService.transferCustomer(id, targetUserId, targetUserName));
    }

    @PreAuthorize("@ss.hasRole('admin')")
    @Log(title = "管理员强制分配客户", businessType = BusinessType.UPDATE)
    @PostMapping("/adminAssign/{id}")
    public AjaxResult adminAssignCustomer(@PathVariable Long id, @RequestParam Long targetUserId, @RequestParam String targetUserName) {
        return toAjax(customerInfoService.adminAssignCustomer(id, targetUserId, targetUserName));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:export')")
    @Log(title = "客户信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CustomerInfo customerInfo) {
        List<CustomerExportDTO> list = customerInfoService.selectCustomerExportList(customerInfo);
        ExcelUtil<CustomerExportDTO> util = new ExcelUtil<>(CustomerExportDTO.class);
        util.exportExcel(response, list, "客户信息数据");
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(customerInfoService.selectCustomerInfoById(id));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:add')")
    @Log(title = "客户信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CustomerInfo customerInfo) {
        customerInfoService.insertCustomerInfo(customerInfo);
        return success(customerInfo.getId());
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "客户信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CustomerInfo customerInfo) {
        return toAjax(customerInfoService.updateCustomerInfo(customerInfo));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:remove')")
    @Log(title = "客户信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(customerInfoService.deleteCustomerInfoByIds(ids));
    }

    @PreAuthorize("@ss.hasRole('admin')")
    @Log(title = "客户测试数据清空", businessType = BusinessType.CLEAN)
    @DeleteMapping("/test/clearAll")
    public AjaxResult clearAllCustomersForTest() {
        int deleted = customerInfoService.clearAllCustomersForTest();
        AjaxResult result = success("已清空客户测试数据");
        result.put("deletedCount", deleted);
        return result;
    }

    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response) {
        ExcelUtil<CustomerExportDTO> util = new ExcelUtil<>(CustomerExportDTO.class);
        util.importTemplateExcel(response, "客户信息");
    }

    /**
     * App新增客户页Excel预解析：只读取首条数据填充表单，不直接入库。
     */
    @PreAuthorize("@ss.hasPermi('system:customer:add')")
    @Log(title = "客户信息Excel预解析", businessType = BusinessType.IMPORT)
    @PostMapping("/importPreview")
    public AjaxResult importPreview(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            return AjaxResult.error("请选择要导入的Excel文件");
        }
        CustomerInfo customerInfo;
        try {
            customerInfo = parseFirstCustomer(file);
        } catch (Exception e) {
            return AjaxResult.error("Excel解析失败，请确认文件为有效的xls/xlsx格式");
        }
        if (StringUtils.isEmpty(customerInfo.getCustomerName())
                && StringUtils.isEmpty(customerInfo.getContactPerson())
                && StringUtils.isEmpty(customerInfo.getContactPhone())) {
            return AjaxResult.error("Excel文件中没有可识别的客户数据");
        }
        return success(customerInfo);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:import')")
    @Log(title = "客户信息", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file) throws Exception {
        ExcelUtil<CustomerExportDTO> util = new ExcelUtil<>(CustomerExportDTO.class);
        List<CustomerExportDTO> customerList = util.importExcel(file.getInputStream());
        String message = customerInfoService.importCustomerData(customerList);
        return success(message);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:import')")
    @Log(title = "客情台账导入预览", businessType = BusinessType.IMPORT)
    @PostMapping("/ledger/import/preview")
    public AjaxResult ledgerImportPreview(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            return AjaxResult.error("请选择要解析的客情台账Excel文件");
        }
        CustomerLedgerImportPreview preview = customerLedgerImportService.previewExcel(file.getInputStream(), file.getOriginalFilename());
        return success(preview);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:import')")
    @Log(title = "客情台账导入审计提交", businessType = BusinessType.IMPORT)
    @PostMapping("/ledger/import/commit")
    public AjaxResult ledgerImportCommit(@RequestBody CustomerLedgerImportCommitRequest request) {
        CustomerLedgerImportCommitResult result = customerLedgerImportService.commitPreview(request, getUserId(), getUsername());
        return success(result);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:import') or @ss.hasPermi('system:customer:list')")
    @GetMapping("/ledger/import/result/{token}")
    public AjaxResult ledgerImportResult(@PathVariable String token) {
        return success(customerLedgerImportService.selectImportBatchByPreviewToken(token));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:import') or @ss.hasPermi('system:customer:list')")
    @GetMapping("/ledger/import/history")
    public TableDataInfo ledgerImportHistory(CustomerLedgerImportBatch batch) {
        startPage();
        List<CustomerLedgerImportBatch> list = customerLedgerImportService.selectImportBatchList(batch);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:import') or @ss.hasPermi('system:customer:list')")
    @GetMapping("/ledger/import/issues")
    public TableDataInfo ledgerImportIssues(CustomerLedgerImportIssue issue) {
        startPage();
        List<CustomerLedgerImportIssue> list = customerLedgerImportService.selectImportIssueList(issue);
        return getDataTable(list);
    }

    private CustomerInfo parseFirstCustomer(MultipartFile file) throws Exception {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() < 2) {
                return new CustomerInfo();
            }
            DataFormatter formatter = new DataFormatter(java.util.Locale.CHINA);
            int headerIndex = findHeaderRowIndex(sheet, formatter);
            Row headerRow = headerIndex >= 0 ? sheet.getRow(headerIndex) : null;
            Row dataRow = null;
            for (int i = headerIndex + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row != null && !isEmptyRow(row, formatter)) {
                    dataRow = row;
                    break;
                }
            }
            if (headerRow == null || dataRow == null) {
                return new CustomerInfo();
            }

            CustomerInfo customer = new CustomerInfo();
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                String header = cellText(headerRow.getCell(i), formatter);
                if (StringUtils.isEmpty(header)) {
                    continue;
                }
                Cell cell = dataRow.getCell(i);
                applyPreviewField(customer, normalizeHeader(header), cell, formatter);
            }
            applyConstellation(customer);
            return customer;
        }
    }

    private void applyConstellation(CustomerInfo customer) {
        String constellation = ConstellationUtils.resolve(customer.getBirthDate());
        if (StringUtils.isNotEmpty(constellation)) {
            customer.setConstellation(constellation);
        }
    }

    private int findHeaderRowIndex(Sheet sheet, DataFormatter formatter) {
        int maxRow = Math.min(sheet.getLastRowNum(), sheet.getFirstRowNum() + 8);
        for (int i = sheet.getFirstRowNum(); i <= maxRow; i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            int matched = 0;
            for (int col = 0; col < row.getLastCellNum(); col++) {
                String header = normalizeHeader(cellText(row.getCell(col), formatter));
                if (isKnownCustomerHeader(header)) {
                    matched++;
                }
            }
            if (matched >= 2) {
                return i;
            }
        }
        return sheet.getFirstRowNum();
    }

    private boolean isKnownCustomerHeader(String header) {
        return matches(header, "企业名称", "客户名称", "公司名称", "联系人", "联系电话", "电话", "手机号",
                "状态", "台账状态", "客户状态", "客户阶段", "到访次数", "出生年月", "出生日期", "星座", "性别", "意向", "意向(意向度ABCD)",
                "区域", "所在区域", "土地类别", "供地/产业园", "企业地址", "公司地址", "行业", "行业代码/类别",
                "行业类型", "主营产品", "产值/万", "上年产值/万", "税收/万", "上年税收/万", "租金/元",
                "面积㎡", "企业痛点", "成交抗性", "需求面积/㎡", "宿舍数量", "车位", "到访日期", "拜访时间", "渠道", "到访渠道",
                "客情", "客情概览", "客户分类", "客户类别", "归属人员", "归属人", "跟单员", "注册金/万");
    }

    private boolean isEmptyRow(Row row, DataFormatter formatter) {
        for (int i = 0; i < row.getLastCellNum(); i++) {
            if (StringUtils.isNotEmpty(cellText(row.getCell(i), formatter))) {
                return false;
            }
        }
        return true;
    }

    private String cellText(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell).trim();
    }

    private String normalizeHeader(String header) {
        return header == null ? "" : header
                .replace("（", "(")
                .replace("）", ")")
                .replace("㎡", "平米")
                .replace("m²", "平米")
                .replace("m2", "平米")
                .replace("M²", "平米")
                .replace("M2", "平米")
                .replace("　", "")
                .replace(" ", "")
                .replace("\u00A0", "")
                .trim();
    }

    private void applyPreviewField(CustomerInfo customer, String header, Cell cell, DataFormatter formatter) {
        if (matches(header, "状态", "客户状态", "客户阶段")) {
            String value = cellText(cell, formatter);
            if (isVisitStatus(value)) {
                customer.setVisitStatus(value);
            } else {
                customer.setCustomerStatus(parseCustomerStatus(value));
            }
        } else if (matches(header, "台账状态")) {
            customer.setVisitStatus(cellText(cell, formatter));
        } else if (matches(header, "到访次数")) {
            customer.setVisitCount(parseInteger(cellText(cell, formatter)));
        } else if (matches(header, "企业名称", "客户名称", "公司名称")) {
            customer.setCustomerName(cellText(cell, formatter));
        } else if (matches(header, "联系人", "联系人姓名")) {
            customer.setContactPerson(cellText(cell, formatter));
        } else if (matches(header, "出生年月", "出生日期")) {
            customer.setBirthDate(cellText(cell, formatter));
        } else if (matches(header, "星座")) {
            customer.setConstellation(cellText(cell, formatter));
        } else if (matches(header, "性别")) {
            customer.setGender(cellText(cell, formatter));
        } else if (matches(header, "联系电话", "电话", "手机号", "手机号码")) {
            customer.setContactPhone(cellText(cell, formatter));
        } else if (matches(header, "意向(意向度ABCD)", "意向(ABCD类)", "意向（ABCD类）", "意向", "意向等级")) {
            customer.setIntention(cellText(cell, formatter));
        } else if (matches(header, "区域", "所在区域")) {
            customer.setRegion(cellText(cell, formatter));
        } else if (matches(header, "土地类别")) {
            customer.setLandCategory(cellText(cell, formatter));
        } else if (matches(header, "供地/产业园")) {
            customer.setLandSupplyPark(cellText(cell, formatter));
        } else if (matches(header, "企业地址", "公司地址")) {
            customer.setCompanyAddress(cellText(cell, formatter));
        } else if (matches(header, "行业", "行业代码/类别", "行业类型", "行业类别")) {
            customer.setIndustryType(cellText(cell, formatter));
        } else if (matches(header, "主营产品")) {
            customer.setMainProducts(cellText(cell, formatter));
        } else if (matches(header, "产值/万", "产值(万)", "产值万元", "上年产值/万", "上年产值(万)", "上年产值万元")) {
            String value = cellText(cell, formatter);
            customer.setOutputValue(parseAmountWanValue(value));
        } else if (matches(header, "税收/万", "税收(万)", "税收万元", "上年税收/万", "上年税收(万)", "上年税收万元")) {
            String value = cellText(cell, formatter);
            customer.setTaxRevenue(parseAmountWanValue(value));
        } else if (matches(header, "场地性质")) {
            customer.setSiteNature(cellText(cell, formatter));
        } else if (matches(header, "租金/元", "租金(元)", "租金元")) {
            String value = cellText(cell, formatter);
            customer.setRent(parseCurrencyYuanValue(value));
        } else if (matches(header, "面积平米", "面积/平米", "面积(平米)", "当前面积平米", "当前面积/平米")) {
            String value = cellText(cell, formatter);
            customer.setArea(parseAreaSquareMeterValue(value));
        } else if (matches(header, "企业痛点")) {
            customer.setPainPoints(cellText(cell, formatter));
        } else if (matches(header, "成交抗性")) {
            customer.setDealResistance(cellText(cell, formatter));
        } else if (matches(header, "客情", "客情概览")) {
            customer.setCustomerSituation(cellText(cell, formatter));
        } else if (matches(header, "需求面积平米", "需求面积/平米", "需求面积(平米)")) {
            String value = cellText(cell, formatter);
            customer.setRequiredArea(parseAreaSquareMeterValue(value));
            if (StringUtils.isEmpty(customer.getRequiredFloor())) {
                customer.setRequiredFloor(extractFloor(value));
            }
        } else if (matches(header, "需求户型", "需求布局")) {
            customer.setRequiredLayout(cellText(cell, formatter));
        } else if (matches(header, "宿舍数量")) {
            String value = cellText(cell, formatter);
            customer.setDormitoryCount(parseInteger(value));
        } else if (matches(header, "车位", "停车位", "停车位数")) {
            customer.setParkingSpaces(parseInteger(cellText(cell, formatter)));
        } else if (matches(header, "到访日期")) {
            customer.setVisitDate(parseVisitDate(cell, formatter));
        } else if (matches(header, "拜访时间", "上次拜访时间")) {
            if (customer.getVisitDate() == null) {
                customer.setVisitDate(parseVisitDate(cell, formatter));
            }
        } else if (matches(header, "渠道", "到访渠道")) {
            customer.setVisitChannel(cellText(cell, formatter));
        } else if (matches(header, "客户分类", "客户类别")) {
            customer.setCustomerCategory(cellText(cell, formatter));
        } else if (matches(header, "归属人员", "归属人")) {
            customer.setOwnerName(cellText(cell, formatter));
        } else if (matches(header, "跟单员")) {
            customer.setFollower(cellText(cell, formatter));
        } else if (matches(header, "注册金/万", "注册金(万)", "注册金万元")) {
            customer.setRegisteredCapital(parseAmountWanValue(cellText(cell, formatter)));
        } else if (matches(header, "下次拜访时间", "下次跟进", "下次跟进时间")) {
            customer.setNextFollowTime(parseDate(cell, formatter));
        }
    }

    private boolean matches(String header, String... names) {
        for (String name : names) {
            if (header.equals(normalizeHeader(name))) {
                return true;
            }
        }
        return false;
    }

    private Integer parseCustomerStatus(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        if (value.contains("成交") || "2".equals(value)) return 2;
        if (value.contains("意向") || "1".equals(value)) return 1;
        if (value.contains("潜在") || value.contains("潜客") || "0".equals(value)) return 0;
        return null;
    }

    private boolean isVisitStatus(String value) {
        return "到访".equals(value) || "非到访".equals(value) || "交付".equals(value) || "签约".equals(value);
    }

    private Integer parseInteger(String value) {
        NumericRange range = parseNumericRange(value, BigDecimal.ONE);
        return range.value == null ? null : range.value.setScale(0, RoundingMode.DOWN).intValue();
    }

    private BigDecimal parseAmountWanValue(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        BigDecimal multiplier = BigDecimal.ONE;
        if (value.contains("亿")) {
            multiplier = new BigDecimal("10000");
        } else if (value.contains("千万")) {
            multiplier = new BigDecimal("1000");
        } else if (value.contains("百万")) {
            multiplier = new BigDecimal("100");
        }
        return parseNumericRange(value, multiplier).value;
    }

    private BigDecimal parseCurrencyYuanValue(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        BigDecimal multiplier = BigDecimal.ONE;
        if (value.contains("亿")) {
            multiplier = new BigDecimal("100000000");
        } else if (value.contains("千万")) {
            multiplier = new BigDecimal("10000000");
        } else if (value.contains("百万")) {
            multiplier = new BigDecimal("1000000");
        } else if (value.contains("万") || value.contains("w") || value.contains("W")) {
            multiplier = new BigDecimal("10000");
        }
        return parseNumericRange(value, multiplier).value;
    }

    private BigDecimal parseAreaSquareMeterValue(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        BigDecimal multiplier = BigDecimal.ONE;
        boolean hasAreaUnit = value.contains("㎡") || value.contains("平方") || value.contains("平米") || value.contains("亩");
        if (value.contains("亩")) {
            multiplier = MU_TO_SQUARE_METER;
        } else if (value.contains("万") && (value.contains("平方") || value.contains("平米") || value.contains("㎡"))) {
            multiplier = new BigDecimal("10000");
        }
        NumericRange range = parseNumericRange(value, multiplier);
        if (range.value != null && looksLikeSpaceNeed(value) && !hasAreaUnit && range.max.compareTo(new BigDecimal("50")) < 0) {
            return null;
        }
        return range.value;
    }

    private NumericRange parseNumericRange(String value, BigDecimal multiplier) {
        if (StringUtils.isEmpty(value)) {
            return NumericRange.empty();
        }
        Matcher matcher = NUMBER_PATTERN.matcher(value.replace(",", ""));
        BigDecimal first = null;
        BigDecimal second = null;
        while (matcher.find()) {
            BigDecimal number = new BigDecimal(matcher.group()).multiply(multiplier);
            if (first == null) {
                first = number;
            } else {
                second = number;
                break;
            }
        }
        if (first == null) {
            return NumericRange.empty();
        }
        boolean hasRange = second != null && RANGE_SEPARATOR_PATTERN.matcher(value).find();
        BigDecimal min = hasRange ? first.min(second) : first;
        BigDecimal max = hasRange ? first.max(second) : first;
        min = min.setScale(2, RoundingMode.HALF_UP);
        max = max.setScale(2, RoundingMode.HALF_UP);
        BigDecimal parsed = min.add(max).divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        return new NumericRange(parsed, min, max);
    }

    private boolean looksLikeSpaceNeed(String value) {
        return StringUtils.isNotEmpty(value) && (value.contains("整栋") || value.contains("幢") || value.contains("楼") || value.contains("层"));
    }

    private String extractFloor(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        Matcher matcher = Pattern.compile("([一二三四五六七八九十\\d]+)\\s*[楼层]").matcher(value);
        return matcher.find() ? matcher.group().replaceAll("\\s+", "") : null;
    }

    private static class NumericRange {
        private final BigDecimal value;
        private final BigDecimal min;
        private final BigDecimal max;

        private NumericRange(BigDecimal value, BigDecimal min, BigDecimal max) {
            this.value = value;
            this.min = min;
            this.max = max;
        }

        private static NumericRange empty() {
            return new NumericRange(null, null, null);
        }
    }

    private Date parseDate(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue();
        }
        return com.ruoyi.common.utils.DateUtils.parseDate(cellText(cell, formatter));
    }

    private Date parseVisitDate(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue();
        }
        String value = cellText(cell, formatter);
        LocalDate latest = null;
        Matcher matcher = FULL_DATE_TOKEN_PATTERN.matcher(value);
        while (matcher.find()) {
            try {
                int year = Integer.parseInt(matcher.group(1));
                if (year < 100) {
                    year += 2000;
                }
                LocalDate parsed = LocalDate.of(year, Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3)));
                if (latest == null || parsed.isAfter(latest)) {
                    latest = parsed;
                }
            } catch (Exception ignored) {
                // Skip malformed date-like tokens and fall back to common parser below.
            }
        }
        if (latest != null) {
            return Date.from(latest.atStartOfDay(ZoneId.systemDefault()).toInstant());
        }
        return com.ruoyi.common.utils.DateUtils.parseDate(value);
    }
}
