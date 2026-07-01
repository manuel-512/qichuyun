package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.FactoryLeadProfile;

public interface FactoryLeadProfileMapper
{
    public FactoryLeadProfile selectFactoryLeadProfileByLeadId(Long leadId);

    public int upsertFactoryLeadProfile(FactoryLeadProfile profile);
}
