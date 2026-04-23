package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.publicity.IntelligentLead;

public interface IntelligentLeadMapper {
    int insertIntelligentLead(IntelligentLead lead);

    List<IntelligentLead> selectIntelligentLeadList(IntelligentLead query);

    IntelligentLead selectIntelligentLeadById(Long id);

    int updateIntelligentLead(IntelligentLead lead);

    int deleteIntelligentLeadByIds(Long[] ids);

    int countByStatus(String status);

    int countByStatusAndAccount(@Param("status") String status, @Param("accountId") String accountId);

    int incrementFollowCount(Long leadId);
}
