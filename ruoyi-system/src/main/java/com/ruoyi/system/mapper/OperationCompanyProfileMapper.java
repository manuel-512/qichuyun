package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.OperationCompanyProfile;

/**
 * 企业画像Mapper
 *
 * @author 阿然
 */
public interface OperationCompanyProfileMapper
{
    public int upsertProfile(OperationCompanyProfile profile);

    public int updateThirdPartyInfo(OperationCompanyProfile profile);

    public OperationCompanyProfile selectProfileById(Long id);

    public List<OperationCompanyProfile> selectRecentProfileList(int limit);

    public Long countProfiles();

    public Long countByThirdSyncStatus(String thirdSyncStatus);
}
