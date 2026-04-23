package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.publicity.DouyinAccountSnapshot;

public interface DouyinAccountSnapshotMapper {
    int upsertSnapshot(DouyinAccountSnapshot snapshot);

    List<DouyinAccountSnapshot> selectRecentSnapshots(String accountId, Integer limit);

    DouyinAccountSnapshot selectSnapshotByDate(String accountId, Date snapshotDate);
}
