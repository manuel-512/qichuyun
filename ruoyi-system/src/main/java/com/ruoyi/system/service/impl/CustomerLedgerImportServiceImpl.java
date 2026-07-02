package com.ruoyi.system.service.impl;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.CustomerLedgerImportBatch;
import com.ruoyi.system.domain.CustomerLedgerImportSource;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.CustomerLedgerImportMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.domain.CustomerLedgerImportIssue;
import com.ruoyi.system.domain.dto.CustomerLedgerImportCommitRequest;
import com.ruoyi.system.domain.dto.CustomerLedgerImportCommitResult;
import com.ruoyi.system.domain.dto.CustomerLedgerImportPreviewIssue;
import com.ruoyi.system.domain.dto.CustomerLedgerImportPreview;
import com.ruoyi.system.domain.dto.CustomerLedgerSheetSummary;
import com.ruoyi.system.service.ICustomerChangeLogService;
import com.ruoyi.system.service.ICustomerLedgerImportService;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class CustomerLedgerImportServiceImpl implements ICustomerLedgerImportService
{
    private static final int HEADER_SCAN_ROWS = 8;
    private static final int ISSUE_LIMIT = 500;
    private static final String MASTER_SHEET_NAME = "客情台账";
    private static final Set<String> SKIPPED_SHEETS = new HashSet<>(Arrays.asList("统计", "电话汇总"));
    private static final Set<String> STATUS_VALUES = new HashSet<>(Arrays.asList("到访", "非到访", "交付", "签约"));
    private static final Set<String> INTENTION_VALUES = new HashSet<>(Arrays.asList("无", "一般", "高", "非本案客户"));
    private static final Set<String> DOMAIN_FIELDS = new HashSet<>(Arrays.asList("状态", "意向", "客户分类", "性别", "区域", "场地性质", "到访渠道"));
    private static final Set<String> NUMERIC_RISK_FIELDS = new HashSet<>(Arrays.asList(
            "上年产值/万", "上年税收/万", "租金/元", "面积㎡", "需求面积/㎡", "宿舍数量", "车位", "注册金/万"));
    private static final Set<String> DATE_FIELDS = new HashSet<>(Arrays.asList("拜访时间", "到访日期"));
    private static final String CONFLICT_KEEP_MASTER = "KEEP_MASTER";
    private static final String CONFLICT_USE_PERSON = "USE_PERSON";
    private static final String CONFLICT_SKIP_FIELD = "SKIP_FIELD";
    private static final String CONFLICT_SKIP_ROW = "SKIP_ROW";
    private static final Set<String> CONFLICT_STRATEGIES = new HashSet<>(Arrays.asList(
            CONFLICT_KEEP_MASTER, CONFLICT_USE_PERSON, CONFLICT_SKIP_FIELD, CONFLICT_SKIP_ROW));
    private static final Set<String> PROTECTED_MERGE_FIELDS = new HashSet<>(Collections.singletonList("企业名称"));
    private static final List<String> MERGE_FIELDS = Arrays.asList("状态", "到访次数", "企业名称", "联系人", "性别", "联系电话", "意向",
            "区域", "企业地址", "行业代码/类别", "主营产品", "上年产值/万", "上年税收/万", "场地性质", "租金/元",
            "面积㎡", "企业痛点", "成交抗性", "需求面积/㎡", "需求户型", "宿舍数量", "车位", "到访日期",
            "到访渠道", "客情", "客户分类", "归属人员", "拜访时间", "注册金/万", "备注");
    private static final Set<String> LOW_RISK_SUMMARY_FIELDS = new HashSet<>(Arrays.asList("状态", "到访次数", "性别", "意向", "区域",
            "行业代码/类别", "上年产值/万", "上年税收/万", "场地性质", "租金/元", "面积㎡", "需求面积/㎡",
            "需求户型", "宿舍数量", "车位", "到访日期", "到访渠道", "客户分类", "拜访时间", "注册金/万"));
    private static final Pattern CATEGORY_PATTERN = Pattern.compile("^[ABCDabcd]\\s*类?$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?<!\\d)(?:1\\d{10}|0\\d{2,3}[- ]?\\d{7,8}|\\d{7,8})(?!\\d)");
    private static final Pattern FULL_DATE_PATTERN = Pattern.compile("(?<!\\d)((?:20)?\\d{2})[./\\-年]+\\s*(\\d{1,2})[./\\-月]+\\s*(\\d{1,2})(?:日)?(?!\\d)");
    private static final Pattern MONTH_DAY_PATTERN = Pattern.compile("(?<![\\d./\\-年])(\\d{1,2})[./月]\\s*(\\d{1,2})(?:日)?(?!\\d)");
    private static final Pattern DATE_TOKEN_PATTERN = Pattern.compile(
            "(?<!\\d)((?:20)?\\d{2})[./\\-年]+\\s*(\\d{1,2})[./\\-月]+\\s*(\\d{1,2})(?:日)?(?!\\d)"
                    + "|(?<![\\d./\\-年])(\\d{1,2})[./月]\\s*(\\d{1,2})(?:日)?(?!\\d)");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final Pattern PLAIN_DECIMAL_PATTERN = Pattern.compile("^\\d+(?:\\.\\d+)?$");
    private static final Pattern RANGE_SEPARATOR_PATTERN = Pattern.compile("[-～~至]");
    private static final Pattern FLOOR_PATTERN = Pattern.compile("([一二三四五六七八九十两0-9]+\\s*[楼层])");
    private static final Pattern COMPLEX_NUMERIC_PATTERN = Pattern.compile("[-～~至+＋]|左右|约|大概|差不多|亩|千|万|亿|间|楼|层|㎡|平方|平米|w|W|以上|以下|以内|不少于|不超过|多");
    private static final BigDecimal MU_TO_SQUARE_METER = new BigDecimal("666.6667");
    private static final Map<String, CustomerLedgerImportPreview> PREVIEW_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, ParseContext> PREVIEW_SESSION_CACHE = new ConcurrentHashMap<>();

    @Autowired
    private CustomerLedgerImportMapper customerLedgerImportMapper;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerFollowRecordMapper customerFollowRecordMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired(required = false)
    private ICustomerChangeLogService customerChangeLogService;

    @Override
    public CustomerLedgerImportPreview previewExcel(InputStream inputStream, String fileName) throws Exception
    {
        if (inputStream == null)
        {
            throw new ServiceException("请选择要导入的Excel文件");
        }
        byte[] workbookBytes = inputStream.readAllBytes();
        try (Workbook workbook = WorkbookFactory.create(new java.io.ByteArrayInputStream(workbookBytes)))
        {
            ParseContext context = new ParseContext(fileName);
            context.preview.setFileHash(sha256(workbookBytes));
            context.preview.setSheetCount(workbook.getNumberOfSheets());

            for (int i = 0; i < workbook.getNumberOfSheets(); i++)
            {
                parseSheet(workbook.getSheetAt(i), context);
            }

            calculateRoughMatch(context);
            calculateMergePreview(context);
            finishPreview(context);
            PREVIEW_CACHE.put(context.preview.getToken(), context.preview);
            PREVIEW_SESSION_CACHE.put(context.preview.getToken(), context);
            return context.preview;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CustomerLedgerImportCommitResult commitPreview(CustomerLedgerImportCommitRequest request, Long operatorId, String operatorName)
    {
        if (request == null || StringUtils.isEmpty(request.getToken()))
        {
            throw new ServiceException("缺少preview token，请先执行客情台账预览");
        }
        ParseContext session = PREVIEW_SESSION_CACHE.get(request.getToken());
        CustomerLedgerImportPreview preview = session == null ? PREVIEW_CACHE.get(request.getToken()) : session.preview;
        if (preview == null)
        {
            throw new ServiceException("preview token已失效，请重新上传并预览后再提交");
        }

        boolean auditOnly = !Boolean.FALSE.equals(request.getAuditOnly());
        CustomerLedgerImportBatch existing = customerLedgerImportMapper.selectImportBatchByPreviewToken(request.getToken());
        if (existing != null)
        {
            if (auditOnly || "committed".equals(existing.getStatus()))
            {
                String message = "committed".equals(existing.getStatus())
                        ? "该preview token已完成正式写入，本次返回已有批次"
                        : "该preview token已提交过审计记录，本次返回已有批次";
                return buildCommitResult(existing, preview, message);
            }
            if (!"audit_only".equals(existing.getStatus()))
            {
                return buildCommitResult(existing, preview, "该preview token已有批次记录，状态不允许自动转为正式写入");
            }
        }

        if (!auditOnly && session == null)
        {
            throw new ServiceException("preview会话明细已失效，无法安全写入客户，请重新上传并预览后再提交");
        }
        if (!auditOnly && (customerInfoMapper == null || customerFollowRecordMapper == null))
        {
            throw new ServiceException("客户/跟进写库组件未就绪，无法执行正式提交");
        }

        CustomerLedgerImportBatch batch = existing == null ? buildAuditBatch(preview, request, operatorId, operatorName) : existing;
        if (existing == null && !auditOnly)
        {
            batch.setStatus("committed");
            batch.setRemark(StringUtils.isEmpty(request.getRemark()) ? "客情台账正式提交：写入客户主表、客情跟进记录和来源追踪" : request.getRemark());
        }
        else if (existing != null && !auditOnly)
        {
            batch.setStatus("committed");
            batch.setOperatorId(operatorId);
            batch.setOperatorName(operatorName);
            batch.setUpdateBy(operatorName);
            batch.setRemark(StringUtils.isEmpty(request.getRemark()) ? "客情台账审计批次升级为正式提交：写入客户主表、客情跟进记录和来源追踪" : request.getRemark());
        }
        if (existing == null)
        {
            customerLedgerImportMapper.insertImportBatch(batch);
        }

        int persistedIssues = existing == null ? persistPreviewIssues(batch.getBatchId(), preview) : preview.getIssues().size();

        if (!auditOnly)
        {
            MergeBuildResult mergeResult = buildMergedMasterValues(session, request, batch.getBatchId());
            CustomerWriteStats stats = commitCustomerRows(batch, operatorId, operatorName, mergeResult.mergedRows);
            FollowWriteStats followStats = commitFollowRecords(batch, operatorId, operatorName, mergeResult.mergedRows, stats.customerIdsByRow);
            persistedIssues += mergeResult.issueCount + stats.issueCount;
            batch.setSuccessCount(stats.insertCount + stats.updateCount + stats.noChangeCount);
            batch.setInsertCount(stats.insertCount);
            batch.setUpdateCount(stats.updateCount);
            batch.setFailureCount(stats.blockedCount + mergeResult.skippedRowCount);
            batch.setFollowRecordCount(followStats.followRecordCount);
            batch.setVisitRecordCount(followStats.visitRecordCount);
            batch.setUpdateBy(operatorName);
            customerLedgerImportMapper.updateImportBatch(batch);

            CustomerLedgerImportCommitResult result = buildCommitResult(batch, preview,
                    existing == null
                            ? "已完成正式提交：客户主表、客情跟进记录和来源追踪已写入"
                            : "已从审计批次升级为正式提交：客户主表、客情跟进记录和来源追踪已写入");
            result.setIssueCount(persistedIssues);
            return result;
        }

        CustomerLedgerImportCommitResult result = buildCommitResult(batch, preview,
                "已完成审计提交：仅记录批次和脱敏问题摘要，尚未写入客户或跟进记录");
        result.setIssueCount(persistedIssues);
        return result;
    }

    @Override
    public CustomerLedgerImportBatch selectImportBatchByPreviewToken(String previewToken)
    {
        if (StringUtils.isEmpty(previewToken))
        {
            return null;
        }
        return customerLedgerImportMapper.selectImportBatchByPreviewToken(previewToken);
    }

    @Override
    public List<CustomerLedgerImportBatch> selectImportBatchList(CustomerLedgerImportBatch batch)
    {
        return customerLedgerImportMapper.selectImportBatchList(batch);
    }

    @Override
    public List<com.ruoyi.system.domain.CustomerLedgerImportIssue> selectImportIssueList(com.ruoyi.system.domain.CustomerLedgerImportIssue issue)
    {
        return customerLedgerImportMapper.selectImportIssueList(issue);
    }

    private CustomerLedgerImportBatch buildAuditBatch(CustomerLedgerImportPreview preview, CustomerLedgerImportCommitRequest request,
                                                      Long operatorId, String operatorName)
    {
        CustomerLedgerImportBatch batch = new CustomerLedgerImportBatch();
        batch.setPreviewToken(preview.getToken());
        batch.setFileName(preview.getFileName());
        batch.setFileHash(preview.getFileHash());
        batch.setTotalRows(nvl(preview.getValidCustomerRows()) + nvl(preview.getSkippedInstructionRows()) + nvl(preview.getBlankKeyRows()));
        batch.setMasterRows(preview.getMasterRows());
        batch.setPersonRows(preview.getPersonRows());
        batch.setValidRows(preview.getValidCustomerRows());
        batch.setSkippedRows(nvl(preview.getSkippedInstructionRows()) + nvl(preview.getBlankKeyRows()));
        batch.setWarningCount(preview.getWarningCount());
        batch.setErrorCount(preview.getErrorCount());
        batch.setSuccessCount(0);
        batch.setInsertCount(0);
        batch.setUpdateCount(0);
        batch.setFailureCount(0);
        batch.setFollowRecordCount(preview.getEstimatedFollowRecords());
        batch.setVisitRecordCount(preview.getEstimatedVisitRecords());
        batch.setOperatorId(operatorId);
        batch.setOperatorName(operatorName);
        batch.setStatus("audit_only");
        batch.setCreateBy(operatorName);
        batch.setUpdateBy(operatorName);
        batch.setRemark(StringUtils.isEmpty(request.getRemark()) ? "客情台账审计提交，未写入客户/跟进记录" : request.getRemark());
        return batch;
    }

    private CustomerLedgerImportIssue buildAuditIssue(Long batchId, CustomerLedgerImportPreviewIssue previewIssue)
    {
        CustomerLedgerImportIssue issue = new CustomerLedgerImportIssue();
        issue.setBatchId(batchId);
        issue.setSourceSheet(previewIssue.getSheetName());
        issue.setSourceRow(previewIssue.getRowNumber());
        issue.setFieldName(previewIssue.getFieldName());
        issue.setIssueType(previewIssue.getIssueType());
        issue.setSeverity(previewIssue.getLevel());
        issue.setSourceValueSummary(previewIssue.getValueSummary());
        issue.setMessage(previewIssue.getMessage());
        issue.setHandlingSuggestion(suggestionFor(previewIssue.getIssueType()));
        issue.setResolved(0);
        return issue;
    }

    private int persistPreviewIssues(Long batchId, CustomerLedgerImportPreview preview)
    {
        int persistedIssues = 0;
        for (CustomerLedgerImportPreviewIssue previewIssue : preview.getIssues())
        {
            CustomerLedgerImportIssue issue = buildAuditIssue(batchId, previewIssue);
            customerLedgerImportMapper.insertImportIssue(issue);
            persistedIssues++;
        }
        return persistedIssues;
    }

    private CustomerWriteStats commitCustomerRows(CustomerLedgerImportBatch batch, Long operatorId, String operatorName,
                                                  Map<LedgerRow, Map<String, String>> mergedRows)
    {
        CustomerWriteStats stats = new CustomerWriteStats();
        Map<String, OwnerResolveResult> ownerCache = new HashMap<>();
        for (Map.Entry<LedgerRow, Map<String, String>> entry : mergedRows.entrySet())
        {
            LedgerRow sourceRow = entry.getKey();
            CustomerInfo incoming = buildCustomerInfo(entry.getValue(), operatorName, sourceRow);
            stats.issueCount += applyLedgerOwner(incoming, entry.getValue(), sourceRow, operatorName, batch.getBatchId(), ownerCache);
            if (StringUtils.isEmpty(incoming.getCustomerName()))
            {
                incoming.setCustomerName(temporaryCustomerName(sourceRow.values, sourceRow.rowNumber));
                persistCommitIssue(batch.getBatchId(), sourceRow, "企业名称", "TEMP_CUSTOMER_NAME_ASSIGNED",
                        "企业名称为空，已按稳定临时名称写入，后续可人工补齐真实企业名称");
                stats.issueCount++;
            }

            ExistingCustomerMatch match = matchExistingCustomer(incoming);
            if (match.status == MatchStatus.AMBIGUOUS)
            {
                persistCommitIssue(batch.getBatchId(), sourceRow, "企业名称/联系电话", "AMBIGUOUS_DB_CUSTOMER_MATCH",
                        "客户主表中存在多个可能匹配对象，本阶段跳过该行，等待人工确认");
                stats.blockedCount++;
                stats.issueCount++;
                continue;
            }

            if (match.status == MatchStatus.UNMATCHED)
            {
                customerInfoMapper.insertCustomerInfo(incoming);
                CustomerInfo after = incoming.getId() == null ? incoming : customerInfoMapper.selectCustomerInfoById(incoming.getId());
                recordLedgerCreateChangeLog(after, operatorId, operatorName, batch, sourceRow);
                if (incoming.getId() != null)
                {
                    stats.customerIdsByRow.put(sourceRow, incoming.getId());
                    stats.customerSourceCount += persistImportSourceIfAbsent(batch, incoming.getId(), null,
                            sourceRow, customerRowSourceHash(sourceRow), "customer");
                }
                stats.insertCount++;
                continue;
            }

            CustomerPatch patch = buildImportUpdatePatch(match.customer, incoming, operatorName);
            if (patch.fieldCount > 0)
            {
                customerInfoMapper.updateCustomerInfo(patch.customerInfo);
                CustomerInfo after = customerInfoMapper.selectCustomerInfoById(match.customer.getId());
                recordLedgerUpdateChangeLog(match.customer, after, operatorId, operatorName, batch, sourceRow);
                stats.updateCount++;
            }
            else
            {
                stats.noChangeCount++;
            }
            stats.customerIdsByRow.put(sourceRow, match.customer.getId());
            stats.customerSourceCount += persistImportSourceIfAbsent(batch, match.customer.getId(), null,
                    sourceRow, customerRowSourceHash(sourceRow), "customer");
        }
        return stats;
    }

    private FollowWriteStats commitFollowRecords(CustomerLedgerImportBatch batch, Long operatorId, String operatorName,
                                                 Map<LedgerRow, Map<String, String>> mergedRows, Map<LedgerRow, Long> customerIdsByRow)
    {
        FollowWriteStats stats = new FollowWriteStats();
        Map<String, OwnerResolveResult> ownerCache = new HashMap<>();
        for (Map.Entry<LedgerRow, Map<String, String>> entry : mergedRows.entrySet())
        {
            LedgerRow sourceRow = entry.getKey();
            Long customerId = customerIdsByRow.get(sourceRow);
            if (customerId == null)
            {
                continue;
            }
            Map<String, String> values = entry.getValue();
            FollowActor followActor = resolveLedgerFollowActor(values, operatorId, operatorName, ownerCache);
            String situation = text(values, "客情");
            if (StringUtils.isNotEmpty(situation))
            {
                DateParseResult dateResult = parseDateTokens(situation, false);
                for (FollowSegment segment : splitFollowSegments(situation, dateResult))
                {
                    insertFollowSegmentIfAbsent(batch, customerId, followActor.followBy, followActor.followerSnapshot, sourceRow, segment,
                            Integer.valueOf(1).equals(segment.followType) ? "visit" : "follow", stats);
                }
            }
        }
        return stats;
    }

    private void insertFollowSegmentIfAbsent(CustomerLedgerImportBatch batch, Long customerId, Long followBy, String followerSnapshot,
                                             LedgerRow sourceRow, FollowSegment segment, String sourceType, FollowWriteStats stats)
    {
        if (segment == null || StringUtils.isEmpty(segment.hash) || StringUtils.isEmpty(segment.content))
        {
            return;
        }
        if (sourceExists(batch.getFileHash(), sourceRow, segment.hash, sourceType))
        {
            stats.duplicateSkippedCount++;
            return;
        }
        CustomerFollowRecord record = new CustomerFollowRecord();
        record.setCustomerId(customerId);
        record.setFollowType(segment.followType);
        record.setCustomerSituation(segment.content);
        record.setFollowContent(segment.content);
        if (segment.date != null)
        {
            record.setExtractedDate(toDate(segment.date));
            record.setFollowTime(toDate(segment.date));
        }
        record.setFollowBy(followBy);
        record.setFollowerSnapshot(followerSnapshot);
        customerFollowRecordMapper.insertCustomerFollowRecord(record);
        persistImportSource(batch, customerId, record.getId(), sourceRow, segment.hash, sourceType);
        stats.followRecordCount++;
        if (Integer.valueOf(1).equals(segment.followType))
        {
            stats.visitRecordCount++;
        }
    }

    private void recordLedgerCreateChangeLog(CustomerInfo after, Long operatorId, String operatorName,
                                             CustomerLedgerImportBatch batch, LedgerRow sourceRow)
    {
        if (customerChangeLogService != null)
        {
            customerChangeLogService.recordCreate(after, "ledger_import", operatorId, operatorName,
                    batch.getBatchId(), batch.getFileName(), sourceRow.sourceSheet, sourceRow.rowNumber);
        }
    }

    private void recordLedgerUpdateChangeLog(CustomerInfo before, CustomerInfo after, Long operatorId, String operatorName,
                                             CustomerLedgerImportBatch batch, LedgerRow sourceRow)
    {
        if (customerChangeLogService != null)
        {
            customerChangeLogService.recordUpdate(before, after, "ledger_import", operatorId, operatorName,
                    batch.getBatchId(), batch.getFileName(), sourceRow.sourceSheet, sourceRow.rowNumber);
        }
    }

    private MergeBuildResult buildMergedMasterValues(ParseContext context, CustomerLedgerImportCommitRequest request, Long batchId)
    {
        MergeBuildResult result = new MergeBuildResult();
        Map<LedgerRow, Set<String>> suppressedFields = new HashMap<>();
        for (LedgerRow masterRow : context.masterLedgerRows)
        {
            result.mergedRows.put(masterRow, new LinkedHashMap<>(masterRow.values));
        }

        if (context.masterLedgerRows.isEmpty())
        {
            for (LedgerRow personRow : context.personLedgerRows)
            {
                result.mergedRows.put(personRow, new LinkedHashMap<>(personRow.values));
            }
            return result;
        }

        MasterIndex index = buildMasterIndex(context.masterLedgerRows);
        for (LedgerRow personRow : context.personLedgerRows)
        {
            MatchResult matchResult = matchPersonRow(personRow, index);
            if (matchResult.status != MatchStatus.MATCHED)
            {
                continue;
            }
            if (result.skippedRows.contains(matchResult.masterRow))
            {
                continue;
            }
            Map<String, String> merged = result.mergedRows.get(matchResult.masterRow);
            if (merged == null)
            {
                continue;
            }
            for (String field : MERGE_FIELDS)
            {
                if (suppressedFields.getOrDefault(matchResult.masterRow, Collections.emptySet()).contains(field))
                {
                    continue;
                }
                String personValue = personRow.get(field);
                if (StringUtils.isEmpty(personValue))
                {
                    continue;
                }
                String currentValue = merged.getOrDefault(field, "");
                if (StringUtils.isEmpty(currentValue))
                {
                    merged.put(field, personValue);
                    continue;
                }
                if (sameMergeValue(field, currentValue, personValue))
                {
                    continue;
                }

                String strategy = resolveConflictStrategy(request, field);
                if (PROTECTED_MERGE_FIELDS.contains(field))
                {
                    strategy = CONFLICT_KEEP_MASTER;
                }
                if (CONFLICT_USE_PERSON.equals(strategy))
                {
                    merged.put(field, personValue);
                }
                else if (CONFLICT_SKIP_FIELD.equals(strategy))
                {
                    merged.remove(field);
                    suppressedFields.computeIfAbsent(matchResult.masterRow, row -> new HashSet<>()).add(field);
                }
                else if (CONFLICT_SKIP_ROW.equals(strategy))
                {
                    result.mergedRows.remove(matchResult.masterRow);
                    result.skippedRows.add(matchResult.masterRow);
                    result.skippedRowCount++;
                    result.issueCount++;
                    persistCommitIssue(batchId, personRow, field, "MERGE_CONFLICT_ROW_SKIPPED",
                            "总表和人员分表字段冲突，已按提交策略跳过该客户行");
                    break;
                }
            }
        }
        return result;
    }

    private String resolveConflictStrategy(CustomerLedgerImportCommitRequest request, String field)
    {
        if (request != null && request.getFieldConflictStrategies() != null)
        {
            String fieldStrategy = request.getFieldConflictStrategies().get(field);
            if (StringUtils.isNotEmpty(fieldStrategy))
            {
                return normalizeConflictStrategy(fieldStrategy);
            }
        }
        return normalizeConflictStrategy(request == null ? null : request.getMergeConflictStrategy());
    }

    private String normalizeConflictStrategy(String strategy)
    {
        if (StringUtils.isEmpty(strategy))
        {
            return CONFLICT_KEEP_MASTER;
        }
        String normalized = strategy.trim().replace('-', '_').toUpperCase(Locale.ROOT);
        return CONFLICT_STRATEGIES.contains(normalized) ? normalized : CONFLICT_KEEP_MASTER;
    }

    private CustomerInfo buildCustomerInfo(Map<String, String> values, String operatorName, LedgerRow sourceRow)
    {
        CustomerInfo customer = new CustomerInfo();
        String customerName = text(values, "企业名称");
        if (StringUtils.isEmpty(customerName) && sourceRow != null)
        {
            customerName = temporaryCustomerName(values, sourceRow.rowNumber);
        }
        customer.setCustomerName(limitText(customerName, 100));
        customer.setContactPerson(limitText(text(values, "联系人"), 50));
        customer.setContactPhone(limitText(text(values, "联系电话"), 255));
        customer.setGender(limitText(text(values, "性别"), 10));
        customer.setVisitStatus(normalizeVisitStatus(text(values, "状态")));
        customer.setVisitCount(parseVisitCount(values));
        customer.setIntention(normalizeIntention(text(values, "意向")));
        customer.setCustomerCategory(normalizeCustomerCategory(text(values, "客户分类")));
        customer.setRegion(limitText(text(values, "区域"), 50));
        customer.setCompanyAddress(limitText(text(values, "企业地址"), 200));
        customer.setIndustryType(limitText(text(values, "行业代码/类别"), 50));
        customer.setMainProducts(limitText(text(values, "主营产品"), 200));
        customer.setSiteNature(limitText(text(values, "场地性质"), 50));
        customer.setPainPoints(text(values, "企业痛点"));
        customer.setDealResistance(text(values, "成交抗性"));
        customer.setCustomerSituation(text(values, "客情"));
        customer.setRequiredLayout(limitText(text(values, "需求户型"), 100));
        customer.setVisitChannel(limitText(text(values, "到访渠道"), 50));
        customer.setVisitTimeRaw(limitText(visitTimeRaw(values), 255));
        customer.setOwnerName(limitText(text(values, "归属人员"), 50));

        applyAmountWan(customer::setOutputValueRaw, customer::setOutputValue,
                customer::setOutputValueMin, customer::setOutputValueMax, text(values, "上年产值/万"));
        applyAmountWan(customer::setTaxRevenueRaw, customer::setTaxRevenue,
                customer::setTaxRevenueMin, customer::setTaxRevenueMax, text(values, "上年税收/万"));
        customer.setRegisteredCapital(parseAmountWan(text(values, "注册金/万")).valueOrNull());

        applyRent(customer, text(values, "租金/元"));
        applyArea(customer::setAreaRaw, customer::setArea, customer::setAreaMin, customer::setAreaMax, text(values, "面积㎡"));
        applyRequiredArea(customer, text(values, "需求面积/㎡"));

        String dormitory = text(values, "宿舍数量");
        customer.setDormitoryCountRaw(limitText(dormitory, 50));
        customer.setDormitoryCount(parseInteger(dormitory));
        customer.setParkingSpaces(parseInteger(text(values, "车位")));
        customer.setVisitDate(toDate(latestVisitDate(values)));
        customer.setLastFollowTime(toDate(latestFollowDate(text(values, "客情"))));
        customer.setCreateBy(operatorName);
        customer.setCreateTime(new Date());
        clearStructuredRawFields(customer);
        return customer;
    }

    private void clearStructuredRawFields(CustomerInfo customer)
    {
        customer.setOutputValueRaw(null);
        customer.setOutputValueMin(null);
        customer.setOutputValueMax(null);
        customer.setTaxRevenueRaw(null);
        customer.setTaxRevenueMin(null);
        customer.setTaxRevenueMax(null);
        customer.setRentRaw(null);
        customer.setRentMin(null);
        customer.setRentMax(null);
        customer.setRentUnitType(null);
        customer.setRentPeriod(null);
        customer.setRentNote(null);
        customer.setAreaRaw(null);
        customer.setAreaMin(null);
        customer.setAreaMax(null);
        customer.setRequiredAreaRaw(null);
        customer.setRequiredAreaMin(null);
        customer.setRequiredAreaMax(null);
        customer.setDormitoryCountRaw(null);
        customer.setVisitTimeRaw(null);
    }

    private int applyLedgerOwner(CustomerInfo customer, Map<String, String> values, LedgerRow sourceRow, String operatorName, Long batchId,
                                 Map<String, OwnerResolveResult> ownerCache)
    {
        String ownerName = limitText(text(values, "归属人员"), 50);
        if (StringUtils.isEmpty(ownerName))
        {
            customer.setCreateBy(operatorName);
            return 0;
        }

        customer.setOwnerName(ownerName);
        OwnerResolveResult result = resolveOwnerUser(ownerName, ownerCache);
        if (result.status == OwnerResolveStatus.MATCHED && result.user != null)
        {
            customer.setOwnerId(result.user.getUserId());
            customer.setCreateBy(result.user.getUserName());
            return 0;
        }

        customer.setCreateBy(ownerName);
        String issueType = result.status == OwnerResolveStatus.AMBIGUOUS ? "OWNER_USER_AMBIGUOUS" : "OWNER_USER_NOT_FOUND";
        persistCommitIssue(batchId, sourceRow, "归属人员", issueType,
                "归属人员未能唯一匹配系统用户，已按表格姓名写入招商专员文本，后续可补齐用户后人工校正");
        return 1;
    }

    private OwnerResolveResult resolveOwnerUser(String ownerName, Map<String, OwnerResolveResult> ownerCache)
    {
        if (StringUtils.isEmpty(ownerName))
        {
            return OwnerResolveResult.unmatched();
        }
        OwnerResolveResult cached = ownerCache.get(ownerName);
        if (cached != null)
        {
            return cached;
        }

        OwnerResolveResult result = resolveOwnerUserFromMapper(ownerName);
        ownerCache.put(ownerName, result);
        return result;
    }

    private OwnerResolveResult resolveOwnerUserFromMapper(String ownerName)
    {
        if (sysUserMapper == null)
        {
            return OwnerResolveResult.unmatched();
        }

        SysUser byUserName = sysUserMapper.selectUserByUserName(ownerName);
        if (byUserName != null)
        {
            return OwnerResolveResult.matched(byUserName);
        }

        int realNameCount = sysUserMapper.countUserByRealName(ownerName);
        if (realNameCount > 1)
        {
            return OwnerResolveResult.ambiguous();
        }
        if (realNameCount == 1)
        {
            Long userId = sysUserMapper.selectUserIdByRealName(ownerName);
            SysUser byRealName = userId == null ? null : sysUserMapper.selectUserById(userId);
            return byRealName == null ? OwnerResolveResult.unmatched() : OwnerResolveResult.matched(byRealName);
        }
        return OwnerResolveResult.unmatched();
    }

    private FollowActor resolveLedgerFollowActor(Map<String, String> values, Long operatorId, String operatorName,
                                                 Map<String, OwnerResolveResult> ownerCache)
    {
        String ownerName = limitText(text(values, "归属人员"), 50);
        if (StringUtils.isEmpty(ownerName))
        {
            return new FollowActor(operatorId, operatorName);
        }

        OwnerResolveResult result = resolveOwnerUser(ownerName, ownerCache);
        if (result.status == OwnerResolveStatus.MATCHED && result.user != null)
        {
            return new FollowActor(result.user.getUserId(), ownerName);
        }
        return new FollowActor(null, ownerName);
    }

    private void applyAmountWan(Consumer<String> rawSetter, Consumer<BigDecimal> valueSetter,
                                Consumer<BigDecimal> minSetter, Consumer<BigDecimal> maxSetter, String source)
    {
        rawSetter.accept(limitText(source, 100));
        NumericRange range = parseAmountWan(source);
        if (range.value != null)
        {
            valueSetter.accept(range.value);
            minSetter.accept(range.min);
            maxSetter.accept(range.max);
        }
    }

    private void applyRent(CustomerInfo customer, String source)
    {
        customer.setRentRaw(limitText(source, 100));
        if (StringUtils.isEmpty(source))
        {
            return;
        }
        if (source.contains("/年") || source.contains("年"))
        {
            customer.setRentPeriod("year");
        }
        if (source.contains("元/㎡") || source.contains("元/平") || source.contains("元/平方"))
        {
            customer.setRentUnitType("unit_price");
        }
        else if (source.contains("万") || source.contains("w") || source.contains("W"))
        {
            customer.setRentUnitType("total_amount");
        }
        if (isAmbiguousRentText(source))
        {
            customer.setRentNote(limitText(source, 255));
            return;
        }
        NumericRange rent = parseCurrencyYuan(source);
        if (rent.value != null)
        {
            customer.setRent(rent.value);
            customer.setRentMin(rent.min);
            customer.setRentMax(rent.max);
        }
        if (!PLAIN_DECIMAL_PATTERN.matcher(source.replace(",", "").trim()).matches())
        {
            customer.setRentNote(limitText(source, 255));
        }
    }

    private boolean isAmbiguousRentText(String source)
    {
        boolean hasAreaUnit = source.contains("平方") || source.contains("平米") || source.contains("㎡");
        boolean explicitUnitPrice = source.contains("元/㎡") || source.contains("元/平") || source.contains("元/平方");
        return source.contains("楼") || source.contains("层") || (hasAreaUnit && !explicitUnitPrice);
    }

    private void applyArea(Consumer<String> rawSetter, Consumer<BigDecimal> valueSetter,
                           Consumer<BigDecimal> minSetter, Consumer<BigDecimal> maxSetter, String source)
    {
        rawSetter.accept(limitText(source, 100));
        NumericRange range = parseAreaSquareMeter(source);
        if (range.value != null)
        {
            valueSetter.accept(range.value);
            minSetter.accept(range.min);
            maxSetter.accept(range.max);
        }
    }

    private void applyRequiredArea(CustomerInfo customer, String source)
    {
        applyArea(customer::setRequiredAreaRaw, customer::setRequiredArea,
                customer::setRequiredAreaMin, customer::setRequiredAreaMax, source);
        customer.setRequiredFloor(limitText(extractFloor(source), 50));
        if (StringUtils.isNotEmpty(source) && looksLikeSpaceNeed(source))
        {
            customer.setRequiredSpaceNote(limitText(source, 255));
        }
    }

    private CustomerPatch buildImportUpdatePatch(CustomerInfo existing, CustomerInfo incoming, String operatorName)
    {
        CustomerInfo patch = new CustomerInfo();
        patch.setId(existing.getId());
        patch.setUpdateBy(operatorName);
        int count = 0;
        count += copyStringIfDifferent(existing.getContactPerson(), incoming.getContactPerson(), patch::setContactPerson);
        count += copyStringIfDifferent(existing.getContactPhone(), incoming.getContactPhone(), patch::setContactPhone);
        count += copyStringIfDifferent(existing.getGender(), incoming.getGender(), patch::setGender);
        count += copyStringIfDifferent(existing.getVisitStatus(), incoming.getVisitStatus(), patch::setVisitStatus);
        count += copyStringIfDifferent(existing.getIntention(), incoming.getIntention(), patch::setIntention);
        count += copyStringIfDifferent(existing.getCustomerCategory(), incoming.getCustomerCategory(), patch::setCustomerCategory);
        count += copyStringIfDifferent(existing.getRegion(), incoming.getRegion(), patch::setRegion);
        count += copyStringIfDifferent(existing.getCompanyAddress(), incoming.getCompanyAddress(), patch::setCompanyAddress);
        count += copyStringIfDifferent(existing.getIndustryType(), incoming.getIndustryType(), patch::setIndustryType);
        count += copyStringIfDifferent(existing.getMainProducts(), incoming.getMainProducts(), patch::setMainProducts);
        count += copyDecimalIfDifferent(existing.getOutputValue(), incoming.getOutputValue(), patch::setOutputValue);
        count += copyDecimalIfDifferent(existing.getTaxRevenue(), incoming.getTaxRevenue(), patch::setTaxRevenue);
        count += copyDecimalIfDifferent(existing.getRegisteredCapital(), incoming.getRegisteredCapital(), patch::setRegisteredCapital);
        count += copyStringIfDifferent(existing.getSiteNature(), incoming.getSiteNature(), patch::setSiteNature);
        count += copyDecimalIfDifferent(existing.getRent(), incoming.getRent(), patch::setRent);
        count += copyDecimalIfDifferent(existing.getArea(), incoming.getArea(), patch::setArea);
        count += copyStringIfDifferent(existing.getPainPoints(), incoming.getPainPoints(), patch::setPainPoints);
        count += copyStringIfDifferent(existing.getDealResistance(), incoming.getDealResistance(), patch::setDealResistance);
        count += copyStringIfDifferent(existing.getCustomerSituation(), incoming.getCustomerSituation(), patch::setCustomerSituation);
        count += copyDecimalIfDifferent(existing.getRequiredArea(), incoming.getRequiredArea(), patch::setRequiredArea);
        count += copyStringIfDifferent(existing.getRequiredFloor(), incoming.getRequiredFloor(), patch::setRequiredFloor);
        count += copyStringIfDifferent(existing.getRequiredSpaceNote(), incoming.getRequiredSpaceNote(), patch::setRequiredSpaceNote);
        count += copyStringIfDifferent(existing.getRequiredLayout(), incoming.getRequiredLayout(), patch::setRequiredLayout);
        count += copyIntegerIfDifferent(existing.getDormitoryCount(), incoming.getDormitoryCount(), patch::setDormitoryCount);
        count += copyIntegerIfDifferent(existing.getParkingSpaces(), incoming.getParkingSpaces(), patch::setParkingSpaces);
        count += copyDateIfDifferent(existing.getVisitDate(), incoming.getVisitDate(), patch::setVisitDate);
        count += copyStringIfDifferent(existing.getVisitChannel(), incoming.getVisitChannel(), patch::setVisitChannel);
        count += copyIntegerIfDifferent(existing.getVisitCount(), incoming.getVisitCount(), patch::setVisitCount);
        if (StringUtils.isNotEmpty(incoming.getOwnerName()))
        {
            count += copyLongIfDifferent(existing.getOwnerId(), incoming.getOwnerId(), patch::setOwnerId);
            count += copyStringIfDifferent(existing.getOwnerName(), incoming.getOwnerName(), patch::setOwnerName);
            count += copyStringIfDifferent(existing.getCreateBy(), incoming.getCreateBy(), patch::setCreateBy);
        }
        count += copyLaterDate(existing.getLastFollowTime(), incoming.getLastFollowTime(), patch::setLastFollowTime);
        return new CustomerPatch(patch, count);
    }

    private ExistingCustomerMatch matchExistingCustomer(CustomerInfo incoming)
    {
        String nameKey = normalizeKey(incoming.getCustomerName());
        Set<String> phones = extractPhones(incoming.getContactPhone());
        List<CustomerInfo> candidates = customerInfoMapper.selectLedgerImportCandidates(nameKey, new ArrayList<>(phones));
        if (candidates == null || candidates.isEmpty())
        {
            return new ExistingCustomerMatch(MatchStatus.UNMATCHED, null, null);
        }
        candidates = ownerCompatibleCandidates(incoming, candidates);
        if (candidates.isEmpty())
        {
            return new ExistingCustomerMatch(MatchStatus.UNMATCHED, null, null);
        }

        CustomerInfo match = uniqueCustomer(candidates, customer -> normalizeKey(customer.getCustomerName()).equals(nameKey)
                && phonesIntersect(phones, extractPhones(customer.getContactPhone())));
        if (match != null)
        {
            return new ExistingCustomerMatch(MatchStatus.MATCHED, match, "DB_NAME_PHONE");
        }

        match = uniqueCustomer(candidates, customer -> phonesIntersect(phones, extractPhones(customer.getContactPhone())));
        if (match != null)
        {
            return new ExistingCustomerMatch(MatchStatus.MATCHED, match, "DB_PHONE_UNIQUE");
        }

        String contactKey = normalizeKey(incoming.getContactPerson());
        match = uniqueCustomer(candidates, customer -> StringUtils.isNotEmpty(nameKey)
                && nameKey.equals(normalizeKey(customer.getCustomerName()))
                && StringUtils.isNotEmpty(contactKey)
                && contactKey.equals(normalizeKey(customer.getContactPerson())));
        if (match != null)
        {
            return new ExistingCustomerMatch(MatchStatus.MATCHED, match, "DB_NAME_CONTACT");
        }

        match = uniqueCustomer(candidates, customer -> StringUtils.isNotEmpty(nameKey)
                && nameKey.equals(normalizeKey(customer.getCustomerName())));
        if (match != null)
        {
            return new ExistingCustomerMatch(MatchStatus.MATCHED, match, "DB_NAME_UNIQUE");
        }

        return candidates.size() == 1
                ? new ExistingCustomerMatch(MatchStatus.MATCHED, candidates.get(0), "DB_SINGLE_CANDIDATE")
                : new ExistingCustomerMatch(MatchStatus.AMBIGUOUS, null, null);
    }

    private List<CustomerInfo> ownerCompatibleCandidates(CustomerInfo incoming, List<CustomerInfo> candidates)
    {
        List<CustomerInfo> result = new ArrayList<>();
        for (CustomerInfo candidate : candidates)
        {
            if (sameOwnerBoundary(incoming, candidate))
            {
                result.add(candidate);
            }
        }
        return result;
    }

    private boolean sameOwnerBoundary(CustomerInfo incoming, CustomerInfo candidate)
    {
        boolean incomingHasOwner = incoming.getOwnerId() != null || StringUtils.isNotEmpty(incoming.getOwnerName());
        if (!incomingHasOwner)
        {
            return true;
        }
        if (incoming.getOwnerId() != null && candidate.getOwnerId() != null)
        {
            return Objects.equals(incoming.getOwnerId(), candidate.getOwnerId());
        }

        String incomingOwnerName = normalizeKey(incoming.getOwnerName());
        String candidateOwnerName = normalizeKey(candidate.getOwnerName());
        if (StringUtils.isNotEmpty(incomingOwnerName) && StringUtils.isNotEmpty(candidateOwnerName))
        {
            return incomingOwnerName.equals(candidateOwnerName);
        }

        Set<String> incomingKeys = ownerBoundaryKeys(incoming, true);
        Set<String> candidateKeys = ownerBoundaryKeys(candidate, false);
        if (incomingKeys.isEmpty() || candidateKeys.isEmpty())
        {
            return true;
        }
        for (String key : incomingKeys)
        {
            if (candidateKeys.contains(key))
            {
                return true;
            }
        }
        return false;
    }

    private Set<String> ownerBoundaryKeys(CustomerInfo customer, boolean includeCreateByWithOwnerName)
    {
        Set<String> keys = new LinkedHashSet<>();
        String ownerName = normalizeKey(customer.getOwnerName());
        if (StringUtils.isNotEmpty(ownerName))
        {
            keys.add(ownerName);
            if (includeCreateByWithOwnerName)
            {
                addOwnerBoundaryKey(keys, customer.getCreateBy());
            }
            return keys;
        }
        addOwnerBoundaryKey(keys, customer.getCreateBy());
        return keys;
    }

    private void addOwnerBoundaryKey(Set<String> keys, String value)
    {
        String key = normalizeKey(value);
        if (StringUtils.isNotEmpty(key))
        {
            keys.add(key);
        }
    }

    private CustomerInfo uniqueCustomer(List<CustomerInfo> candidates, java.util.function.Predicate<CustomerInfo> predicate)
    {
        CustomerInfo found = null;
        for (CustomerInfo candidate : candidates)
        {
            if (!predicate.test(candidate))
            {
                continue;
            }
            if (found != null && !Objects.equals(found.getId(), candidate.getId()))
            {
                return null;
            }
            found = candidate;
        }
        return found;
    }

    private boolean phonesIntersect(Set<String> left, Set<String> right)
    {
        if (left.isEmpty() || right.isEmpty())
        {
            return false;
        }
        for (String phone : left)
        {
            if (right.contains(phone))
            {
                return true;
            }
        }
        return false;
    }

    private void persistCommitIssue(Long batchId, LedgerRow row, String fieldName, String issueType, String message)
    {
        CustomerLedgerImportIssue issue = new CustomerLedgerImportIssue();
        issue.setBatchId(batchId);
        issue.setSourceSheet(row.sourceSheet);
        issue.setSourceRow(row.rowNumber);
        issue.setFieldName(fieldName);
        issue.setIssueType(issueType);
        issue.setSeverity("warning");
        issue.setSourceValueSummary(keySummary(row));
        issue.setMessage(message);
        issue.setHandlingSuggestion(suggestionFor(issueType));
        issue.setResolved(0);
        customerLedgerImportMapper.insertImportIssue(issue);
    }

    private int persistImportSourceIfAbsent(CustomerLedgerImportBatch batch, Long customerId, Long followRecordId,
                                            LedgerRow row, String segmentHash, String sourceType)
    {
        if (sourceExists(batch.getFileHash(), row, segmentHash, sourceType))
        {
            return 0;
        }
        persistImportSource(batch, customerId, followRecordId, row, segmentHash, sourceType);
        return 1;
    }

    private void persistImportSource(CustomerLedgerImportBatch batch, Long customerId, Long followRecordId,
                                     LedgerRow row, String segmentHash, String sourceType)
    {
        CustomerLedgerImportSource source = new CustomerLedgerImportSource();
        source.setBatchId(batch.getBatchId());
        source.setCustomerId(customerId);
        source.setFollowRecordId(followRecordId);
        source.setSourceFileHash(batch.getFileHash());
        source.setSourceSheet(row.sourceSheet);
        source.setSourceRow(row.rowNumber);
        source.setSourceSegmentHash(segmentHash);
        source.setSourceType(sourceType);
        customerLedgerImportMapper.insertImportSource(source);
    }

    private boolean sourceExists(String fileHash, LedgerRow row, String segmentHash, String sourceType)
    {
        return customerLedgerImportMapper.countImportSourceBySegment(fileHash, row.sourceSheet, row.rowNumber, segmentHash, sourceType) > 0;
    }

    private String customerRowSourceHash(LedgerRow row)
    {
        return sha256("customer|" + row.sourceSheet + "|" + row.rowNumber + "|" + row.name + "|" + String.join("|", row.phones));
    }

    private CustomerLedgerImportCommitResult buildCommitResult(CustomerLedgerImportBatch batch, CustomerLedgerImportPreview preview, String message)
    {
        CustomerLedgerImportCommitResult result = new CustomerLedgerImportCommitResult();
        result.setBatchId(batch.getBatchId());
        result.setToken(preview.getToken());
        result.setStatus(batch.getStatus());
        result.setIssueCount(preview.getIssues().size());
        result.setWarningCount(preview.getWarningCount());
        result.setErrorCount(preview.getErrorCount());
        result.setEstimatedFollowRecords(preview.getEstimatedFollowRecords());
        result.setEstimatedVisitRecords(preview.getEstimatedVisitRecords());
        result.setCustomerWriteEnabled("committed".equals(batch.getStatus()));
        result.setSuccessCount(batch.getSuccessCount());
        result.setInsertCount(batch.getInsertCount());
        result.setUpdateCount(batch.getUpdateCount());
        result.setFailureCount(batch.getFailureCount());
        result.setMessage(message);
        return result;
    }

    private String suggestionFor(String issueType)
    {
        if ("MERGE_FIELD_CONFLICT".equals(issueType))
        {
            return "请在前端冲突处理区选择保留总表、使用人员表、跳过字段或跳过冲突客户";
        }
        if ("MERGE_CONFLICT_ROW_SKIPPED".equals(issueType))
        {
            return "该客户行已按冲突策略跳过，请人工复核后重新导入或手工维护";
        }
        if ("UNMATCHED_PERSON_ROW".equals(issueType) || "AMBIGUOUS_CUSTOMER_MATCH".equals(issueType))
        {
            return "请人工确认该人员分表行应新增客户还是合并到已有客户";
        }
        if ("MONTH_DAY_WITHOUT_YEAR".equals(issueType))
        {
            return "无法确定年份时不要写入last_follow_time，可保留客情正文等待人工确认";
        }
        if ("MULTI_VISIT_DATES".equals(issueType))
        {
            return "拜访时间/到访日期只更新客户拜访日期和到访次数；跟进记录以客情正文为准，避免生成无正文的Excel日期记录";
        }
        if ("TEMP_CUSTOMER_NAME_ASSIGNED".equals(issueType))
        {
            return "导入会使用待补充{序号}作为稳定临时名称，后续请在客户详情中补齐真实企业名称";
        }
        if ("AMBIGUOUS_DB_CUSTOMER_MATCH".equals(issueType))
        {
            return "请在前端冲突列表中选择目标客户后再合并，避免写入到错误客户";
        }
        if ("OWNER_USER_NOT_FOUND".equals(issueType) || "OWNER_USER_AMBIGUOUS".equals(issueType))
        {
            return "请确认归属人员是否已存在且唯一，必要时补齐用户后再手工调整客户招商专员";
        }
        return "请按预览问题说明处理，当前阶段仅记录脱敏摘要";
    }

    private int nvl(Integer value)
    {
        return value == null ? 0 : value;
    }

    private String text(Map<String, String> values, String field)
    {
        if (values == null)
        {
            return null;
        }
        String value = values.get(field);
        if (value == null)
        {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String limitText(String value, int maxLength)
    {
        if (StringUtils.isEmpty(value))
        {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    private String temporaryCustomerName(Map<String, String> values, int rowNumber)
    {
        String sequence = values == null ? null : text(values, "序号");
        String suffix = StringUtils.isNotEmpty(sequence) ? normalizeTemporaryNameSuffix(sequence) : String.valueOf(rowNumber);
        if (StringUtils.isEmpty(suffix))
        {
            suffix = String.valueOf(rowNumber);
        }
        return "待补充" + suffix;
    }

    private String normalizeTemporaryNameSuffix(String value)
    {
        return value == null ? "" : value.replaceAll("\\s+", "").replaceAll("[^0-9A-Za-z\\u4e00-\\u9fa5_-]", "");
    }

    private String normalizeVisitStatus(String value)
    {
        return STATUS_VALUES.contains(value) ? value : null;
    }

    private String normalizeIntention(String value)
    {
        return INTENTION_VALUES.contains(value) ? value : null;
    }

    private String normalizeCustomerCategory(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return null;
        }
        String normalized = normalizeMergeValue("客户分类", value);
        return CATEGORY_PATTERN.matcher(normalized).matches() ? normalized.substring(0, 1).toUpperCase(Locale.ROOT) : null;
    }

    private Integer parseVisitCount(Map<String, String> values)
    {
        Integer explicit = parseInteger(text(values, "到访次数"));
        if (explicit != null)
        {
            return explicit;
        }
        int inferred = visitDateTokens(values).size();
        return inferred > 0 ? inferred : null;
    }

    private String visitTimeRaw(Map<String, String> values)
    {
        String visitDate = text(values, "到访日期");
        String visitTime = text(values, "拜访时间");
        if (StringUtils.isNotEmpty(visitDate) && StringUtils.isNotEmpty(visitTime) && !visitDate.equals(visitTime))
        {
            return "到访日期：" + visitDate + "\n拜访时间：" + visitTime;
        }
        return StringUtils.isNotEmpty(visitTime) ? visitTime : visitDate;
    }

    private LocalDate latestVisitDate(Map<String, String> values)
    {
        LocalDate latest = null;
        for (ParsedDateToken token : visitDateTokens(values))
        {
            if (latest == null || token.date.isAfter(latest))
            {
                latest = token.date;
            }
        }
        return latest;
    }

    private List<ParsedDateToken> visitDateTokens(Map<String, String> values)
    {
        List<ParsedDateToken> tokens = new ArrayList<>();
        for (String field : DATE_FIELDS)
        {
            String value = text(values, field);
            if (StringUtils.isNotEmpty(value))
            {
                tokens.addAll(parseDateTokens(value, false).tokens);
            }
        }
        return tokens;
    }

    private LocalDate latestFollowDate(String situation)
    {
        if (StringUtils.isEmpty(situation))
        {
            return null;
        }
        DateParseResult dateResult = parseDateTokens(situation, false);
        LocalDate latest = null;
        for (FollowSegment segment : splitFollowSegments(situation, dateResult))
        {
            if (segment.date != null && (latest == null || segment.date.isAfter(latest)))
            {
                latest = segment.date;
            }
        }
        return latest;
    }

    private Date toDate(LocalDate localDate)
    {
        return localDate == null ? null : Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private Integer parseInteger(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return null;
        }
        Matcher matcher = NUMBER_PATTERN.matcher(value.replace(",", ""));
        if (!matcher.find())
        {
            return null;
        }
        return new BigDecimal(matcher.group()).setScale(0, RoundingMode.DOWN).intValue();
    }

    private BigDecimal parseDecimal(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return null;
        }
        String normalized = value.replace(",", "").trim();
        return PLAIN_DECIMAL_PATTERN.matcher(normalized).matches() ? new BigDecimal(normalized) : null;
    }

    private NumericRange parseAmountWan(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return NumericRange.empty();
        }
        BigDecimal multiplier = BigDecimal.ONE;
        if (value.contains("亿"))
        {
            multiplier = new BigDecimal("10000");
        }
        else if (value.contains("千万"))
        {
            multiplier = new BigDecimal("1000");
        }
        else if (value.contains("百万"))
        {
            multiplier = new BigDecimal("100");
        }
        return parseNumericRange(value, multiplier);
    }

    private NumericRange parseCurrencyYuan(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return NumericRange.empty();
        }
        BigDecimal multiplier = BigDecimal.ONE;
        if (value.contains("亿"))
        {
            multiplier = new BigDecimal("100000000");
        }
        else if (value.contains("千万"))
        {
            multiplier = new BigDecimal("10000000");
        }
        else if (value.contains("百万"))
        {
            multiplier = new BigDecimal("1000000");
        }
        else if (value.contains("万") || value.contains("w") || value.contains("W"))
        {
            multiplier = new BigDecimal("10000");
        }
        return parseNumericRange(value, multiplier);
    }

    private NumericRange parseAreaSquareMeter(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return NumericRange.empty();
        }
        BigDecimal multiplier = BigDecimal.ONE;
        boolean hasAreaUnit = value.contains("㎡") || value.contains("平方") || value.contains("平米") || value.contains("亩");
        if (value.contains("亩"))
        {
            multiplier = MU_TO_SQUARE_METER;
        }
        else if (value.contains("万") && (value.contains("平方") || value.contains("平米") || value.contains("㎡")))
        {
            multiplier = new BigDecimal("10000");
        }
        else if (value.contains("千") && (value.contains("平方") || value.contains("平米") || value.contains("㎡")))
        {
            multiplier = new BigDecimal("1000");
        }
        List<BigDecimal> numbers = extractNumbers(value);
        if (numbers.isEmpty())
        {
            return NumericRange.empty();
        }
        if (looksLikeSpaceNeed(value) && !hasAreaUnit && maxNumber(numbers).compareTo(new BigDecimal("50")) < 0)
        {
            return NumericRange.empty();
        }
        return buildNumericRange(numbers, RANGE_SEPARATOR_PATTERN.matcher(value).find(), multiplier);
    }

    private NumericRange parseNumericRange(String value, BigDecimal multiplier)
    {
        List<BigDecimal> numbers = extractNumbers(value);
        if (numbers.isEmpty())
        {
            return NumericRange.empty();
        }
        return buildNumericRange(numbers, RANGE_SEPARATOR_PATTERN.matcher(value).find(), multiplier);
    }

    private NumericRange buildNumericRange(List<BigDecimal> numbers, boolean hasRangeSeparator, BigDecimal multiplier)
    {
        BigDecimal min = numbers.get(0).multiply(multiplier);
        BigDecimal max = hasRangeSeparator && numbers.size() > 1 ? numbers.get(1).multiply(multiplier) : min;
        if (min.compareTo(max) > 0)
        {
            BigDecimal swap = min;
            min = max;
            max = swap;
        }
        min = min.setScale(2, RoundingMode.HALF_UP);
        max = max.setScale(2, RoundingMode.HALF_UP);
        BigDecimal value = min.add(max).divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        return new NumericRange(value, min, max);
    }

    private List<BigDecimal> extractNumbers(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return Collections.emptyList();
        }
        List<BigDecimal> numbers = new ArrayList<>();
        Matcher matcher = NUMBER_PATTERN.matcher(value.replace(",", ""));
        while (matcher.find())
        {
            numbers.add(new BigDecimal(matcher.group()));
        }
        return numbers;
    }

    private BigDecimal maxNumber(List<BigDecimal> numbers)
    {
        BigDecimal max = BigDecimal.ZERO;
        for (BigDecimal number : numbers)
        {
            if (number.compareTo(max) > 0)
            {
                max = number;
            }
        }
        return max;
    }

    private String extractFloor(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return null;
        }
        Matcher matcher = FLOOR_PATTERN.matcher(value);
        return matcher.find() ? matcher.group(1).replaceAll("\\s+", "") : null;
    }

    private int copyStringIfBlank(String existing, String incoming, Consumer<String> setter)
    {
        if (StringUtils.isEmpty(existing) && StringUtils.isNotEmpty(incoming))
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private int copyStringIfDifferent(String existing, String incoming, Consumer<String> setter)
    {
        if (StringUtils.isNotEmpty(incoming) && !Objects.equals(existing, incoming))
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private int copyLongIfDifferent(Long existing, Long incoming, Consumer<Long> setter)
    {
        if (incoming != null && !Objects.equals(existing, incoming))
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private int copyIntegerIfDifferent(Integer existing, Integer incoming, Consumer<Integer> setter)
    {
        if (incoming != null && !Objects.equals(existing, incoming))
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private int copyIntegerIfNull(Integer existing, Integer incoming, Consumer<Integer> setter)
    {
        if (existing == null && incoming != null)
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private int copyDecimalIfDifferent(BigDecimal existing, BigDecimal incoming, Consumer<BigDecimal> setter)
    {
        if (incoming != null && (existing == null || existing.compareTo(incoming) != 0))
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private int copyDecimalIfNull(BigDecimal existing, BigDecimal incoming, Consumer<BigDecimal> setter)
    {
        if (existing == null && incoming != null)
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private int copyDateIfDifferent(Date existing, Date incoming, Consumer<Date> setter)
    {
        if (incoming != null && !Objects.equals(existing, incoming))
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private int copyLaterDate(Date existing, Date incoming, Consumer<Date> setter)
    {
        if (incoming != null && (existing == null || incoming.after(existing)))
        {
            setter.accept(incoming);
            return 1;
        }
        return 0;
    }

    private void parseSheet(Sheet sheet, ParseContext context)
    {
        HeaderInfo headerInfo = findHeader(sheet, context.formatter);
        Map<Integer, String> headers = headerInfo.headersByIndex;
        boolean sourceSheet = isSourceSheet(sheet.getSheetName(), headers);

        CustomerLedgerSheetSummary sheetSummary = new CustomerLedgerSheetSummary();
        sheetSummary.setSheetName(sheet.getSheetName());
        sheetSummary.setSourceSheet(sourceSheet);
        sheetSummary.setMasterSheet(MASTER_SHEET_NAME.equals(sheet.getSheetName()));
        sheetSummary.setHeaderRow(headerInfo.rowIndex + 1);
        sheetSummary.setHeaderCount(headers.size());
        sheetSummary.setDataRows(0);
        sheetSummary.setValidRows(0);
        sheetSummary.setSkippedInstructionRows(0);
        sheetSummary.setBlankKeyRows(0);

        for (String header : headers.values())
        {
            if (!isKnownHeader(header))
            {
                sheetSummary.getUnknownHeaders().add(header);
                if (sourceSheet)
                {
                    addIssue(context, sheet.getSheetName(), headerInfo.rowIndex + 1, header, "warning", "UNKNOWN_HEADER",
                            "来源sheet存在未识别表头，preview不会按该列入库", safeSummary(header, header));
                }
            }
        }

        if (!sourceSheet)
        {
            context.skippedSheetCount++;
            context.preview.getSheets().add(sheetSummary);
            return;
        }

        context.sourceSheetCount++;
        for (int rowIndex = headerInfo.rowIndex + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++)
        {
            Row row = sheet.getRow(rowIndex);
            if (isEmptyRow(row, context.formatter))
            {
                continue;
            }
            sheetSummary.setDataRows(sheetSummary.getDataRows() + 1);

            RowView rowView = new RowView(row, headers, context.formatter);
            if (isInstructionRow(rowView))
            {
                context.skippedInstructionRows++;
                sheetSummary.setSkippedInstructionRows(sheetSummary.getSkippedInstructionRows() + 1);
                continue;
            }

            boolean hasName = StringUtils.isNotEmpty(rowView.get("企业名称"));
            boolean hasPhone = StringUtils.isNotEmpty(rowView.get("联系电话"));
            Map<String, String> rowValues = rowView.values();
            boolean generatedCustomerName = false;
            if (!hasName)
            {
                generatedCustomerName = true;
                rowValues.put("企业名称", temporaryCustomerName(rowValues, rowIndex + 1));
                addIssue(context, sheet.getSheetName(), rowIndex + 1, "企业名称", "warning", "TEMP_CUSTOMER_NAME_ASSIGNED",
                        "企业名称为空，导入时将使用稳定临时名称，后续可人工补齐真实企业名称", "empty");
            }
            if (!hasPhone)
            {
                addIssue(context, sheet.getSheetName(), rowIndex + 1, "联系电话", "warning", "PARTIAL_KEY",
                        "联系电话为空，后续只能按企业名称弱匹配", "empty");
            }

            sheetSummary.setValidRows(sheetSummary.getValidRows() + 1);
            context.validCustomerRows++;
            if (MASTER_SHEET_NAME.equals(sheet.getSheetName()))
            {
                context.masterRows++;
                context.masterKeys.add(keyOf(rowValues));
                context.masterLedgerRows.add(new LedgerRow(sheet.getSheetName(), rowIndex + 1, true, rowValues, generatedCustomerName));
            }
            else
            {
                context.personRows++;
                context.personKeys.add(keyOf(rowValues));
                context.personLedgerRows.add(new LedgerRow(sheet.getSheetName(), rowIndex + 1, false, rowValues, generatedCustomerName));
            }

            collectFields(rowView, context);
            collectDomains(sheet.getSheetName(), rowIndex + 1, rowView, context);
            detectPhoneIssues(sheet.getSheetName(), rowIndex + 1, rowView, context);
            detectDateIssues(sheet.getSheetName(), rowIndex + 1, rowView, context);
            detectNumericIssues(sheet.getSheetName(), rowIndex + 1, rowView, context);
            detectTextLengthIssues(sheet.getSheetName(), rowIndex + 1, rowView, context);
        }
        context.preview.getSheets().add(sheetSummary);
    }

    private HeaderInfo findHeader(Sheet sheet, DataFormatter formatter)
    {
        HeaderInfo best = new HeaderInfo();
        int last = Math.min(sheet.getLastRowNum(), sheet.getFirstRowNum() + HEADER_SCAN_ROWS - 1);
        for (int rowIndex = sheet.getFirstRowNum(); rowIndex <= last; rowIndex++)
        {
            Row row = sheet.getRow(rowIndex);
            if (row == null)
            {
                continue;
            }
            HeaderInfo candidate = new HeaderInfo();
            candidate.rowIndex = rowIndex;
            short lastCell = row.getLastCellNum();
            if (lastCell < 0)
            {
                continue;
            }
            for (int col = 0; col < lastCell; col++)
            {
                String canonical = canonicalHeader(cellText(row.getCell(col), formatter));
                if (StringUtils.isNotEmpty(canonical))
                {
                    candidate.headersByIndex.put(col, canonical);
                    candidate.score += isKnownHeader(canonical) ? 3 : 1;
                }
            }
            if (candidate.score > best.score)
            {
                best = candidate;
            }
        }
        return best;
    }

    private boolean isSourceSheet(String sheetName, Map<Integer, String> headers)
    {
        if (SKIPPED_SHEETS.contains(sheetName))
        {
            return false;
        }
        return headers.containsValue("企业名称") || headers.containsValue("联系电话") || headers.containsValue("客情");
    }

    private void collectFields(RowView rowView, ParseContext context)
    {
        for (String header : rowView.headers.values())
        {
            String value = rowView.get(header);
            if (StringUtils.isNotEmpty(value))
            {
                increment(context.fieldCoverage, header);
            }
        }
    }

    private void collectDomains(String sheetName, int rowNumber, RowView rowView, ParseContext context)
    {
        for (String field : DOMAIN_FIELDS)
        {
            String value = rowView.get(field);
            if (StringUtils.isEmpty(value))
            {
                continue;
            }
            context.domains.computeIfAbsent(field, k -> new LinkedHashMap<>());
            increment(context.domains.get(field), value);
            if ("状态".equals(field) && !STATUS_VALUES.contains(value))
            {
                addIssue(context, sheetName, rowNumber, field, "warning", "UNKNOWN_VISIT_STATUS",
                        "状态必须是到访、非到访、交付、签约之一", safeSummary(field, value));
            }
            else if ("意向".equals(field) && !INTENTION_VALUES.contains(value))
            {
                addIssue(context, sheetName, rowNumber, field, "warning", "UNKNOWN_INTENTION",
                        "意向应独立于客户分类，仅支持非本案客户/高/一般/无", safeSummary(field, value));
            }
            else if ("客户分类".equals(field) && !CATEGORY_PATTERN.matcher(value).matches())
            {
                addIssue(context, sheetName, rowNumber, field, "warning", "UNKNOWN_CUSTOMER_CATEGORY",
                        "客户分类应为A/B/C/D或带“类”的变体", safeSummary(field, value));
            }
        }
    }

    private void detectPhoneIssues(String sheetName, int rowNumber, RowView rowView, ParseContext context)
    {
        String value = rowView.get("联系电话");
        if (StringUtils.isEmpty(value))
        {
            return;
        }
        Set<String> phones = extractPhones(value);
        if (value.length() > 20)
        {
            addIssue(context, sheetName, rowNumber, "联系电话", "info", "LONG_PHONE_TEXT",
                    "联系电话超过20字符，已要求数据库扩容并保留原文", safeSummary("联系电话", value));
        }
        if (value.contains("\n") || value.contains("\r") || phones.size() > 1)
        {
            addIssue(context, sheetName, rowNumber, "联系电话", "info", "MULTI_PHONE",
                    "联系电话疑似包含多个号码，后续需拆标准化号码用于匹配", safeSummary("联系电话", value));
        }
    }

    private void detectDateIssues(String sheetName, int rowNumber, RowView rowView, ParseContext context)
    {
        for (String field : DATE_FIELDS)
        {
            Cell cell = rowView.cell(field);
            String value = rowView.get(field);
            if (StringUtils.isEmpty(value))
            {
                continue;
            }
            DateParseResult dateResult = parseDateTokens(value, false);
            int strongDates = dateResult.tokens.size();
            if (strongDates > 0)
            {
                if (strongDates > 1)
                {
                    addIssue(context, sheetName, rowNumber, field, "info", "MULTI_VISIT_DATES",
                            "字段内包含多个实地拜访日期，仅用于客户拜访日期/到访次数，不再自动生成跟进记录", safeSummary(field, value));
                }
                if (dateResult.usedTwoDigitYear)
                {
                    addIssue(context, sheetName, rowNumber, field, "info", "TWO_DIGIT_YEAR",
                            "字段包含两位年份，后续按2000年后年份解析", safeSummary(field, value));
                }
                if (dateResult.looseDate)
                {
                    addIssue(context, sheetName, rowNumber, field, "warning", "LOOSE_DATE",
                            "日期含双点等异常分隔符，需要容错解析并记录问题摘要", safeSummary(field, value));
                }
                if (dateResult.uncertainMonthDayCount > 0)
                {
                    addIssue(context, sheetName, rowNumber, field, "warning", "MONTH_DAY_WITHOUT_YEAR",
                            "字段还包含无年份月日，不能直接当作实地拜访日期", safeSummary(field, value));
                }
                continue;
            }
            if (isExcelSerialDate(cell))
            {
                addIssue(context, sheetName, rowNumber, field, "info", "EXCEL_DATE_SERIAL",
                        "字段是Excel日期序列号，后续应按1900日期系统解析为日期", safeSummary(field, value));
            }
            else if ("######".equals(value))
            {
                addIssue(context, sheetName, rowNumber, field, "warning", "HASH_DATE",
                        "日期显示为######，不能猜测日期", safeSummary(field, value));
            }
            else
            {
                addIssue(context, sheetName, rowNumber, field, "warning", "DATE_TEXT_REMARK",
                        "字段不是明确日期，可能是备注或来源说明", safeSummary(field, value));
            }
        }

        String situation = rowView.get("客情");
        if (StringUtils.isNotEmpty(situation))
        {
            DateParseResult dateResult = parseDateTokens(situation, false);
            List<FollowSegment> segments = splitFollowSegments(situation, dateResult);
            if (segments.isEmpty())
            {
                context.estimatedFollowRecords++;
                context.estimatedOtherFollowRecords++;
            }
            else
            {
                int datedSegments = 0;
                context.estimatedFollowRecords += segments.size();
                for (FollowSegment segment : segments)
                {
                    if (segment.date != null)
                    {
                        datedSegments++;
                    }
                    collectFollowSegment(context, sheetName, rowNumber, segment);
                }
                if (datedSegments > 0)
                {
                    context.rowsWithLastFollowTime++;
                    context.followSegmentsWithDate += datedSegments;
                }
            }
            if (dateResult.uncertainMonthDayCount > 0)
            {
                context.rowsWithUncertainFollowDate++;
                addIssue(context, sheetName, rowNumber, "客情", "warning", "MONTH_DAY_WITHOUT_YEAR",
                        "客情中存在无年份月日，无法确定年份时不能写入最近跟进时间", safeSummary("客情", situation));
            }
            if (dateResult.inheritedMonthDayCount > 0)
            {
                addIssue(context, sheetName, rowNumber, "客情", "info", "INHERITED_YEAR_MONTH_DAY",
                        "客情中部分月日已按前文年份继承，仅用于preview候选，commit会保留客情正文用于追踪", safeSummary("客情", situation));
            }
        }
    }

    private void detectNumericIssues(String sheetName, int rowNumber, RowView rowView, ParseContext context)
    {
        for (String field : NUMERIC_RISK_FIELDS)
        {
            String value = rowView.get(field);
            if (StringUtils.isEmpty(value))
            {
                continue;
            }
            boolean hasNumber = NUMBER_PATTERN.matcher(value).find();
            if (COMPLEX_NUMERIC_PATTERN.matcher(value).find())
            {
                addIssue(context, sheetName, rowNumber, field, "info", "COMPLEX_NUMERIC_TEXT",
                        "字段含单位/区间/近似/楼层等语义，将按兼容规则解析为数值，不再单独保留原文", safeSummary(field, value));
            }
            if (!hasNumber && !isCommonEmptyText(value))
            {
                addIssue(context, sheetName, rowNumber, field, "warning", "NO_ARABIC_NUMBER",
                        "字段不含阿拉伯数字，需判断是中文数字、空间诉求还是错填", safeSummary(field, value));
            }
            if ("需求面积/㎡".equals(field) && looksLikeSpaceNeed(value))
            {
                addIssue(context, sheetName, rowNumber, field, "warning", "SPACE_NEED_NOT_AREA",
                        "需求面积字段含楼层/整栋/幢数诉求，不能硬转面积", safeSummary(field, value));
            }
            if ("租金/元".equals(field) && looksLikeRentMixed(value))
            {
                addIssue(context, sheetName, rowNumber, field, "warning", "MIXED_RENT_UNIT",
                        "租金字段含年租/单价/总租期或疑似面积，后续要区分口径", safeSummary(field, value));
            }
        }
    }

    private void detectTextLengthIssues(String sheetName, int rowNumber, RowView rowView, ParseContext context)
    {
        String situation = rowView.get("客情");
        if (StringUtils.isNotEmpty(situation) && situation.length() > 1000)
        {
            addIssue(context, sheetName, rowNumber, "客情", "info", "LONG_CUSTOMER_SITUATION",
                    "客情文本超过1000字符，后续只能入text并按段拆分", safeSummary("客情", situation));
        }
    }

    private void calculateRoughMatch(ParseContext context)
    {
        Map<String, Integer> masterNameCount = new HashMap<>();
        Map<String, Integer> masterPhoneCount = new HashMap<>();
        Set<String> exactKeys = new HashSet<>();
        for (CustomerKey key : context.masterKeys)
        {
            if (StringUtils.isNotEmpty(key.name))
            {
                increment(masterNameCount, key.name);
            }
            if (StringUtils.isNotEmpty(key.phoneKey))
            {
                increment(masterPhoneCount, key.phoneKey);
            }
            exactKeys.add(key.name + "|" + key.phoneKey);
        }

        int matched = 0;
        int unmatched = 0;
        int ambiguous = 0;
        for (CustomerKey key : context.personKeys)
        {
            boolean exact = exactKeys.contains(key.name + "|" + key.phoneKey)
                    && (StringUtils.isNotEmpty(key.name) || StringUtils.isNotEmpty(key.phoneKey));
            boolean phoneUnique = StringUtils.isNotEmpty(key.phoneKey) && Integer.valueOf(1).equals(masterPhoneCount.get(key.phoneKey));
            boolean nameUnique = StringUtils.isNotEmpty(key.name) && Integer.valueOf(1).equals(masterNameCount.get(key.name));
            if (exact || phoneUnique || nameUnique)
            {
                matched++;
            }
            else
            {
                unmatched++;
            }
            boolean phoneAmbiguous = StringUtils.isNotEmpty(key.phoneKey) && masterPhoneCount.getOrDefault(key.phoneKey, 0) > 1;
            boolean nameAmbiguous = StringUtils.isNotEmpty(key.name) && masterNameCount.getOrDefault(key.name, 0) > 1;
            if (phoneAmbiguous || nameAmbiguous)
            {
                ambiguous++;
            }
        }
        context.preview.setRoughMatchedPersonRows(matched);
        context.preview.setRoughUnmatchedPersonRows(unmatched);
        context.preview.setRoughAmbiguousPersonRows(ambiguous);
    }

    private void calculateMergePreview(ParseContext context)
    {
        MasterIndex index = buildMasterIndex(context.masterLedgerRows);
        for (LedgerRow personRow : context.personLedgerRows)
        {
            MatchResult matchResult = matchPersonRow(personRow, index);
            if (matchResult.status == MatchStatus.MATCHED)
            {
                context.mergeMatchedPersonRows++;
                increment(context.matchStrategies, matchResult.strategy);
                compareMergeFields(context, matchResult.masterRow, personRow);
            }
            else if (matchResult.status == MatchStatus.AMBIGUOUS)
            {
                context.mergeAmbiguousPersonRows++;
                addIssue(context, personRow.sourceSheet, personRow.rowNumber, "企业名称/联系电话", "warning",
                        "AMBIGUOUS_CUSTOMER_MATCH", "人员分表行命中多个总表客户，后续不能自动合并", keySummary(personRow));
            }
            else
            {
                context.mergeUnmatchedPersonRows++;
                addIssue(context, personRow.sourceSheet, personRow.rowNumber, "企业名称/联系电话", "warning",
                        "UNMATCHED_PERSON_ROW", "人员分表行未能匹配总表客户，后续需人工确认是否新增或合并", keySummary(personRow));
            }
        }
    }

    private MasterIndex buildMasterIndex(List<LedgerRow> masterRows)
    {
        MasterIndex index = new MasterIndex();
        for (LedgerRow row : masterRows)
        {
            if (StringUtils.isNotEmpty(row.name))
            {
                addIndex(index.nameIndex, row.name, row);
            }
            for (String phone : row.phones)
            {
                addIndex(index.phoneIndex, phone, row);
                if (StringUtils.isNotEmpty(row.name))
                {
                    addIndex(index.namePhoneIndex, row.name + "|" + phone, row);
                }
            }
            if (StringUtils.isNotEmpty(row.name) && StringUtils.isNotEmpty(row.contactPerson))
            {
                addIndex(index.nameContactIndex, row.name + "|" + row.contactPerson, row);
                if (StringUtils.isNotEmpty(row.ownerName))
                {
                    addIndex(index.nameContactOwnerIndex, row.name + "|" + row.contactPerson + "|" + row.ownerName, row);
                }
            }
        }
        return index;
    }

    private MatchResult matchPersonRow(LedgerRow personRow, MasterIndex index)
    {
        Set<LedgerRow> ambiguousCandidates = new LinkedHashSet<>();

        Set<LedgerRow> namePhoneCandidates = new LinkedHashSet<>();
        if (StringUtils.isNotEmpty(personRow.name))
        {
            for (String phone : personRow.phones)
            {
                namePhoneCandidates.addAll(index.namePhoneIndex.getOrDefault(personRow.name + "|" + phone, new ArrayList<>()));
            }
        }
        namePhoneCandidates = ownerCompatibleRows(personRow, namePhoneCandidates);
        MatchResult result = uniqueMatch(namePhoneCandidates, "NAME_PHONE");
        if (result != null)
        {
            return result;
        }
        ambiguousCandidates.addAll(namePhoneCandidates);

        Set<LedgerRow> phoneCandidates = new LinkedHashSet<>();
        for (String phone : personRow.phones)
        {
            phoneCandidates.addAll(index.phoneIndex.getOrDefault(phone, new ArrayList<>()));
        }
        phoneCandidates = ownerCompatibleRows(personRow, phoneCandidates);
        result = uniqueMatch(phoneCandidates, "PHONE_UNIQUE");
        if (result != null)
        {
            return result;
        }
        ambiguousCandidates.addAll(phoneCandidates);

        if (StringUtils.isNotEmpty(personRow.name) && StringUtils.isNotEmpty(personRow.contactPerson))
        {
            Set<LedgerRow> nameContactCandidates = ownerCompatibleRows(personRow,
                    index.nameContactIndex.getOrDefault(personRow.name + "|" + personRow.contactPerson, new ArrayList<>()));
            result = uniqueMatch(nameContactCandidates, "NAME_CONTACT");
            if (result != null)
            {
                return result;
            }
            ambiguousCandidates.addAll(nameContactCandidates);

            if (StringUtils.isNotEmpty(personRow.ownerName))
            {
                Set<LedgerRow> nameContactOwnerCandidates = ownerCompatibleRows(personRow, index.nameContactOwnerIndex.getOrDefault(
                        personRow.name + "|" + personRow.contactPerson + "|" + personRow.ownerName, new ArrayList<>()));
                result = uniqueMatch(nameContactOwnerCandidates, "NAME_CONTACT_OWNER");
                if (result != null)
                {
                    return result;
                }
                ambiguousCandidates.addAll(nameContactOwnerCandidates);
            }
        }

        if (ambiguousCandidates.size() > 1)
        {
            return new MatchResult(MatchStatus.AMBIGUOUS, null, null);
        }
        return new MatchResult(MatchStatus.UNMATCHED, null, null);
    }

    private Set<LedgerRow> ownerCompatibleRows(LedgerRow incomingRow, Iterable<LedgerRow> candidates)
    {
        Set<LedgerRow> result = new LinkedHashSet<>();
        for (LedgerRow candidate : candidates)
        {
            if (sameOwnerBoundary(incomingRow, candidate))
            {
                result.add(candidate);
            }
        }
        return result;
    }

    private boolean sameOwnerBoundary(LedgerRow incomingRow, LedgerRow candidate)
    {
        if (StringUtils.isNotEmpty(incomingRow.ownerName) && StringUtils.isNotEmpty(candidate.ownerName))
        {
            return incomingRow.ownerName.equals(candidate.ownerName);
        }
        return true;
    }

    private MatchResult uniqueMatch(Iterable<LedgerRow> candidates, String strategy)
    {
        Set<LedgerRow> unique = new LinkedHashSet<>();
        for (LedgerRow row : candidates)
        {
            unique.add(row);
        }
        if (unique.size() == 1)
        {
            return new MatchResult(MatchStatus.MATCHED, unique.iterator().next(), strategy);
        }
        return null;
    }

    private void compareMergeFields(ParseContext context, LedgerRow masterRow, LedgerRow personRow)
    {
        for (String field : MERGE_FIELDS)
        {
            String masterValue = masterRow.get(field);
            String personValue = personRow.get(field);
            boolean masterBlank = StringUtils.isEmpty(masterValue);
            boolean personBlank = StringUtils.isEmpty(personValue);
            if (masterBlank && personBlank)
            {
                continue;
            }
            if (masterBlank)
            {
                context.fillableFieldCount++;
                increment(context.fillableFields, field);
                continue;
            }
            if (personBlank)
            {
                continue;
            }
            if (sameMergeValue(field, masterValue, personValue))
            {
                context.sameFieldCount++;
                increment(context.sameFields, field);
                continue;
            }
            context.conflictFieldCount++;
            increment(context.conflictFields, field);
            addIssue(context, personRow.sourceSheet, personRow.rowNumber, field, "warning",
                    "MERGE_FIELD_CONFLICT", conflictMessage(field), conflictSummary(field, masterValue, personValue));
        }
    }

    private String conflictMessage(String field)
    {
        if ("状态".equals(field))
        {
            return "总表和人员分表状态不同，只能保留到访、非到访、交付、签约四态，不能静默转换或覆盖";
        }
        if ("客户分类".equals(field) || "行业代码/类别".equals(field) || "主营产品".equals(field))
        {
            return "总表和人员分表字段不同，人员分表可作为优先建议，但需要可追踪确认，不能静默覆盖";
        }
        if ("意向".equals(field))
        {
            return "总表和人员分表意向不同，意向与客户分类必须分开处理，不能用A/B/C/D替代";
        }
        return "总表和人员分表字段不同，后续导入需选择保留总表、使用人员表或人工处理";
    }

    private boolean sameMergeValue(String field, String left, String right)
    {
        if ("联系电话".equals(field))
        {
            Set<String> leftPhones = extractPhones(left);
            Set<String> rightPhones = extractPhones(right);
            return !leftPhones.isEmpty() && leftPhones.equals(rightPhones);
        }
        return normalizeMergeValue(field, left).equals(normalizeMergeValue(field, right));
    }

    private String normalizeMergeValue(String field, String value)
    {
        if (value == null)
        {
            return "";
        }
        String normalized = value.replace("　", " ").replaceAll("\\s+", "").trim();
        if ("客户分类".equals(field) && CATEGORY_PATTERN.matcher(normalized).matches())
        {
            return normalized.substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return normalized;
    }

    private void addIndex(Map<String, List<LedgerRow>> index, String key, LedgerRow row)
    {
        index.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
    }

    private void finishPreview(ParseContext context)
    {
        String token = UUID.randomUUID().toString();
        CustomerLedgerImportPreview preview = context.preview;
        preview.setToken(token);
        preview.setSourceSheetCount(context.sourceSheetCount);
        preview.setSkippedSheetCount(context.skippedSheetCount);
        preview.setMasterRows(context.masterRows);
        preview.setPersonRows(context.personRows);
        preview.setValidCustomerRows(context.validCustomerRows);
        preview.setSkippedInstructionRows(context.skippedInstructionRows);
        preview.setBlankKeyRows(context.blankKeyRows);
        preview.setMergeMatchedPersonRows(context.mergeMatchedPersonRows);
        preview.setMergeUnmatchedPersonRows(context.mergeUnmatchedPersonRows);
        preview.setMergeAmbiguousPersonRows(context.mergeAmbiguousPersonRows);
        preview.setFillableFieldCount(context.fillableFieldCount);
        preview.setSameFieldCount(context.sameFieldCount);
        preview.setConflictFieldCount(context.conflictFieldCount);
        preview.setEstimatedFollowRecords(context.estimatedFollowRecords);
        preview.setEstimatedVisitRecords(context.estimatedVisitRecords);
        preview.setEstimatedPhoneFollowRecords(context.estimatedPhoneFollowRecords);
        preview.setEstimatedSituationVisitRecords(context.estimatedSituationVisitRecords);
        preview.setEstimatedOtherFollowRecords(context.estimatedOtherFollowRecords);
        preview.setFollowSegmentsWithDate(context.followSegmentsWithDate);
        preview.setRowsWithLastFollowTime(context.rowsWithLastFollowTime);
        preview.setRowsWithUncertainFollowDate(context.rowsWithUncertainFollowDate);
        preview.setUniqueFollowSegmentCount(context.uniqueFollowSegmentCount);
        preview.setDuplicateFollowSegmentCount(context.duplicateFollowSegmentCount);
        preview.setLatestFollowDate(context.latestFollowDate == null ? null : context.latestFollowDate.toString());
        preview.setWarningCount(context.warningCount);
        preview.setErrorCount(context.errorCount);
        preview.setIssuesTruncated(context.issuesTruncated);
        preview.setFieldCoverage(context.fieldCoverage);
        preview.setFillableFields(context.fillableFields);
        preview.setSameFields(context.sameFields);
        preview.setConflictFields(context.conflictFields);
        preview.setMatchStrategies(context.matchStrategies);
        preview.setDomains(limitDomains(context.domains, 20));

        preview.getSummary().put("token", token);
        preview.getSummary().put("fileName", preview.getFileName());
        preview.getSummary().put("sourceSheetCount", preview.getSourceSheetCount());
        preview.getSummary().put("masterRows", preview.getMasterRows());
        preview.getSummary().put("personRows", preview.getPersonRows());
        preview.getSummary().put("validCustomerRows", preview.getValidCustomerRows());
        preview.getSummary().put("skippedInstructionRows", preview.getSkippedInstructionRows());
        preview.getSummary().put("blankKeyRows", preview.getBlankKeyRows());
        preview.getSummary().put("roughMatchedPersonRows", preview.getRoughMatchedPersonRows());
        preview.getSummary().put("roughUnmatchedPersonRows", preview.getRoughUnmatchedPersonRows());
        preview.getSummary().put("roughAmbiguousPersonRows", preview.getRoughAmbiguousPersonRows());
        preview.getSummary().put("mergeMatchedPersonRows", preview.getMergeMatchedPersonRows());
        preview.getSummary().put("mergeUnmatchedPersonRows", preview.getMergeUnmatchedPersonRows());
        preview.getSummary().put("mergeAmbiguousPersonRows", preview.getMergeAmbiguousPersonRows());
        preview.getSummary().put("fillableFieldCount", preview.getFillableFieldCount());
        preview.getSummary().put("sameFieldCount", preview.getSameFieldCount());
        preview.getSummary().put("conflictFieldCount", preview.getConflictFieldCount());
        preview.getSummary().put("matchStrategies", preview.getMatchStrategies());
        preview.getSummary().put("estimatedFollowRecords", preview.getEstimatedFollowRecords());
        preview.getSummary().put("estimatedVisitRecords", preview.getEstimatedVisitRecords());
        preview.getSummary().put("estimatedPhoneFollowRecords", preview.getEstimatedPhoneFollowRecords());
        preview.getSummary().put("estimatedSituationVisitRecords", preview.getEstimatedSituationVisitRecords());
        preview.getSummary().put("estimatedOtherFollowRecords", preview.getEstimatedOtherFollowRecords());
        preview.getSummary().put("followSegmentsWithDate", preview.getFollowSegmentsWithDate());
        preview.getSummary().put("rowsWithLastFollowTime", preview.getRowsWithLastFollowTime());
        preview.getSummary().put("rowsWithUncertainFollowDate", preview.getRowsWithUncertainFollowDate());
        preview.getSummary().put("uniqueFollowSegmentCount", preview.getUniqueFollowSegmentCount());
        preview.getSummary().put("duplicateFollowSegmentCount", preview.getDuplicateFollowSegmentCount());
        preview.getSummary().put("latestFollowDate", preview.getLatestFollowDate());
        preview.getSummary().put("warningCount", preview.getWarningCount());
        preview.getSummary().put("errorCount", preview.getErrorCount());
        preview.getSummary().put("issuesTruncated", preview.getIssuesTruncated());
        preview.getSummary().put("privacy", "preview仅返回统计和脱敏问题摘要，不返回客户明细");
    }

    private Map<String, Map<String, Integer>> limitDomains(Map<String, Map<String, Integer>> domains, int limit)
    {
        Map<String, Map<String, Integer>> result = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Integer>> entry : domains.entrySet())
        {
            Map<String, Integer> limited = new LinkedHashMap<>();
            int count = 0;
            for (Map.Entry<String, Integer> value : entry.getValue().entrySet())
            {
                if (count++ >= limit)
                {
                    break;
                }
                limited.put(value.getKey(), value.getValue());
            }
            result.put(entry.getKey(), limited);
        }
        return result;
    }

    private void addIssue(ParseContext context, String sheetName, Integer rowNumber, String fieldName, String level,
                          String issueType, String message, String valueSummary)
    {
        if ("warning".equals(level))
        {
            context.warningCount++;
        }
        else if ("error".equals(level))
        {
            context.errorCount++;
        }
        if (context.preview.getIssues().size() >= ISSUE_LIMIT)
        {
            context.issuesTruncated = true;
            return;
        }
        context.preview.getIssues().add(new CustomerLedgerImportPreviewIssue(sheetName, rowNumber, fieldName, level, issueType, message, valueSummary));
    }

    private CustomerKey keyOf(RowView rowView)
    {
        return keyOf(rowView.values());
    }

    private CustomerKey keyOf(Map<String, String> values)
    {
        String name = normalizeKey(values.get("企业名称"));
        Set<String> phones = extractPhones(values.get("联系电话"));
        StringBuilder phoneKey = new StringBuilder();
        for (String phone : phones)
        {
            if (phoneKey.length() > 0)
            {
                phoneKey.append("|");
            }
            phoneKey.append(phone);
        }
        return new CustomerKey(name, phoneKey.toString());
    }

    private String normalizeKey(String value)
    {
        if (value == null)
        {
            return "";
        }
        return value.replaceAll("\\s+", "").trim();
    }

    private Set<String> extractPhones(String value)
    {
        Set<String> result = new java.util.TreeSet<>();
        if (StringUtils.isEmpty(value))
        {
            return result;
        }
        Matcher matcher = PHONE_PATTERN.matcher(value);
        while (matcher.find())
        {
            String phone = matcher.group().replaceAll("\\D", "");
            if (StringUtils.isNotEmpty(phone))
            {
                result.add(phone);
            }
        }
        return result;
    }

    private DateParseResult parseDateTokens(String value, boolean inheritMonthDayYear)
    {
        DateParseResult result = new DateParseResult();
        if (StringUtils.isEmpty(value))
        {
            return result;
        }
        Matcher matcher = DATE_TOKEN_PATTERN.matcher(value);
        Integer currentYear = null;
        while (matcher.find())
        {
            ParsedDateToken token = null;
            if (matcher.group(1) != null)
            {
                int year = normalizeYear(parseInt(matcher.group(1)));
                int month = parseInt(matcher.group(2));
                int day = parseInt(matcher.group(3));
                token = buildDateToken(value, matcher.start(), matcher.end(), year, month, day, false);
                if (token != null)
                {
                    currentYear = year;
                }
                if (matcher.group(1).length() == 2)
                {
                    result.usedTwoDigitYear = true;
                }
                if (matcher.group().contains(".."))
                {
                    result.looseDate = true;
                }
            }
            else if (inheritMonthDayYear && currentYear != null)
            {
                int month = parseInt(matcher.group(4));
                int day = parseInt(matcher.group(5));
                token = buildDateToken(value, matcher.start(), matcher.end(), currentYear, month, day, true);
                if (token != null)
                {
                    result.inheritedMonthDayCount++;
                }
            }
            else
            {
                result.uncertainMonthDayCount++;
                result.unresolvedTokens.add(new ParsedDateToken(null, matcher.start(), matcher.end(), matcher.group(), false));
            }

            if (token != null)
            {
                result.tokens.add(token);
            }
            else if (matcher.group(1) != null)
            {
                result.invalidDateCount++;
            }
        }
        return result;
    }

    private ParsedDateToken buildDateToken(String source, int start, int end, int year, int month, int day, boolean inheritedYear)
    {
        try
        {
            LocalDate date = LocalDate.of(year, month, day);
            return new ParsedDateToken(date, start, end, source.substring(start, end), inheritedYear);
        }
        catch (DateTimeException e)
        {
            return null;
        }
    }

    private int normalizeYear(int year)
    {
        return year < 100 ? 2000 + year : year;
    }

    private int parseInt(String value)
    {
        return Integer.parseInt(value);
    }

    private List<FollowSegment> splitFollowSegments(String situation, DateParseResult dateResult)
    {
        List<FollowSegment> segments = new ArrayList<>();
        if (StringUtils.isEmpty(situation))
        {
            return segments;
        }
        List<ParsedDateToken> segmentTokens = new ArrayList<>();
        if (dateResult != null)
        {
            segmentTokens.addAll(dateResult.tokens);
            segmentTokens.addAll(dateResult.unresolvedTokens);
        }
        segmentTokens.sort((left, right) -> Integer.compare(left.start, right.start));
        if (segmentTokens.isEmpty())
        {
            String content = situation.trim();
            int followType = resolveFollowType(content);
            segments.add(new FollowSegment(null, followType, content,
                    sha256("undated|whole|" + followType + "|" + normalizeSegmentText(content))));
            return segments;
        }
        for (int i = 0; i < segmentTokens.size(); i++)
        {
            ParsedDateToken token = segmentTokens.get(i);
            int nextStart = (i + 1) < segmentTokens.size() ? segmentTokens.get(i + 1).start : situation.length();
            String content = situation.substring(token.start, nextStart).trim();
            if (StringUtils.isEmpty(content))
            {
                content = token.raw;
            }
            int followType = resolveFollowType(content);
            String dateKey = token.date == null ? "undated:" + token.raw : token.date.toString();
            segments.add(new FollowSegment(token.date, followType, content,
                    sha256(dateKey + "|" + followType + "|" + normalizeSegmentText(content))));
        }
        return segments;
    }

    private void collectFollowSegment(ParseContext context, String sheetName, int rowNumber, FollowSegment segment)
    {
        if (segment.date != null && (context.latestFollowDate == null || segment.date.isAfter(context.latestFollowDate)))
        {
            context.latestFollowDate = segment.date;
        }
        if (Integer.valueOf(0).equals(segment.followType))
        {
            context.estimatedPhoneFollowRecords++;
        }
        else if (Integer.valueOf(1).equals(segment.followType))
        {
            context.estimatedVisitRecords++;
            context.estimatedSituationVisitRecords++;
        }
        else
        {
            context.estimatedOtherFollowRecords++;
        }

        String sourceKey = sheetName + "#" + rowNumber + "#" + segment.hash;
        if (context.followSegmentSourceKeys.add(sourceKey))
        {
            context.uniqueFollowSegmentCount++;
        }
        else
        {
            context.duplicateFollowSegmentCount++;
        }
    }

    private int resolveFollowType(String content)
    {
        if (StringUtils.isEmpty(content))
        {
            return 2;
        }
        int phoneIndex = content.indexOf("电话");
        int visitIndex = firstNonNegative(content.indexOf("拜访"), content.indexOf("到访"));
        if (phoneIndex >= 0 && (visitIndex < 0 || phoneIndex < visitIndex))
        {
            return 0;
        }
        if (visitIndex >= 0)
        {
            return 1;
        }
        return 2;
    }

    private int firstNonNegative(int left, int right)
    {
        if (left < 0)
        {
            return right;
        }
        if (right < 0)
        {
            return left;
        }
        return Math.min(left, right);
    }

    private String normalizeSegmentText(String text)
    {
        return text == null ? "" : text.replaceAll("\\s+", " ").trim();
    }

    private String sha256(String text)
    {
        return sha256(text.getBytes(StandardCharsets.UTF_8));
    }

    private String sha256(byte[] bytes)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(bytes);
            StringBuilder builder = new StringBuilder();
            for (byte b : hashed)
            {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private boolean isExcelSerialDate(Cell cell)
    {
        if (cell == null || cell.getCellType() != CellType.NUMERIC)
        {
            return false;
        }
        double value = cell.getNumericCellValue();
        return value > 20000 && value < 60000 && DateUtil.isValidExcelDate(value);
    }

    private boolean isInstructionRow(RowView rowView)
    {
        String combined = rowView.combinedText();
        boolean blankKey = StringUtils.isEmpty(rowView.get("企业名称"))
                && StringUtils.isEmpty(rowView.get("联系电话"))
                && StringUtils.isEmpty(rowView.get("联系人"));
        return blankKey && (combined.contains("客户分类规则") || combined.contains("字段说明") || combined.contains("统计说明"));
    }

    private boolean isEmptyRow(Row row, DataFormatter formatter)
    {
        if (row == null)
        {
            return true;
        }
        short lastCell = row.getLastCellNum();
        if (lastCell < 0)
        {
            return true;
        }
        for (int i = 0; i < lastCell; i++)
        {
            if (StringUtils.isNotEmpty(cellText(row.getCell(i), formatter)))
            {
                return false;
            }
        }
        return true;
    }

    private boolean isKnownHeader(String header)
    {
        return Arrays.asList("序号", "状态", "到访次数", "企业名称", "联系人", "性别", "联系电话", "意向", "区域",
                "企业地址", "行业代码/类别", "主营产品", "上年产值/万", "上年税收/万", "场地性质", "租金/元",
                "面积㎡", "企业痛点", "成交抗性", "需求面积/㎡", "需求户型", "宿舍数量", "车位", "到访日期",
                "到访渠道", "客情", "客户分类", "归属人员", "拜访时间", "注册金/万", "填报时间", "备注").contains(header);
    }

    private String canonicalHeader(String value)
    {
        String header = normalizeHeader(value);
        if (StringUtils.isEmpty(header))
        {
            return "";
        }
        if (matches(header, "序号")) return "序号";
        if (matches(header, "状态", "台账状态")) return "状态";
        if (matches(header, "到访次数")) return "到访次数";
        if (matches(header, "企业名称", "客户名称", "公司名称")) return "企业名称";
        if (matches(header, "联系人", "联系人姓名")) return "联系人";
        if (matches(header, "性别")) return "性别";
        if (matches(header, "联系电话", "电话", "手机号", "手机号码")) return "联系电话";
        if (matches(header, "意向", "意向等级", "意向(意向度ABCD)", "意向(ABCD类)")) return "意向";
        if (matches(header, "区域", "所在区域")) return "区域";
        if (matches(header, "企业地址", "公司地址")) return "企业地址";
        if (matches(header, "行业代码/类别", "行业", "行业类型", "行业类别")) return "行业代码/类别";
        if (matches(header, "主营产品")) return "主营产品";
        if (matches(header, "上年产值/万", "产值/万", "产值(万)", "产值万元", "上年产值(万)", "上年产值万元")) return "上年产值/万";
        if (matches(header, "上年税收/万", "税收/万", "税收(万)", "税收万元", "上年税收(万)", "上年税收万元")) return "上年税收/万";
        if (matches(header, "场地性质")) return "场地性质";
        if (matches(header, "租金/元", "租金(元)", "租金元")) return "租金/元";
        if (matches(header, "面积平米", "面积/平米", "面积(平米)", "面积㎡")) return "面积㎡";
        if (matches(header, "企业痛点")) return "企业痛点";
        if (matches(header, "成交抗性")) return "成交抗性";
        if (matches(header, "需求面积平米", "需求面积/平米", "需求面积(平米)", "需求面积㎡")) return "需求面积/㎡";
        if (matches(header, "需求户型", "需求布局")) return "需求户型";
        if (matches(header, "宿舍数量")) return "宿舍数量";
        if (matches(header, "车位", "停车位", "停车位数")) return "车位";
        if (matches(header, "到访日期")) return "到访日期";
        if (matches(header, "到访渠道", "渠道")) return "到访渠道";
        if (matches(header, "客情", "客情概览")) return "客情";
        if (matches(header, "客户分类", "客户类别")) return "客户分类";
        if (matches(header, "归属人员", "归属人")) return "归属人员";
        if (matches(header, "拜访时间", "上次拜访时间")) return "拜访时间";
        if (matches(header, "注册金/万", "注册金(万)", "注册金万元")) return "注册金/万";
        if (matches(header, "填报时间")) return "填报时间";
        if (matches(header, "备注")) return "备注";
        return value == null ? "" : value.trim();
    }

    private String normalizeHeader(String header)
    {
        if (header == null)
        {
            return "";
        }
        return header.replace("（", "(")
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

    private boolean matches(String header, String... names)
    {
        for (String name : names)
        {
            if (header.equals(normalizeHeader(name)))
            {
                return true;
            }
        }
        return false;
    }

    private String cellText(Cell cell, DataFormatter formatter)
    {
        if (cell == null)
        {
            return "";
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell))
        {
            return new SimpleDateFormat("yyyy-MM-dd").format(cell.getDateCellValue());
        }
        return formatter.formatCellValue(cell).trim();
    }

    private boolean isCommonEmptyText(String value)
    {
        return Arrays.asList("无", "暂无", "不需要", "不用", "待定", "/", "-", "—").contains(value);
    }

    private boolean looksLikeSpaceNeed(String value)
    {
        return value.contains("整栋") || value.contains("幢") || value.contains("一层") || value.contains("二层")
                || value.contains("三层") || value.contains("楼上") || value.contains("一间") || value.matches(".*\\d+\\.\\d+\\.\\d+层.*");
    }

    private boolean looksLikeRentMixed(String value)
    {
        return value.contains("/年") || value.contains("年") || value.contains("元/㎡") || value.contains("平方")
                || value.contains("平米") || value.contains("㎡") || value.contains("楼") || value.contains("层") || value.matches(".*[wW]/年.*");
    }

    private String safeSummary(String fieldName, String value)
    {
        if (value == null)
        {
            return "";
        }
        String text = value.replace("\r", " ").replace("\n", " ").trim();
        if (fieldName != null && (fieldName.contains("企业名称") || fieldName.contains("联系人")
                || fieldName.contains("企业地址") || fieldName.contains("客情")))
        {
            return "len=" + text.length();
        }
        text = text.replaceAll("1\\d{10}", "1**********")
                .replaceAll("0\\d{2,3}[- ]?\\d{7,8}", "0***-********")
                .replaceAll("(?<!\\d)\\d{7,8}(?!\\d)", "********");
        return text.length() > 80 ? text.substring(0, 80) : text;
    }

    private String conflictSummary(String fieldName, String masterValue, String personValue)
    {
        if (!LOW_RISK_SUMMARY_FIELDS.contains(fieldName))
        {
            return "masterLen=" + lengthOf(masterValue) + "; personLen=" + lengthOf(personValue);
        }
        return "master=" + safeSummary(fieldName, masterValue) + "; person=" + safeSummary(fieldName, personValue);
    }

    private String keySummary(LedgerRow row)
    {
        return "nameLen=" + lengthOf(row.get("企业名称")) + "; phoneCount=" + row.phones.size()
                + "; contactLen=" + lengthOf(row.get("联系人")) + "; ownerLen=" + lengthOf(row.ownerName);
    }

    private int lengthOf(String value)
    {
        return value == null ? 0 : value.trim().length();
    }

    private <T> void increment(Map<T, Integer> map, T key)
    {
        map.put(key, map.getOrDefault(key, 0) + 1);
    }

    private enum OwnerResolveStatus
    {
        MATCHED,
        UNMATCHED,
        AMBIGUOUS
    }

    private static class OwnerResolveResult
    {
        private final OwnerResolveStatus status;
        private final SysUser user;

        private OwnerResolveResult(OwnerResolveStatus status, SysUser user)
        {
            this.status = status;
            this.user = user;
        }

        private static OwnerResolveResult matched(SysUser user)
        {
            return new OwnerResolveResult(OwnerResolveStatus.MATCHED, user);
        }

        private static OwnerResolveResult unmatched()
        {
            return new OwnerResolveResult(OwnerResolveStatus.UNMATCHED, null);
        }

        private static OwnerResolveResult ambiguous()
        {
            return new OwnerResolveResult(OwnerResolveStatus.AMBIGUOUS, null);
        }
    }

    private static class FollowActor
    {
        private final Long followBy;
        private final String followerSnapshot;

        private FollowActor(Long followBy, String followerSnapshot)
        {
            this.followBy = followBy;
            this.followerSnapshot = followerSnapshot;
        }
    }

    private class CustomerWriteStats
    {
        private int insertCount = 0;
        private int updateCount = 0;
        private int blockedCount = 0;
        private int noChangeCount = 0;
        private int issueCount = 0;
        private int customerSourceCount = 0;
        private final Map<LedgerRow, Long> customerIdsByRow = new LinkedHashMap<>();
    }

    private class FollowWriteStats
    {
        private int followRecordCount = 0;
        private int visitRecordCount = 0;
        private int duplicateSkippedCount = 0;
    }

    private class MergeBuildResult
    {
        private final Map<LedgerRow, Map<String, String>> mergedRows = new LinkedHashMap<>();
        private final Set<LedgerRow> skippedRows = new HashSet<>();
        private int skippedRowCount = 0;
        private int issueCount = 0;
    }

    private static class CustomerPatch
    {
        private final CustomerInfo customerInfo;
        private final int fieldCount;

        private CustomerPatch(CustomerInfo customerInfo, int fieldCount)
        {
            this.customerInfo = customerInfo;
            this.fieldCount = fieldCount;
        }
    }

    private static class ExistingCustomerMatch
    {
        private final MatchStatus status;
        private final CustomerInfo customer;
        private final String strategy;

        private ExistingCustomerMatch(MatchStatus status, CustomerInfo customer, String strategy)
        {
            this.status = status;
            this.customer = customer;
            this.strategy = strategy;
        }
    }

    private static class NumericRange
    {
        private final BigDecimal value;
        private final BigDecimal min;
        private final BigDecimal max;

        private NumericRange(BigDecimal value, BigDecimal min, BigDecimal max)
        {
            this.value = value;
            this.min = min;
            this.max = max;
        }

        private static NumericRange empty()
        {
            return new NumericRange(null, null, null);
        }

        private BigDecimal valueOrNull()
        {
            return value;
        }
    }

    private static class HeaderInfo
    {
        private int rowIndex = 0;
        private int score = -1;
        private Map<Integer, String> headersByIndex = new LinkedHashMap<>();
    }

    private static class RowView
    {
        private final Row row;
        private final Map<Integer, String> headers;
        private final DataFormatter formatter;

        private RowView(Row row, Map<Integer, String> headers, DataFormatter formatter)
        {
            this.row = row;
            this.headers = headers;
            this.formatter = formatter;
        }

        private String get(String header)
        {
            Cell cell = cell(header);
            if (cell == null)
            {
                return "";
            }
            if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell))
            {
                return new SimpleDateFormat("yyyy-MM-dd").format(cell.getDateCellValue());
            }
            return formatter.formatCellValue(cell).trim();
        }

        private Cell cell(String header)
        {
            for (Map.Entry<Integer, String> entry : headers.entrySet())
            {
                if (header.equals(entry.getValue()))
                {
                    return row.getCell(entry.getKey());
                }
            }
            return null;
        }

        private String combinedText()
        {
            StringBuilder builder = new StringBuilder();
            for (Integer col : headers.keySet())
            {
                Cell cell = row.getCell(col);
                if (cell != null)
                {
                    builder.append(formatter.formatCellValue(cell)).append(' ');
                }
            }
            return builder.toString();
        }

        private Map<String, String> values()
        {
            Map<String, String> values = new LinkedHashMap<>();
            for (String header : headers.values())
            {
                values.putIfAbsent(header, get(header));
            }
            return values;
        }
    }

    private static class CustomerKey
    {
        private final String name;
        private final String phoneKey;

        private CustomerKey(String name, String phoneKey)
        {
            this.name = name;
            this.phoneKey = phoneKey;
        }
    }

    private static class DateParseResult
    {
        private final List<ParsedDateToken> tokens = new ArrayList<>();
        private final List<ParsedDateToken> unresolvedTokens = new ArrayList<>();
        private int uncertainMonthDayCount = 0;
        private int inheritedMonthDayCount = 0;
        private int invalidDateCount = 0;
        private boolean usedTwoDigitYear = false;
        private boolean looseDate = false;
    }

    private static class ParsedDateToken
    {
        private final LocalDate date;
        private final int start;
        private final int end;
        private final String raw;
        private final boolean inheritedYear;

        private ParsedDateToken(LocalDate date, int start, int end, String raw, boolean inheritedYear)
        {
            this.date = date;
            this.start = start;
            this.end = end;
            this.raw = raw;
            this.inheritedYear = inheritedYear;
        }
    }

    private static class FollowSegment
    {
        private final LocalDate date;
        private final Integer followType;
        private final String content;
        private final String hash;

        private FollowSegment(LocalDate date, Integer followType, String content, String hash)
        {
            this.date = date;
            this.followType = followType;
            this.content = content;
            this.hash = hash;
        }
    }

    private class LedgerRow
    {
        private final String sourceSheet;
        private final int rowNumber;
        private final boolean masterRow;
        private final boolean generatedCustomerName;
        private final Map<String, String> values;
        private final String name;
        private final String contactPerson;
        private final String ownerName;
        private final Set<String> phones;

        private LedgerRow(String sourceSheet, int rowNumber, boolean masterRow, Map<String, String> values, boolean generatedCustomerName)
        {
            this.sourceSheet = sourceSheet;
            this.rowNumber = rowNumber;
            this.masterRow = masterRow;
            this.generatedCustomerName = generatedCustomerName;
            this.values = values;
            this.name = normalizeKey(values.get("企业名称"));
            this.contactPerson = normalizeKey(values.get("联系人"));
            String rawOwnerName = values.get("归属人员");
            this.ownerName = normalizeKey(StringUtils.isEmpty(rawOwnerName) && !masterRow ? sourceSheet : rawOwnerName);
            this.phones = extractPhones(values.get("联系电话"));
        }

        private String get(String field)
        {
            return values.getOrDefault(field, "");
        }
    }

    private class MasterIndex
    {
        private final Map<String, List<LedgerRow>> nameIndex = new HashMap<>();
        private final Map<String, List<LedgerRow>> phoneIndex = new HashMap<>();
        private final Map<String, List<LedgerRow>> namePhoneIndex = new HashMap<>();
        private final Map<String, List<LedgerRow>> nameContactIndex = new HashMap<>();
        private final Map<String, List<LedgerRow>> nameContactOwnerIndex = new HashMap<>();
    }

    private enum MatchStatus
    {
        MATCHED,
        AMBIGUOUS,
        UNMATCHED
    }

    private class MatchResult
    {
        private final MatchStatus status;
        private final LedgerRow masterRow;
        private final String strategy;

        private MatchResult(MatchStatus status, LedgerRow masterRow, String strategy)
        {
            this.status = status;
            this.masterRow = masterRow;
            this.strategy = strategy;
        }

    }

    private static class ParseContext
    {
        private final DataFormatter formatter = new DataFormatter(Locale.CHINA);
        private final CustomerLedgerImportPreview preview = new CustomerLedgerImportPreview();
        private final Map<String, Integer> fieldCoverage = new LinkedHashMap<>();
        private final Map<String, Integer> fillableFields = new LinkedHashMap<>();
        private final Map<String, Integer> sameFields = new LinkedHashMap<>();
        private final Map<String, Integer> conflictFields = new LinkedHashMap<>();
        private final Map<String, Integer> matchStrategies = new LinkedHashMap<>();
        private final Map<String, Map<String, Integer>> domains = new LinkedHashMap<>();
        private final List<CustomerKey> masterKeys = new ArrayList<>();
        private final List<CustomerKey> personKeys = new ArrayList<>();
        private final List<LedgerRow> masterLedgerRows = new ArrayList<>();
        private final List<LedgerRow> personLedgerRows = new ArrayList<>();
        private int sourceSheetCount = 0;
        private int skippedSheetCount = 0;
        private int masterRows = 0;
        private int personRows = 0;
        private int validCustomerRows = 0;
        private int skippedInstructionRows = 0;
        private int blankKeyRows = 0;
        private int mergeMatchedPersonRows = 0;
        private int mergeUnmatchedPersonRows = 0;
        private int mergeAmbiguousPersonRows = 0;
        private int fillableFieldCount = 0;
        private int sameFieldCount = 0;
        private int conflictFieldCount = 0;
        private int estimatedFollowRecords = 0;
        private int estimatedVisitRecords = 0;
        private int estimatedPhoneFollowRecords = 0;
        private int estimatedSituationVisitRecords = 0;
        private int estimatedOtherFollowRecords = 0;
        private int followSegmentsWithDate = 0;
        private int rowsWithLastFollowTime = 0;
        private int rowsWithUncertainFollowDate = 0;
        private int uniqueFollowSegmentCount = 0;
        private int duplicateFollowSegmentCount = 0;
        private LocalDate latestFollowDate = null;
        private final Set<String> followSegmentSourceKeys = new HashSet<>();
        private int warningCount = 0;
        private int errorCount = 0;
        private boolean issuesTruncated = false;

        private ParseContext(String fileName)
        {
            preview.setFileName(fileName);
        }
    }
}
