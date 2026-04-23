package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.publicity.ConversionFunnel;

public interface ConversionFunnelMapper {
    ConversionFunnel selectLatestByAccount(String accountId);

    List<ConversionFunnel> selectByAccountAndDateRange(String accountId, Date beginDate, Date endDate);

    int upsertConversionFunnel(ConversionFunnel funnel);
}
