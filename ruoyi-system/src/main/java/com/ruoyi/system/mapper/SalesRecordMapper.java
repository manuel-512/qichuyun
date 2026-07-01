package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.SalesRecord;

/**
 * 销售记录Mapper接口
 */
public interface SalesRecordMapper
{
    List<SalesRecord> selectSalesRecordList(SalesRecord salesRecord);

    SalesRecord selectSalesRecordById(Long recordId);

    int insertSalesRecord(SalesRecord salesRecord);

    int updateSalesRecord(SalesRecord salesRecord);

    int deleteSalesRecordById(Long recordId);

    Map<String, Object> selectUserQuarterlyStats(Map<String, Object> params);
}
