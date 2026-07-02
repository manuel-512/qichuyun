package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.CustomerLedgerImportBatch;
import com.ruoyi.system.domain.CustomerLedgerImportIssue;
import com.ruoyi.system.domain.CustomerLedgerImportSource;

public interface CustomerLedgerImportMapper
{
    int insertImportBatch(CustomerLedgerImportBatch batch);

    int updateImportBatch(CustomerLedgerImportBatch batch);

    int insertImportIssue(CustomerLedgerImportIssue issue);

    int insertImportSource(CustomerLedgerImportSource source);

    int countImportSourceBySegment(@Param("sourceFileHash") String sourceFileHash,
                                   @Param("sourceSheet") String sourceSheet,
                                   @Param("sourceRow") Integer sourceRow,
                                   @Param("sourceSegmentHash") String sourceSegmentHash,
                                   @Param("sourceType") String sourceType);

    CustomerLedgerImportBatch selectImportBatchByPreviewToken(@Param("previewToken") String previewToken);

    List<CustomerLedgerImportBatch> selectImportBatchList(CustomerLedgerImportBatch batch);

    List<CustomerLedgerImportIssue> selectImportIssueList(CustomerLedgerImportIssue issue);

    List<CustomerLedgerImportSource> selectImportSourceList(CustomerLedgerImportSource source);

    int deleteAllImportSources();

    int deleteAllImportIssues();

    int deleteAllImportBatches();
}
