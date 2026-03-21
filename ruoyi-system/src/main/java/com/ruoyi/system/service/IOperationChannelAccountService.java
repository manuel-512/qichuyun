package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.OperationChannelAccount;

/**
 * 渠道账号Service接口
 *
 * @author 阿然
 */
public interface IOperationChannelAccountService
{
    public OperationChannelAccount selectOperationChannelAccountById(Long id);

    public List<OperationChannelAccount> selectOperationChannelAccountList(OperationChannelAccount operationChannelAccount);

    public int insertOperationChannelAccount(OperationChannelAccount operationChannelAccount);

    public int updateOperationChannelAccount(OperationChannelAccount operationChannelAccount);

    public int deleteOperationChannelAccountByIds(Long[] ids);

    public int refreshToken(Long id, String updateBy);

    public int reconnectAccount(Long id, String updateBy);

    public int syncChannelData(Long id, String scope, String updateBy);

    public int syncAuthorizedAccountsByScope(String scope);

    public int rerunSyncByBatchNo(String batchNo, String scope, String updateBy);
}
