package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.publicity.IntelligentLead;
import com.ruoyi.system.domain.publicity.IntelligentLeadFollow;

public interface IIntelligentLeadService {
    List<IntelligentLead> selectIntelligentLeadList(IntelligentLead query);
    
    IntelligentLead selectIntelligentLeadById(Long id);
    
    int insertIntelligentLead(IntelligentLead lead);
    
    int updateIntelligentLead(IntelligentLead lead);
    
    int deleteIntelligentLeadByIds(Long[] ids);
    
    int countByStatus(String status);
    
    int addFollowRecord(IntelligentLeadFollow follow);
    
    List<IntelligentLeadFollow> getFollowRecords(Long leadId);
    
    int analyzeAndGenerateLeads();
}
