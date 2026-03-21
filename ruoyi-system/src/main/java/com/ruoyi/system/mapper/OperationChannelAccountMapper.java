package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.OperationChannelAccount;

/**
 * 渠道账号Mapper接口
 *
 * @author 阿然
 */
public interface OperationChannelAccountMapper
{
    public OperationChannelAccount selectOperationChannelAccountById(Long id);

    public List<OperationChannelAccount> selectOperationChannelAccountList(OperationChannelAccount operationChannelAccount);

    public int insertOperationChannelAccount(OperationChannelAccount operationChannelAccount);

    public int updateOperationChannelAccount(OperationChannelAccount operationChannelAccount);

    public int deleteOperationChannelAccountById(Long id);

    public int deleteOperationChannelAccountByIds(Long[] ids);

    public int insertSyncLog(Long channelAccountId, String syncScope, String syncBatchNo, String status, String errorMsg);

        public int insertSyncLogDetail(Long channelAccountId, String syncScope, String syncBatchNo, String status,
            Integer pullCount, Integer failCount, String errorMsg);

    public List<Long> selectAccountIdsBySyncBatchNoAndScope(String syncBatchNo, String syncScope);
}
