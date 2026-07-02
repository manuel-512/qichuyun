package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.DingTalkSyncLog;

public interface DingTalkSyncLogMapper
{
    DingTalkSyncLog selectById(Long id);

    List<DingTalkSyncLog> selectList(DingTalkSyncLog query);

    int insert(DingTalkSyncLog log);

    int update(DingTalkSyncLog log);
}
