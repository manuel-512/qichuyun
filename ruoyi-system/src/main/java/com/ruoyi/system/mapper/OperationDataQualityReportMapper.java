package com.ruoyi.system.mapper;

import java.util.Date;
import com.ruoyi.system.domain.OperationDataQualityReport;

/**
 * 运营数据质量日报Mapper
 *
 * @author 阿然
 */
public interface OperationDataQualityReportMapper
{
    public OperationDataQualityReport selectByDateScopeAccount(Date reportDate, String syncScope, Long channelAccountId);

    public int insertOperationDataQualityReport(OperationDataQualityReport report);

    public int updateOperationDataQualityReport(OperationDataQualityReport report);
}
