package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Field;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.CustomerLedgerImportBatch;
import com.ruoyi.system.domain.CustomerLedgerImportIssue;
import com.ruoyi.system.domain.CustomerLedgerImportSource;
import com.ruoyi.system.domain.dto.CustomerLedgerImportCommitRequest;
import com.ruoyi.system.domain.dto.CustomerLedgerImportCommitResult;
import com.ruoyi.system.domain.dto.CustomerLedgerImportPreview;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.CustomerLedgerImportMapper;
import com.ruoyi.system.mapper.SysUserMapper;

public class CustomerLedgerImportServiceImplTest
{
    private final CustomerLedgerImportServiceImpl service = new CustomerLedgerImportServiceImpl();

    @Test
    public void previewExcel_shouldSkipInstructionRowsAndReportComplexFields() throws Exception
    {
        byte[] workbookBytes = buildWorkbook();

        CustomerLedgerImportPreview preview = service.previewExcel(new ByteArrayInputStream(workbookBytes), "ledger.xlsx");

        assertNotNull(preview.getToken());
        assertEquals(1, preview.getSourceSheetCount());
        assertEquals(1, preview.getMasterRows());
        assertEquals(1, preview.getValidCustomerRows());
        assertEquals(1, preview.getSkippedInstructionRows());
        assertEquals(0, preview.getEstimatedVisitRecords());
        assertTrue(preview.getIssues().stream().anyMatch(issue -> "MULTI_VISIT_DATES".equals(issue.getIssueType())));
        assertTrue(preview.getIssues().stream().anyMatch(issue -> "SPACE_NEED_NOT_AREA".equals(issue.getIssueType())));
        assertTrue(preview.getIssues().stream().anyMatch(issue -> "MIXED_RENT_UNIT".equals(issue.getIssueType())));
    }

    @Test
    public void previewExcel_shouldReportMergeFillableFieldsAndConflicts() throws Exception
    {
        byte[] workbookBytes = buildMergeWorkbook();

        CustomerLedgerImportPreview preview = service.previewExcel(new ByteArrayInputStream(workbookBytes), "merge-ledger.xlsx");

        assertEquals(2, preview.getSourceSheetCount());
        assertEquals(1, preview.getMasterRows());
        assertEquals(1, preview.getPersonRows());
        assertEquals(1, preview.getMergeMatchedPersonRows());
        assertEquals(0, preview.getMergeUnmatchedPersonRows());
        assertEquals(0, preview.getMergeAmbiguousPersonRows());
        assertEquals(3, preview.getFillableFieldCount());
        assertEquals(1, preview.getConflictFieldCount());
        assertEquals(1, preview.getFillableFields().get("客户分类"));
        assertEquals(1, preview.getFillableFields().get("行业代码/类别"));
        assertEquals(1, preview.getFillableFields().get("主营产品"));
        assertEquals(1, preview.getConflictFields().get("意向"));
        assertEquals(1, preview.getMatchStrategies().get("NAME_PHONE"));
        assertTrue(preview.getIssues().stream().anyMatch(issue -> "MERGE_FIELD_CONFLICT".equals(issue.getIssueType())));
    }

    @Test
    public void previewExcel_shouldSplitCustomerSituationAndUseItForLastFollowDate() throws Exception
    {
        byte[] workbookBytes = buildFollowSplitWorkbook();

        CustomerLedgerImportPreview preview = service.previewExcel(new ByteArrayInputStream(workbookBytes), "follow-ledger.xlsx");

        assertEquals(1, preview.getEstimatedVisitRecords());
        assertEquals(4, preview.getEstimatedFollowRecords());
        assertEquals(4, preview.getFollowSegmentsWithDate());
        assertEquals(3, preview.getEstimatedPhoneFollowRecords());
        assertEquals(1, preview.getEstimatedSituationVisitRecords());
        assertEquals(1, preview.getRowsWithLastFollowTime());
        assertEquals("2024-11-14", preview.getLatestFollowDate());
        assertEquals(4, preview.getUniqueFollowSegmentCount());
        assertEquals(0, preview.getDuplicateFollowSegmentCount());
        assertTrue(preview.getIssues().stream().anyMatch(issue -> "MULTI_VISIT_DATES".equals(issue.getIssueType())));
        assertTrue(preview.getIssues().stream().anyMatch(issue -> "TWO_DIGIT_YEAR".equals(issue.getIssueType())));
    }

    @Test
    public void commitPreview_shouldPersistAuditBatchAndIssuesOnlyOnce() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper mapper = new FakeCustomerLedgerImportMapper();
        injectMapper(localService, mapper);
        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildWorkbook()), "ledger.xlsx");

        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(true);
        request.setRemark("audit test");

        CustomerLedgerImportCommitResult result = localService.commitPreview(request, 1L, "admin");
        CustomerLedgerImportCommitResult secondResult = localService.commitPreview(request, 1L, "admin");

        assertNotNull(result.getBatchId());
        assertEquals(result.getBatchId(), secondResult.getBatchId());
        assertEquals("audit_only", result.getStatus());
        assertEquals(false, result.getCustomerWriteEnabled());
        assertEquals(preview.getIssues().size(), result.getIssueCount());
        assertEquals(1, mapper.batches.size());
        assertEquals(preview.getIssues().size(), mapper.issues.size());
        assertEquals(preview.getToken(), mapper.batches.get(0).getPreviewToken());
        assertNotNull(mapper.batches.get(0).getFileHash());
        assertEquals(0, mapper.batches.get(0).getInsertCount());
        assertEquals(0, mapper.batches.get(0).getUpdateCount());
    }

    @Test
    public void commitPreview_shouldUpgradeAuditBatchToFormalWriteWithSameToken() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.emptyList());
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(288L);
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildWorkbook()), "ledger.xlsx");
        CustomerLedgerImportCommitRequest auditRequest = new CustomerLedgerImportCommitRequest();
        auditRequest.setToken(preview.getToken());
        auditRequest.setAuditOnly(true);
        CustomerLedgerImportCommitResult auditResult = localService.commitPreview(auditRequest, 1L, "admin");

        CustomerLedgerImportCommitRequest formalRequest = new CustomerLedgerImportCommitRequest();
        formalRequest.setToken(preview.getToken());
        formalRequest.setAuditOnly(false);
        CustomerLedgerImportCommitResult formalResult = localService.commitPreview(formalRequest, 1L, "admin");

        assertEquals("audit_only", auditResult.getStatus());
        assertEquals("committed", formalResult.getStatus());
        assertEquals(true, formalResult.getCustomerWriteEnabled());
        assertEquals(1, formalResult.getInsertCount());
        assertEquals(1, ledgerMapper.batches.size());
        assertEquals("committed", ledgerMapper.batches.get(0).getStatus());
        assertEquals("测试企业", insertCaptor.getValue().getCustomerName());
    }

    @Test
    public void commitPreview_shouldInsertCustomerSkeletonWhenAuditOnlyFalse() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.emptyList());
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(100L);
            return 1;
        });
        ArgumentCaptor<CustomerFollowRecord> followCaptor = ArgumentCaptor.forClass(CustomerFollowRecord.class);
        when(followRecordMapper.insertCustomerFollowRecord(followCaptor.capture())).thenAnswer(invocation -> {
            CustomerFollowRecord record = invocation.getArgument(0);
            record.setId((long) followCaptor.getAllValues().size());
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildWorkbook()), "ledger.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);

        CustomerLedgerImportCommitResult result = localService.commitPreview(request, 1L, "admin");
        CustomerInfo inserted = insertCaptor.getValue();

        assertEquals("committed", result.getStatus());
        assertEquals(true, result.getCustomerWriteEnabled());
        assertEquals(1, result.getInsertCount());
        assertEquals(0, result.getUpdateCount());
        assertEquals("测试企业", inserted.getCustomerName());
        assertEquals("到访", inserted.getVisitStatus());
        assertEquals("高", inserted.getIntention());
        assertEquals("A", inserted.getCustomerCategory());
        assertEquals(2, inserted.getVisitCount());
        assertEquals("2026-01-30", new SimpleDateFormat("yyyy-MM-dd").format(inserted.getVisitDate()));
        assertEquals("2024-11-14", new SimpleDateFormat("yyyy-MM-dd").format(inserted.getLastFollowTime()));
        assertNull(inserted.getRentRaw());
        assertNull(inserted.getRentPeriod());
        assertNull(inserted.getRentUnitType());
        assertNotNull(inserted.getRequiredSpaceNote());
        assertNull(inserted.getRequiredArea());
        assertEquals(1, followCaptor.getAllValues().size());
        assertEquals(1, followCaptor.getAllValues().stream().filter(record -> Integer.valueOf(0).equals(record.getFollowType())).count());
        assertEquals(0, followCaptor.getAllValues().stream().filter(record -> Integer.valueOf(1).equals(record.getFollowType())).count());
        assertEquals(2, ledgerMapper.sources.size());
        assertEquals(1, ledgerMapper.batches.get(0).getFollowRecordCount());
        assertEquals(0, ledgerMapper.batches.get(0).getVisitRecordCount());
    }

    @Test
    public void commitPreview_shouldUseTemporaryCustomerNameWhenCompanyNameMissing() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.emptyList());
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(101L);
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildMissingNameWorkbook()), "missing-name.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);

        CustomerLedgerImportCommitResult result = localService.commitPreview(request, 1L, "admin");

        assertEquals("committed", result.getStatus());
        assertEquals(1, result.getInsertCount());
        assertEquals("待补充113", insertCaptor.getValue().getCustomerName());
        assertTrue(preview.getIssues().stream().anyMatch(issue -> "TEMP_CUSTOMER_NAME_ASSIGNED".equals(issue.getIssueType())));
    }

    @Test
    public void commitPreview_shouldUseLedgerOwnerAsSalesAgentWhenMatched() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        SysUserMapper sysUserMapper = mock(SysUserMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);
        injectSysUserMapper(localService, sysUserMapper);
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.emptyList());
        when(sysUserMapper.selectUserByUserName("招商甲")).thenReturn(null);
        when(sysUserMapper.countUserByRealName("招商甲")).thenReturn(1);
        when(sysUserMapper.selectUserIdByRealName("招商甲")).thenReturn(66L);
        SysUser owner = new SysUser();
        owner.setUserId(66L);
        owner.setUserName("salesA");
        owner.setRealName("招商甲");
        when(sysUserMapper.selectUserById(66L)).thenReturn(owner);
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(102L);
            return 1;
        });
        ArgumentCaptor<CustomerFollowRecord> followCaptor = ArgumentCaptor.forClass(CustomerFollowRecord.class);
        when(followRecordMapper.insertCustomerFollowRecord(followCaptor.capture())).thenAnswer(invocation -> {
            CustomerFollowRecord record = invocation.getArgument(0);
            record.setId(1020L);
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildOwnerWorkbook()), "owner.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);

        localService.commitPreview(request, 1L, "admin");
        CustomerInfo inserted = insertCaptor.getValue();

        assertEquals(66L, inserted.getOwnerId());
        assertEquals("招商甲", inserted.getOwnerName());
        assertEquals("salesA", inserted.getCreateBy());
        assertEquals(66L, followCaptor.getValue().getFollowBy());
        assertEquals("招商甲", followCaptor.getValue().getFollowerSnapshot());
    }

    @Test
    public void commitPreview_shouldNotMergeRowsWhenLedgerOwnerDiffers() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);

        List<CustomerInfo> insertedCustomers = new ArrayList<>();
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenAnswer(invocation -> new ArrayList<>(insertedCustomers));
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(200L + insertedCustomers.size() + 1);
            insertedCustomers.add(customer);
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(
                new ByteArrayInputStream(buildDuplicateOwnerBoundaryWorkbook("招商甲", "招商乙")), "owner-boundary.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);

        CustomerLedgerImportCommitResult result = localService.commitPreview(request, 1L, "admin");

        assertEquals(2, result.getInsertCount());
        assertEquals(0, result.getUpdateCount());
        assertEquals(2, insertCaptor.getAllValues().size());
        assertEquals("招商甲", insertCaptor.getAllValues().get(0).getOwnerName());
        assertEquals("招商乙", insertCaptor.getAllValues().get(1).getOwnerName());
    }

    @Test
    public void commitPreview_shouldMergeRowsWhenLedgerOwnerIsSame() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);

        List<CustomerInfo> insertedCustomers = new ArrayList<>();
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenAnswer(invocation -> new ArrayList<>(insertedCustomers));
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(300L + insertedCustomers.size() + 1);
            insertedCustomers.add(customer);
            return 1;
        });
        ArgumentCaptor<CustomerFollowRecord> followCaptor = ArgumentCaptor.forClass(CustomerFollowRecord.class);
        when(followRecordMapper.insertCustomerFollowRecord(followCaptor.capture())).thenAnswer(invocation -> {
            CustomerFollowRecord record = invocation.getArgument(0);
            record.setId((long) followCaptor.getAllValues().size());
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(
                new ByteArrayInputStream(buildDuplicateOwnerBoundaryWorkbook("招商甲", "招商甲")), "owner-same.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);

        CustomerLedgerImportCommitResult result = localService.commitPreview(request, 1L, "admin");

        assertEquals(1, result.getInsertCount());
        assertEquals(1, result.getUpdateCount());
        assertEquals(1, insertCaptor.getAllValues().size());
        assertEquals(2, followCaptor.getAllValues().size());
        assertTrue(followCaptor.getAllValues().stream().allMatch(record -> Long.valueOf(301L).equals(record.getCustomerId())));
    }

    @Test
    public void commitPreview_shouldIncrementallyUpdateExistingCustomerWhenOnlyPersonSheetImported() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);

        CustomerInfo existing = new CustomerInfo();
        existing.setId(188L);
        existing.setCustomerName("员工分表增量企业");
        existing.setContactPhone("13800138000");
        existing.setOwnerName("员工A");
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.singletonList(existing));
        ArgumentCaptor<CustomerInfo> updateCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.updateCustomerInfo(updateCaptor.capture())).thenReturn(1);
        ArgumentCaptor<CustomerFollowRecord> followCaptor = ArgumentCaptor.forClass(CustomerFollowRecord.class);
        when(followRecordMapper.insertCustomerFollowRecord(followCaptor.capture())).thenAnswer(invocation -> {
            CustomerFollowRecord record = invocation.getArgument(0);
            record.setId(1880L);
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildPersonOnlyWorkbook()), "person-only.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);

        CustomerLedgerImportCommitResult result = localService.commitPreview(request, 1L, "admin");
        CustomerInfo patch = updateCaptor.getValue();

        assertEquals(0, preview.getMasterRows());
        assertEquals(1, preview.getPersonRows());
        assertEquals("committed", result.getStatus());
        assertEquals(0, result.getInsertCount());
        assertEquals(1, result.getUpdateCount());
        assertEquals(188L, patch.getId());
        assertEquals("A", patch.getCustomerCategory());
        assertEquals("2024/1/2 电话：员工A新客情", patch.getCustomerSituation());
        assertEquals(1, followCaptor.getAllValues().size());
        assertEquals(188L, followCaptor.getValue().getCustomerId());
        assertEquals("2024/1/2 电话：员工A新客情", followCaptor.getValue().getCustomerSituation());
        assertEquals(2, ledgerMapper.sources.size());
    }

    @Test
    public void commitPreview_shouldPreserveMonthDayOnlySituationWithoutFollowTime() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.emptyList());
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(103L);
            return 1;
        });
        ArgumentCaptor<CustomerFollowRecord> followCaptor = ArgumentCaptor.forClass(CustomerFollowRecord.class);
        when(followRecordMapper.insertCustomerFollowRecord(followCaptor.capture())).thenAnswer(invocation -> {
            CustomerFollowRecord record = invocation.getArgument(0);
            record.setId(1L);
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildMonthDayOnlySituationWorkbook()), "month-day.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);

        localService.commitPreview(request, 1L, "admin");
        CustomerFollowRecord followRecord = followCaptor.getValue();

        assertNull(insertCaptor.getValue().getLastFollowTime());
        assertNull(followRecord.getFollowTime());
        assertNull(followRecord.getExtractedDate());
        assertTrue(followRecord.getCustomerSituation().contains("8/11到访"));
        assertEquals(1, ledgerMapper.batches.get(0).getFollowRecordCount());
    }

    @Test
    public void commitPreview_shouldUpdateExistingCustomerFieldsWhenIncomingValuesDiffer() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);

        CustomerInfo existing = new CustomerInfo();
        existing.setId(88L);
        existing.setCustomerName("融合测试企业");
        existing.setContactPhone("13800138000");
        existing.setIntention("一般");
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.singletonList(existing));
        ArgumentCaptor<CustomerInfo> updateCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.updateCustomerInfo(updateCaptor.capture())).thenReturn(1);

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildMergeWorkbook()), "merge-ledger.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);

        CustomerLedgerImportCommitResult result = localService.commitPreview(request, 1L, "admin");
        CustomerInfo patch = updateCaptor.getValue();

        assertEquals("committed", result.getStatus());
        assertEquals(0, result.getInsertCount());
        assertEquals(1, result.getUpdateCount());
        assertEquals(88L, patch.getId());
        assertEquals("A", patch.getCustomerCategory());
        assertEquals("通用设备制造", patch.getIndustryType());
        assertEquals("数控设备", patch.getMainProducts());
        assertEquals("高", patch.getIntention());
    }

    @Test
    public void commitPreview_shouldApplyUsePersonMergeConflictStrategy() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.emptyList());
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(188L);
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildMergeWorkbook()), "merge-ledger.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);
        request.setMergeConflictStrategy("USE_PERSON");

        CustomerLedgerImportCommitResult result = localService.commitPreview(request, 1L, "admin");
        CustomerInfo inserted = insertCaptor.getValue();

        assertEquals("committed", result.getStatus());
        assertEquals(1, result.getInsertCount());
        assertEquals("一般", inserted.getIntention());
        assertEquals("A", inserted.getCustomerCategory());
        assertEquals("通用设备制造", inserted.getIndustryType());
        assertEquals("数控设备", inserted.getMainProducts());
    }

    @Test
    public void commitPreview_shouldApplyFieldLevelSkipConflictStrategy() throws Exception
    {
        CustomerLedgerImportServiceImpl localService = new CustomerLedgerImportServiceImpl();
        FakeCustomerLedgerImportMapper ledgerMapper = new FakeCustomerLedgerImportMapper();
        CustomerInfoMapper customerInfoMapper = mock(CustomerInfoMapper.class);
        CustomerFollowRecordMapper followRecordMapper = mock(CustomerFollowRecordMapper.class);
        injectMapper(localService, ledgerMapper);
        injectCustomerInfoMapper(localService, customerInfoMapper);
        injectFollowRecordMapper(localService, followRecordMapper);
        when(customerInfoMapper.selectLedgerImportCandidates(anyString(), anyList())).thenReturn(Collections.emptyList());
        ArgumentCaptor<CustomerInfo> insertCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        when(customerInfoMapper.insertCustomerInfo(insertCaptor.capture())).thenAnswer(invocation -> {
            CustomerInfo customer = invocation.getArgument(0);
            customer.setId(189L);
            return 1;
        });

        CustomerLedgerImportPreview preview = localService.previewExcel(new ByteArrayInputStream(buildMergeWorkbook()), "merge-ledger.xlsx");
        CustomerLedgerImportCommitRequest request = new CustomerLedgerImportCommitRequest();
        request.setToken(preview.getToken());
        request.setAuditOnly(false);
        request.setMergeConflictStrategy("KEEP_MASTER");
        request.setFieldConflictStrategies(new LinkedHashMap<String, String>() {{
            put("意向", "SKIP_FIELD");
        }});

        localService.commitPreview(request, 1L, "admin");

        assertNull(insertCaptor.getValue().getIntention());
        assertEquals("A", insertCaptor.getValue().getCustomerCategory());
    }

    @Test
    public void previewUploadedLedger_shouldReturnExpectedShapeWhenFilePropertyProvided() throws Exception
    {
        String path = System.getProperty("ledger.file");
        if (path == null || path.trim().isEmpty())
        {
            return;
        }
        File file = new File(path);
        assertTrue(file.exists(), "ledger.file should point to an existing Excel file");

        try (FileInputStream inputStream = new FileInputStream(file))
        {
            CustomerLedgerImportPreview preview = service.previewExcel(inputStream, file.getName());
            assertEquals(14, preview.getSheetCount());
            assertEquals(12, preview.getSourceSheetCount());
            assertTrue(preview.getMasterRows() >= 1900);
            assertTrue(preview.getPersonRows() >= 1800);
            assertTrue(preview.getSkippedInstructionRows() >= 6);
            assertTrue(preview.getWarningCount() > 0);
        }
    }

    private byte[] buildWorkbook() throws Exception
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("客情台账");
            Row header = sheet.createRow(0);
            String[] headers = new String[] {"状态", "企业名称", "联系电话", "意向", "客户分类", "拜访时间", "需求面积/㎡", "租金/元", "客情"};
            for (int i = 0; i < headers.length; i++)
            {
                header.createCell(i).setCellValue(headers[i]);
            }

            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("到访");
            row.createCell(1).setCellValue("测试企业");
            row.createCell(2).setCellValue("13800138000\n13900139000");
            row.createCell(3).setCellValue("高");
            row.createCell(4).setCellValue("A类");
            row.createCell(5).setCellValue("25.08.18 26.1.30");
            row.createCell(6).setCellValue("楼上2层+一楼一间");
            row.createCell(7).setCellValue("40w/年");
            row.createCell(8).setCellValue("2024/11/14 电话：暂时不需要");

            Row instruction = sheet.createRow(2);
            instruction.createCell(0).setCellValue("客户分类规则：A类、B类、C类、D类说明");

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private void injectMapper(CustomerLedgerImportServiceImpl target, CustomerLedgerImportMapper mapper) throws Exception
    {
        Field field = CustomerLedgerImportServiceImpl.class.getDeclaredField("customerLedgerImportMapper");
        field.setAccessible(true);
        field.set(target, mapper);
    }

    private void injectCustomerInfoMapper(CustomerLedgerImportServiceImpl target, CustomerInfoMapper mapper) throws Exception
    {
        Field field = CustomerLedgerImportServiceImpl.class.getDeclaredField("customerInfoMapper");
        field.setAccessible(true);
        field.set(target, mapper);
    }

    private void injectFollowRecordMapper(CustomerLedgerImportServiceImpl target, CustomerFollowRecordMapper mapper) throws Exception
    {
        Field field = CustomerLedgerImportServiceImpl.class.getDeclaredField("customerFollowRecordMapper");
        field.setAccessible(true);
        field.set(target, mapper);
    }

    private void injectSysUserMapper(CustomerLedgerImportServiceImpl target, SysUserMapper mapper) throws Exception
    {
        Field field = CustomerLedgerImportServiceImpl.class.getDeclaredField("sysUserMapper");
        field.setAccessible(true);
        field.set(target, mapper);
    }

    private byte[] buildMissingNameWorkbook() throws Exception
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("客情台账");
            Row header = sheet.createRow(0);
            String[] headers = new String[] {"序号", "状态", "企业名称", "联系电话", "客情"};
            for (int i = 0; i < headers.length; i++)
            {
                header.createCell(i).setCellValue(headers[i]);
            }

            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("113");
            row.createCell(1).setCellValue("非到访");
            row.createCell(3).setCellValue("13800138000");
            row.createCell(4).setCellValue("客户名称待补充");

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private byte[] buildOwnerWorkbook() throws Exception
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("客情台账");
            Row header = sheet.createRow(0);
            String[] headers = new String[] {"企业名称", "联系电话", "归属人员", "客情"};
            for (int i = 0; i < headers.length; i++)
            {
                header.createCell(i).setCellValue(headers[i]);
            }

            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("归属测试企业");
            row.createCell(1).setCellValue("13800138000");
            row.createCell(2).setCellValue("招商甲");
            row.createCell(3).setCellValue("2024/1/2 电话：归属人员跟进");

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private byte[] buildDuplicateOwnerBoundaryWorkbook(String firstOwner, String secondOwner) throws Exception
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("客情台账");
            Row header = sheet.createRow(0);
            String[] headers = new String[] {"企业名称", "联系电话", "归属人员", "客情"};
            for (int i = 0; i < headers.length; i++)
            {
                header.createCell(i).setCellValue(headers[i]);
            }

            Row first = sheet.createRow(1);
            first.createCell(0).setCellValue("归属边界测试企业");
            first.createCell(1).setCellValue("13800138000");
            first.createCell(2).setCellValue(firstOwner);
            first.createCell(3).setCellValue("2024/1/2 电话：第一条客情");

            Row second = sheet.createRow(2);
            second.createCell(0).setCellValue("归属边界测试企业");
            second.createCell(1).setCellValue("13800138000");
            second.createCell(2).setCellValue(secondOwner);
            second.createCell(3).setCellValue("2024/1/3 电话：第二条客情");

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private byte[] buildMonthDayOnlySituationWorkbook() throws Exception
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("客情台账");
            Row header = sheet.createRow(0);
            String[] headers = new String[] {"企业名称", "联系电话", "客情"};
            for (int i = 0; i < headers.length; i++)
            {
                header.createCell(i).setCellValue(headers[i]);
            }

            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("月日客情测试企业");
            row.createCell(1).setCellValue("13800138000");
            row.createCell(2).setCellValue("8/11到访：客户希望后续再沟通");

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private byte[] buildFollowSplitWorkbook() throws Exception
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            Sheet sheet = workbook.createSheet("客情台账");
            Row header = sheet.createRow(0);
            String[] headers = new String[] {"状态", "企业名称", "联系电话", "拜访时间", "客情"};
            for (int i = 0; i < headers.length; i++)
            {
                header.createCell(i).setCellValue(headers[i]);
            }

            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("到访");
            row.createCell(1).setCellValue("跟进拆分测试企业");
            row.createCell(2).setCellValue("13800138000");
            row.createCell(3).setCellValue("25.08.18 26.1.30 26.3.13");
            row.createCell(4).setCellValue("2023.8.26 电话：预约拜访下周\n"
                    + "2023.8.29 电话：近期不会搬迁\n"
                    + "2023/10/10 拜访：未见面，后续再约\n"
                    + "2024/11/14 电话：暂时不需要");

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private byte[] buildMergeWorkbook() throws Exception
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            String[] headers = new String[] {"状态", "企业名称", "联系人", "联系电话", "意向", "客户分类", "行业代码/类别", "主营产品"};
            Sheet master = workbook.createSheet("客情台账");
            Row masterHeader = master.createRow(0);
            for (int i = 0; i < headers.length; i++)
            {
                masterHeader.createCell(i).setCellValue(headers[i]);
            }
            Row masterRow = master.createRow(1);
            masterRow.createCell(0).setCellValue("到访");
            masterRow.createCell(1).setCellValue("融合测试企业");
            masterRow.createCell(2).setCellValue("张三");
            masterRow.createCell(3).setCellValue("13800138000");
            masterRow.createCell(4).setCellValue("高");

            Sheet person = workbook.createSheet("测试人员");
            Row personHeader = person.createRow(0);
            for (int i = 0; i < headers.length; i++)
            {
                personHeader.createCell(i).setCellValue(headers[i]);
            }
            Row personRow = person.createRow(1);
            personRow.createCell(0).setCellValue("到访");
            personRow.createCell(1).setCellValue("融合测试企业");
            personRow.createCell(2).setCellValue("张三");
            personRow.createCell(3).setCellValue("13800138000");
            personRow.createCell(4).setCellValue("一般");
            personRow.createCell(5).setCellValue("A类");
            personRow.createCell(6).setCellValue("通用设备制造");
            personRow.createCell(7).setCellValue("数控设备");

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private byte[] buildPersonOnlyWorkbook() throws Exception
    {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream())
        {
            Sheet person = workbook.createSheet("员工A");
            Row header = person.createRow(0);
            String[] headers = new String[] {"企业名称", "联系人", "联系电话", "客户分类", "归属人员", "客情"};
            for (int i = 0; i < headers.length; i++)
            {
                header.createCell(i).setCellValue(headers[i]);
            }

            Row row = person.createRow(1);
            row.createCell(0).setCellValue("员工分表增量企业");
            row.createCell(1).setCellValue("李四");
            row.createCell(2).setCellValue("13800138000");
            row.createCell(3).setCellValue("A类");
            row.createCell(4).setCellValue("员工A");
            row.createCell(5).setCellValue("2024/1/2 电话：员工A新客情");

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private static class FakeCustomerLedgerImportMapper implements CustomerLedgerImportMapper
    {
        private final List<CustomerLedgerImportBatch> batches = new ArrayList<>();
        private final List<CustomerLedgerImportIssue> issues = new ArrayList<>();
        private final List<CustomerLedgerImportSource> sources = new ArrayList<>();
        private long nextBatchId = 1L;
        private long nextIssueId = 1L;
        private long nextSourceId = 1L;

        @Override
        public int insertImportBatch(CustomerLedgerImportBatch batch)
        {
            batch.setBatchId(nextBatchId++);
            batches.add(batch);
            return 1;
        }

        @Override
        public int updateImportBatch(CustomerLedgerImportBatch batch)
        {
            return 1;
        }

        @Override
        public int insertImportIssue(CustomerLedgerImportIssue issue)
        {
            issue.setIssueId(nextIssueId++);
            issues.add(issue);
            return 1;
        }

        @Override
        public int insertImportSource(CustomerLedgerImportSource source)
        {
            source.setSourceId(nextSourceId++);
            sources.add(source);
            return 1;
        }

        @Override
        public int countImportSourceBySegment(String sourceFileHash, String sourceSheet, Integer sourceRow,
                                              String sourceSegmentHash, String sourceType)
        {
            int count = 0;
            for (CustomerLedgerImportSource source : sources)
            {
                if (Objects.equals(sourceFileHash, source.getSourceFileHash())
                        && Objects.equals(sourceSheet, source.getSourceSheet())
                        && Objects.equals(sourceRow, source.getSourceRow())
                        && Objects.equals(sourceSegmentHash, source.getSourceSegmentHash())
                        && Objects.equals(sourceType, source.getSourceType()))
                {
                    count++;
                }
            }
            return count;
        }

        @Override
        public CustomerLedgerImportBatch selectImportBatchByPreviewToken(String previewToken)
        {
            for (CustomerLedgerImportBatch batch : batches)
            {
                if (previewToken.equals(batch.getPreviewToken()))
                {
                    return batch;
                }
            }
            return null;
        }

        @Override
        public List<CustomerLedgerImportBatch> selectImportBatchList(CustomerLedgerImportBatch batch)
        {
            return batches;
        }

        @Override
        public List<CustomerLedgerImportIssue> selectImportIssueList(CustomerLedgerImportIssue issue)
        {
            return issues;
        }

        @Override
        public List<CustomerLedgerImportSource> selectImportSourceList(CustomerLedgerImportSource source)
        {
            return sources;
        }

        @Override
        public int deleteAllImportSources()
        {
            int count = sources.size();
            sources.clear();
            return count;
        }

        @Override
        public int deleteAllImportIssues()
        {
            int count = issues.size();
            issues.clear();
            return count;
        }

        @Override
        public int deleteAllImportBatches()
        {
            int count = batches.size();
            batches.clear();
            return count;
        }
    }
}
