package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.publicity.IntelligentLeadFollow;

public interface IntelligentLeadFollowMapper {
    int insertFollowRecord(IntelligentLeadFollow follow);

    List<IntelligentLeadFollow> selectFollowRecords(Long leadId);
}
