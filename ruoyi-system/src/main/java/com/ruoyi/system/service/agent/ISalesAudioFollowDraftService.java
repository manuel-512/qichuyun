package com.ruoyi.system.service.agent;

import com.ruoyi.system.domain.agent.SalesAudioFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;

/**
 * 通话后跟进草稿服务。
 */
public interface ISalesAudioFollowDraftService
{
    public SalesFollowDraftResponse generateAudioDraft(SalesAudioFollowDraftRequest request);
}
