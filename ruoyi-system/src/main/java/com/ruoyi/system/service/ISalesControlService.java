package com.ruoyi.system.service;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import com.ruoyi.system.domain.SalesControlImportBatch;
import com.ruoyi.system.domain.SalesControlBuilding;
import com.ruoyi.system.domain.SalesControlChangeLog;
import com.ruoyi.system.domain.SalesControlSpace;
import com.ruoyi.system.domain.dto.SalesControlImportPreview;

public interface ISalesControlService
{
    Map<String, Object> getBoardData();

    SalesControlImportPreview previewExcel(InputStream inputStream, String fileName) throws Exception;

    SalesControlImportBatch commitPreview(String token, String fileName, Long operatorId, String operatorName);

    int updateBuilding(SalesControlBuilding building);

    int updateSpace(SalesControlSpace space);

    List<SalesControlImportBatch> selectImportBatchList(SalesControlImportBatch batch);

    List<SalesControlChangeLog> selectChangeLogList(SalesControlChangeLog changeLog);

    void exportBoard(HttpServletResponse response) throws Exception;
}
