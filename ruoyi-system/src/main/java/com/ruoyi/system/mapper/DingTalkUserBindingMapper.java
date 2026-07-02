package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.DingTalkUserBinding;

public interface DingTalkUserBindingMapper
{
    DingTalkUserBinding selectById(Long id);

    DingTalkUserBinding selectByUserId(Long userId);

    DingTalkUserBinding selectByDingUserId(@Param("corpId") String corpId, @Param("dingUserId") String dingUserId);

    List<DingTalkUserBinding> selectList(DingTalkUserBinding query);

    List<DingTalkUserBinding> selectActiveList();

    int insert(DingTalkUserBinding binding);

    int update(DingTalkUserBinding binding);

    int upsert(DingTalkUserBinding binding);

    int updateLastSyncTime(@Param("id") Long id);
}
