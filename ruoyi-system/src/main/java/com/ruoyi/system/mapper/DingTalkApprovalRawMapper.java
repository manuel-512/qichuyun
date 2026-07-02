package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.DingTalkApprovalRaw;

public interface DingTalkApprovalRawMapper
{
    DingTalkApprovalRaw selectById(Long id);

    DingTalkApprovalRaw selectByProcessInstanceId(String processInstanceId);

    List<DingTalkApprovalRaw> selectList(DingTalkApprovalRaw query);

    int upsert(DingTalkApprovalRaw record);

    int updateInterpretResult(DingTalkApprovalRaw record);
}
