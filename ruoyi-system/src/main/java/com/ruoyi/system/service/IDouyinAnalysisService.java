package com.ruoyi.system.service;

import java.util.Date;
import com.ruoyi.system.domain.publicity.ConversionFunnel;
import com.ruoyi.system.domain.publicity.DouyinAnalysisOverview;

public interface IDouyinAnalysisService {
    DouyinAnalysisOverview getOverview(Long accountId);

    ConversionFunnel getConversion(Long accountId, Date beginDate, Date endDate);

    ConversionFunnel rebuildConversion(Long accountId);

    DouyinAnalysisOverview syncAll(Long accountId);
}
