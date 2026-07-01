package com.ruoyi.system.service;

import java.io.InputStream;
import java.util.List;
import com.ruoyi.system.domain.CustomerLedgerImportBatch;
import com.ruoyi.system.domain.CustomerLedgerImportIssue;
import com.ruoyi.system.domain.dto.CustomerLedgerImportCommitRequest;
import com.ruoyi.system.domain.dto.CustomerLedgerImportCommitResult;
import com.ruoyi.system.domain.dto.CustomerLedgerImportPreview;

public interface ICustomerLedgerImportService
{
    CustomerLedgerImportPreview previewExcel(InputStream inputStream, String fileName) throws Exception;

    CustomerLedgerImportCommitResult commitPreview(CustomerLedgerImportCommitRequest request, Long operatorId, String operatorName);

    CustomerLedgerImportBatch selectImportBatchByPreviewToken(String previewToken);

    List<CustomerLedgerImportBatch> selectImportBatchList(CustomerLedgerImportBatch batch);

    List<CustomerLedgerImportIssue> selectImportIssueList(CustomerLedgerImportIssue issue);
}
