package com.ruoyi.system.service.agent;

import com.ruoyi.system.domain.agent.SalesFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;

/**
 * Sales follow draft service.
 */
public interface ISalesFollowDraftService
{
    public SalesFollowDraftResponse generateDraft(SalesFollowDraftRequest request);
}
