package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.FactoryScanCoverage;

public interface FactoryScanCoverageMapper
{
    public List<FactoryScanCoverage> selectRecentCompletedCoverage(String keyword);

    public int insertFactoryScanCoverage(FactoryScanCoverage coverage);
}
