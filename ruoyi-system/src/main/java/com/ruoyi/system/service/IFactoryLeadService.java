package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.FactoryLead;
import com.ruoyi.system.domain.FactoryLeadProfile;
import com.ruoyi.system.domain.FactoryLeadTask;
import com.ruoyi.system.domain.dto.FactoryLeadProfileParseRequest;
import com.ruoyi.system.domain.dto.FactoryLeadScanRequest;
import com.ruoyi.system.domain.dto.FactoryLeadScanResult;

/**
 * 厂房获客服务接口
 */
public interface IFactoryLeadService
{
    public FactoryLeadScanResult scan(FactoryLeadScanRequest request, Long userId, String userName);

    public FactoryLeadTask selectTaskById(Long id);

    public List<FactoryLeadTask> selectTaskList(FactoryLeadTask task);

    public List<FactoryLead> selectLeadList(FactoryLead lead);

    public FactoryLead analyzeLead(Long leadId);

    public int updateLead(FactoryLead lead);

    public FactoryLeadProfile selectProfileByLeadId(Long leadId);

    public FactoryLeadProfile parseProfile(FactoryLeadProfileParseRequest request);

    public FactoryLeadProfile saveProfile(FactoryLeadProfile profile);

    public List<Map<String, Object>> searchAddressTips(String keyword);
}
