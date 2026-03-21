package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.OperationCompanyProfile;
import com.ruoyi.system.domain.OperationCompanyProfileRunSummary;
import com.ruoyi.system.domain.OperationCompanyProfileThirdSyncSummary;

/**
 * 企业画像Service
 *
 * @author 阿然
 */
public interface IOperationCompanyProfileService
{
    public OperationCompanyProfileRunSummary runCompanyRecognize(int limit, String operator);

    public List<OperationCompanyProfile> listRecentProfiles(int limit);

    public Long countProfiles();

    public boolean verifyThirdApiAuth(String accessToken);

    public OperationCompanyProfileThirdSyncSummary runThirdInfoSync(int limit, boolean includeRisk, String accessToken,
        String operator);

    public Long countThirdSyncSuccess();

    public Long countThirdSyncFailed();

    public Map<String, Object> getProfileAggregateCard(Long profileId);

    public Map<String, Object> getProfileTagSummary(int limit);
}
