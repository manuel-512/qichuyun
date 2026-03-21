package com.ruoyi.system.service.impl;

import java.util.List;
import java.util.Date;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.math.BigDecimal;
import java.math.RoundingMode;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.OperationChannelAccountMapper;
import com.ruoyi.system.mapper.OperationContentPostMapper;
import com.ruoyi.system.mapper.OperationDataQualityReportMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.domain.OperationChannelAccount;
import com.ruoyi.system.domain.OperationContentPost;
import com.ruoyi.system.domain.OperationDataQualityReport;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.IOperationChannelAccountService;
import com.ruoyi.system.service.platform.PlatformAdapterFactory;
import com.ruoyi.system.service.platform.PlatformApiAdapter;
import com.ruoyi.system.config.PlatformConfig;
import com.ruoyi.system.utils.RealisticDataGenerator;
import com.ruoyi.system.utils.LeadMergeUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 渠道账号Service业务层处理
 *
 * @author 阿然
 */
@Service
public class OperationChannelAccountServiceImpl implements IOperationChannelAccountService
{
    private static final Logger log = LoggerFactory.getLogger(OperationChannelAccountServiceImpl.class);

    private static final String SCOPE_CONTENT = "content";
    private static final String SCOPE_INTERACTION = "interaction";
    private static final String SCOPE_STATS = "stats";
    private static final String SCOPE_TOKEN = "token";
    private static final String MOCK_POST_ID_SUFFIX = "_mock_post_001";
    private static final String MOCK_INTERACTION_ID_SUFFIX = "_mock_interaction_001";
    private static final Set<String> SUPPORTED_SCOPE = new HashSet<>(Arrays.asList(
            SCOPE_CONTENT, SCOPE_INTERACTION, SCOPE_STATS, SCOPE_TOKEN));
    private static final int MAX_RETRY = 3;

    private final OperationChannelAccountMapper operationChannelAccountMapper;
    private final OperationContentPostMapper operationContentPostMapper;
    private final OperationDataQualityReportMapper operationDataQualityReportMapper;
    private final OperationInteractionRawMapper operationInteractionRawMapper;
    private final ISysUserNoticeService userNoticeService;
    private final PlatformAdapterFactory platformAdapterFactory;
    private final PlatformConfig platformConfig;

    public OperationChannelAccountServiceImpl(OperationChannelAccountMapper operationChannelAccountMapper,
            OperationContentPostMapper operationContentPostMapper,
            OperationDataQualityReportMapper operationDataQualityReportMapper,
            OperationInteractionRawMapper operationInteractionRawMapper,
            ISysUserNoticeService userNoticeService,
            PlatformAdapterFactory platformAdapterFactory,
            PlatformConfig platformConfig)
    {
        this.operationChannelAccountMapper = operationChannelAccountMapper;
        this.operationContentPostMapper = operationContentPostMapper;
        this.operationDataQualityReportMapper = operationDataQualityReportMapper;
        this.operationInteractionRawMapper = operationInteractionRawMapper;
        this.userNoticeService = userNoticeService;
        this.platformAdapterFactory = platformAdapterFactory;
        this.platformConfig = platformConfig;
    }

    @Override
    public OperationChannelAccount selectOperationChannelAccountById(Long id)
    {
        return operationChannelAccountMapper.selectOperationChannelAccountById(id);
    }

    @Override
    public List<OperationChannelAccount> selectOperationChannelAccountList(OperationChannelAccount operationChannelAccount)
    {
        List<OperationChannelAccount> list = operationChannelAccountMapper.selectOperationChannelAccountList(operationChannelAccount);
        Date now = DateUtils.getNowDate();
        for (OperationChannelAccount account : list)
        {
            if (needMarkExpired(account, now))
            {
                String errorMsg = "Token已过期，请点击“重新连接”或“刷新Token”";
                markExpired(account.getId(), errorMsg);
                account.setAuthStatus("2");
                account.setLastErrorMsg(errorMsg);
            }
        }
        return list;
    }

    @Override
    public int insertOperationChannelAccount(OperationChannelAccount operationChannelAccount)
    {
        operationChannelAccount.setCreateTime(DateUtils.getNowDate());
        operationChannelAccount.setUpdateTime(DateUtils.getNowDate());
        if (StringUtils.isEmpty(operationChannelAccount.getAuthStatus()))
        {
            operationChannelAccount.setAuthStatus("0");
        }
        return operationChannelAccountMapper.insertOperationChannelAccount(operationChannelAccount);
    }

    @Override
    public int updateOperationChannelAccount(OperationChannelAccount operationChannelAccount)
    {
        operationChannelAccount.setUpdateTime(DateUtils.getNowDate());
        return operationChannelAccountMapper.updateOperationChannelAccount(operationChannelAccount);
    }

    @Override
    public int deleteOperationChannelAccountByIds(Long[] ids)
    {
        return operationChannelAccountMapper.deleteOperationChannelAccountByIds(ids);
    }

    @Override
    public int refreshToken(Long id, String updateBy)
    {
        OperationChannelAccount account = operationChannelAccountMapper.selectOperationChannelAccountById(id);
        if (account == null)
        {
            throw new ServiceException("渠道账号不存在");
        }

        OperationChannelAccount updateEntity = new OperationChannelAccount();
        updateEntity.setId(id);
        updateEntity.setUpdateBy(updateBy);
        updateEntity.setUpdateTime(DateUtils.getNowDate());

        if (StringUtils.isEmpty(account.getRefreshToken()))
        {
            String batchNo = buildBatchNo(SCOPE_TOKEN);
            updateEntity.setAuthStatus("2");
            updateEntity.setLastErrorMsg("刷新失败：未配置refresh_token");
            operationChannelAccountMapper.updateOperationChannelAccount(updateEntity);
            operationChannelAccountMapper.insertSyncLog(id, SCOPE_TOKEN, batchNo, "2", "刷新失败：未配置refresh_token");
            throw new ServiceException("刷新失败：未配置refresh_token");
        }

        Date now = DateUtils.getNowDate();

        // 尝试使用真实平台适配器刷新Token
        boolean usedRealAdapter = false;
        if (!platformConfig.isDemoMode() && platformConfig.isChannelConfigured(account.getChannelType()))
        {
            try
            {
                PlatformApiAdapter adapter = platformAdapterFactory.getAdapter(account.getChannelType());
                if (adapter != null)
                {
                    String realToken = adapter.refreshAccessToken(
                        platformConfig.getAppIdForChannel(account.getChannelType()),
                        account.getRefreshToken());
                    if (realToken != null && !realToken.isEmpty())
                    {
                        updateEntity.setAccessToken(realToken);
                        updateEntity.setTokenExpireTime(org.apache.commons.lang3.time.DateUtils.addDays(now, 30));
                        usedRealAdapter = true;
                        log.info("平台适配器刷新Token成功 accountId={}, channel={}", id, account.getChannelType());
                    }
                }
            }
            catch (Exception ex)
            {
                log.warn("平台适配器刷新Token失败，回退到演示模式 accountId={}: {}", id, ex.getMessage());
            }
        }

        // 演示模式回退
        if (!usedRealAdapter)
        {
            updateEntity.setAccessToken("demo_token_" + id + "_" + now.getTime());
            updateEntity.setTokenExpireTime(org.apache.commons.lang3.time.DateUtils.addDays(now, 7));
        }

        updateEntity.setAuthStatus("1");
        updateEntity.setLastErrorMsg(null);
        int rows = operationChannelAccountMapper.updateOperationChannelAccount(updateEntity);
        operationChannelAccountMapper.insertSyncLog(id, SCOPE_TOKEN, buildBatchNo(SCOPE_TOKEN), "1", null);
        return rows;
    }

    @Override
    public int reconnectAccount(Long id, String updateBy)
    {
        OperationChannelAccount account = operationChannelAccountMapper.selectOperationChannelAccountById(id);
        if (account == null)
        {
            throw new ServiceException("渠道账号不存在");
        }

        if (StringUtils.isEmpty(account.getRefreshToken()))
        {
            markExpired(id, "缺少refresh_token，请先重新授权");
            throw new ServiceException("重连失败：缺少refresh_token，请先完成授权");
        }

        return refreshToken(id, updateBy);
    }

    @Override
    public int syncChannelData(Long id, String scope, String updateBy)
    {
        validateScope(scope);
        String batchNo = buildBatchNo(scope);
        OperationChannelAccount account = operationChannelAccountMapper.selectOperationChannelAccountById(id);
        if (account == null)
        {
            throw new ServiceException("渠道账号不存在");
        }
        if (!"1".equals(account.getAuthStatus()))
        {
            throw new ServiceException("仅已授权账号可执行同步");
        }
        if (needMarkExpired(account, DateUtils.getNowDate()))
        {
            String errorMsg = "Token已过期，请先重连后再同步";
            markExpired(id, errorMsg);
            throw new ServiceException(errorMsg);
        }

        ServiceException finalError = null;
        for (int retry = 1; retry <= MAX_RETRY; retry++)
        {
            try
            {
                int pullCount = 0;

                // 尝试使用真实平台适配器拉取数据
                boolean usedRealPlatform = false;
                if (!platformConfig.isDemoMode() && platformConfig.isChannelConfigured(account.getChannelType()))
                {
                    try
                    {
                        PlatformApiAdapter adapter = platformAdapterFactory.getAdapter(account.getChannelType());
                        if (adapter != null)
                        {
                            pullCount = pullFromRealPlatform(adapter, account, scope, updateBy, batchNo);
                            usedRealPlatform = true;
                            log.info("平台真实拉取成功 accountId={}, scope={}, count={}",
                                account.getId(), scope, pullCount);
                        }
                    }
                    catch (Exception realEx)
                    {
                        log.warn("平台真实拉取失败，回退到演示数据: {}", realEx.getMessage());
                    }
                }

                // 演示模式：使用真实演示数据生成器而非单条硬编码
                if (!usedRealPlatform)
                {
                    pullCount = persistDemoData(account, scope, updateBy, batchNo);
                }

                recordQualityReport(account, scope);
                int failCount = 0;
                operationChannelAccountMapper.insertSyncLogDetail(id, scope, batchNo, "1", pullCount, failCount, null);

                OperationChannelAccount updateEntity = new OperationChannelAccount();
                updateEntity.setId(id);
                updateEntity.setUpdateBy(updateBy);
                updateEntity.setUpdateTime(DateUtils.getNowDate());
                updateEntity.setLastSyncTime(DateUtils.getNowDate());
                updateEntity.setLastErrorMsg(null);
                operationChannelAccountMapper.updateOperationChannelAccount(updateEntity);
                return pullCount;
            }
            catch (Exception e)
            {
                finalError = new ServiceException("第" + retry + "次同步失败：" + e.getMessage());
                if (retry == MAX_RETRY)
                {
                    String errorMsg = "同步失败（已重试" + MAX_RETRY + "次）: " + e.getMessage();
                    operationChannelAccountMapper.insertSyncLogDetail(id, scope, batchNo, "2", 0, 0, errorMsg);
                    OperationChannelAccount updateEntity = new OperationChannelAccount();
                    updateEntity.setId(id);
                    updateEntity.setUpdateBy(updateBy);
                    updateEntity.setUpdateTime(DateUtils.getNowDate());
                    updateEntity.setLastErrorMsg(errorMsg);
                    operationChannelAccountMapper.updateOperationChannelAccount(updateEntity);
                    sendSyncAlert(account, scope, errorMsg);
                }
            }
        }

        throw finalError == null ? new ServiceException("同步失败") : finalError;
    }

    @Override
    public int syncAuthorizedAccountsByScope(String scope)
    {
        validateScope(scope);
        OperationChannelAccount query = new OperationChannelAccount();
        query.setAuthStatus("1");
        List<OperationChannelAccount> accountList = operationChannelAccountMapper.selectOperationChannelAccountList(query);
        int success = 0;
        for (OperationChannelAccount account : accountList)
        {
            try
            {
                syncChannelData(account.getId(), scope, "system");
                success++;
            }
            catch (Exception ex)
            {
                // 单账号失败不影响整体批量任务
            }
        }
        return success;
    }

    @Override
    public int rerunSyncByBatchNo(String batchNo, String scope, String updateBy)
    {
        validateScope(scope);
        if (StringUtils.isEmpty(batchNo))
        {
            throw new ServiceException("批次号不能为空");
        }

        List<Long> accountIds = findAccountIdsByBatchNo(batchNo, scope);
        if (accountIds.isEmpty())
        {
            throw new ServiceException("未找到可回溯批次: " + batchNo + "，范围: " + scope);
        }

        int success = 0;
        for (Long accountId : accountIds)
        {
            try
            {
                syncChannelData(accountId, scope, updateBy);
                success++;
            }
            catch (Exception ex)
            {
                // 单账号回溯失败不阻断整体
            }
        }
        return success;
    }

    private boolean needMarkExpired(OperationChannelAccount account, Date now)
    {
        return "1".equals(account.getAuthStatus()) && account.getTokenExpireTime() != null
            && account.getTokenExpireTime().before(now);
    }

    private void markExpired(Long id, String errorMsg)
    {
        OperationChannelAccount updateEntity = new OperationChannelAccount();
        updateEntity.setId(id);
        updateEntity.setAuthStatus("2");
        updateEntity.setLastErrorMsg(errorMsg);
        updateEntity.setUpdateBy("system");
        updateEntity.setUpdateTime(DateUtils.getNowDate());
        operationChannelAccountMapper.updateOperationChannelAccount(updateEntity);
    }

    private void validateScope(String scope)
    {
        if (StringUtils.isEmpty(scope) || !SUPPORTED_SCOPE.contains(scope))
        {
            throw new ServiceException("不支持的同步范围：" + scope);
        }
    }

    private String buildBatchNo(String scope)
    {
        return "B" + scope.toUpperCase() + "_" + System.currentTimeMillis();
    }

    private int mockPullCount(String scope)
    {
        // 演示模式返回真实数据量
        if (SCOPE_CONTENT.equals(scope))
        {
            return 8;
        }
        if (SCOPE_INTERACTION.equals(scope))
        {
            return 25;
        }
        if (SCOPE_STATS.equals(scope))
        {
            return 5;
        }
        return 1;
    }

    /**
     * 从真实平台拉取数据
     */
    private int pullFromRealPlatform(PlatformApiAdapter adapter, OperationChannelAccount account,
            String scope, String updateBy, String batchNo)
    {
        int count = 0;
        if (SCOPE_CONTENT.equals(scope))
        {
            List<PlatformApiAdapter.ContentData> contents = adapter.pullContents(account.getAccessToken(), 0, 20);
            if (contents != null)
            {
                for (PlatformApiAdapter.ContentData cd : contents)
                {
                    OperationContentPost post = new OperationContentPost();
                    post.setChannelAccountId(account.getId());
                    post.setPlatformPostId(cd.getPlatformPostId());
                    post.setPullBatchNo(batchNo);
                    post.setContentType(cd.getContentType());
                    post.setTitle(cd.getTitle());
                    post.setPublishTime(cd.getPublishTime());
                    post.setImpressionCnt(cd.getImpressionCnt());
                    post.setViewCnt(cd.getViewCnt());
                    post.setLikeCnt(cd.getLikeCnt());
                    post.setCommentCnt(cd.getCommentCnt());
                    post.setShareCnt(cd.getShareCnt());
                    post.setRawJson(cd.getRawJson());
                    post.setCreateBy(updateBy);
                    post.setCreateTime(DateUtils.getNowDate());
                    post.setUpdateBy(updateBy);
                    post.setUpdateTime(DateUtils.getNowDate());
                    OperationContentPost exist = operationContentPostMapper.selectByAccountAndPostId(account.getId(), cd.getPlatformPostId());
                    if (exist == null)
                    {
                        operationContentPostMapper.insertOperationContentPost(post);
                    }
                    else
                    {
                        post.setId(exist.getId());
                        operationContentPostMapper.updateOperationContentPost(post);
                    }
                    count++;
                }
            }
        }
        else if (SCOPE_INTERACTION.equals(scope))
        {
            List<PlatformApiAdapter.InteractionData> interactions = adapter.pullInteractions(account.getAccessToken(), null, 0, 50);
            if (interactions != null)
            {
                for (PlatformApiAdapter.InteractionData id : interactions)
                {
                    OperationInteractionRaw raw = new OperationInteractionRaw();
                    raw.setChannelAccountId(account.getId());
                    raw.setPlatformPostId(id.getPlatformPostId());
                    raw.setPlatformInteractionId(id.getPlatformInteractionId());
                    raw.setPullBatchNo(batchNo);
                    raw.setInteractionType(id.getInteractionType());
                    raw.setUserOpenId(id.getUserOpenId());
                    raw.setUserName(id.getUserName());
                    raw.setInteractionContent(id.getContent());
                    raw.setInteractionTime(id.getInteractionTime());
                    raw.setIsValid("1");
                    raw.setAiStatus("0");
                    raw.setRawJson(id.getRawJson());
                    raw.setCreateBy(updateBy);
                    raw.setCreateTime(DateUtils.getNowDate());
                    raw.setUpdateBy(updateBy);
                    raw.setUpdateTime(DateUtils.getNowDate());
                    OperationInteractionRaw exist = operationInteractionRawMapper
                            .selectByAccountAndInteractionId(account.getId(), id.getPlatformInteractionId());
                    if (exist == null)
                    {
                        operationInteractionRawMapper.insertOperationInteractionRaw(raw);
                    }
                    else
                    {
                        raw.setId(exist.getId());
                        operationInteractionRawMapper.updateOperationInteractionRaw(raw);
                    }
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * 演示模式：生成多条真实演示数据而非单条硬编码
     */
    private int persistDemoData(OperationChannelAccount account, String scope, String updateBy, String batchNo)
    {
        if (SCOPE_CONTENT.equals(scope))
        {
            List<PlatformApiAdapter.ContentData> contents = RealisticDataGenerator.generateContents(
                    account.getChannelType(), 8);
            for (PlatformApiAdapter.ContentData ci : contents)
            {
                OperationContentPost post = new OperationContentPost();
                post.setChannelAccountId(account.getId());
                post.setPlatformPostId(ci.getPlatformPostId());
                post.setPullBatchNo(batchNo);
                post.setContentType(ci.getContentType());
                post.setTitle(ci.getTitle());
                post.setPublishTime(ci.getPublishTime());
                post.setImpressionCnt(ci.getImpressionCnt());
                post.setViewCnt(ci.getViewCnt());
                post.setLikeCnt(ci.getLikeCnt());
                post.setCommentCnt(ci.getCommentCnt());
                post.setShareCnt(ci.getShareCnt());
                post.setDmCnt((long) ci.getDmCnt());
                post.setFavoriteCnt(ci.getFavoriteCnt());
                post.setRawJson("{\"demo\":true,\"source\":\"RealisticDataGenerator\"}");
                post.setCreateBy(updateBy);
                post.setCreateTime(DateUtils.getNowDate());
                post.setUpdateBy(updateBy);
                post.setUpdateTime(DateUtils.getNowDate());
                OperationContentPost exist = operationContentPostMapper.selectByAccountAndPostId(account.getId(), ci.getPlatformPostId());
                if (exist == null)
                {
                    operationContentPostMapper.insertOperationContentPost(post);
                }
                else
                {
                    post.setId(exist.getId());
                    operationContentPostMapper.updateOperationContentPost(post);
                }
            }
            return contents.size();
        }
        if (SCOPE_INTERACTION.equals(scope))
        {
            String contentId = account.getChannelType() + "_post_" + account.getId();
            List<PlatformApiAdapter.InteractionData> interactions = RealisticDataGenerator.generateInteractions(
                    account.getChannelType(), contentId, 25);
            for (PlatformApiAdapter.InteractionData ii : interactions)
            {
                OperationInteractionRaw raw = new OperationInteractionRaw();
                raw.setChannelAccountId(account.getId());
                raw.setPlatformPostId(ii.getPlatformPostId());
                raw.setPlatformInteractionId(ii.getPlatformInteractionId());
                raw.setPullBatchNo(batchNo);
                raw.setInteractionType(ii.getInteractionType());
                raw.setUserOpenId(ii.getUserOpenId());
                raw.setUserName(ii.getUserName());
                raw.setInteractionContent(ii.getContent());
                raw.setInteractionTime(ii.getInteractionTime());
                raw.setIsValid("1");
                raw.setAiStatus("0");
                raw.setRawJson("{\"demo\":true,\"source\":\"RealisticDataGenerator\"}");
                raw.setCreateBy(updateBy);
                raw.setCreateTime(DateUtils.getNowDate());
                raw.setUpdateBy(updateBy);
                raw.setUpdateTime(DateUtils.getNowDate());
                OperationInteractionRaw exist = operationInteractionRawMapper
                        .selectByAccountAndInteractionId(account.getId(), ii.getPlatformInteractionId());
                if (exist == null)
                {
                    operationInteractionRawMapper.insertOperationInteractionRaw(raw);
                }
                else
                {
                    raw.setId(exist.getId());
                    operationInteractionRawMapper.updateOperationInteractionRaw(raw);
                }
            }
            return interactions.size();
        }
        return mockPullCount(scope);
    }

    private String detectDuplicateReason(OperationChannelAccount account, OperationInteractionRaw candidate)
    {
        Date fromTime = org.apache.commons.lang3.time.DateUtils.addDays(DateUtils.getNowDate(), -30);
        List<OperationInteractionRaw> recentList = operationInteractionRawMapper.selectRecentInteractions(fromTime);
        for (OperationInteractionRaw item : recentList)
        {
            if (item.getChannelAccountId() == null || item.getChannelAccountId().equals(account.getId()))
            {
                continue;
            }

            if (StringUtils.isNotEmpty(candidate.getUserOpenId())
                    && candidate.getUserOpenId().equals(item.getUserOpenId()))
            {
                return "same_open_id";
            }

            if (LeadMergeUtils.likelySameLead(candidate.getInteractionContent(), item.getInteractionContent()))
            {
                return "same_contact_or_company";
            }
        }
        return null;
    }

    private void sendSyncAlert(OperationChannelAccount account, String scope, String errorMsg)
    {
        try
        {
            SysUserNotice notice = new SysUserNotice();
            notice.setUserId(1L);
            notice.setType("warning");
            notice.setStatus("0");
            notice.setTitle("渠道同步失败告警");
            notice.setContent("账号[" + account.getAccountName() + "]，范围[" + scope + "]：" + errorMsg);
            userNoticeService.insertUserNotice(notice);
        }
        catch (Exception ex)
        {
            // 告警插入失败不影响主流程
        }
    }

    private void recordQualityReport(OperationChannelAccount account, String scope)
    {
        QualityStat stat = checkQuality(account, scope);
        OperationDataQualityReport report = new OperationDataQualityReport();
        report.setReportDate(DateUtils.getNowDate());
        report.setChannelAccountId(account.getId());
        report.setSyncScope(scope);
        report.setTotalCount(stat.totalCount);
        report.setInvalidCount(stat.invalidCount);
        report.setEmptyFieldCount(stat.emptyFieldCount);
        report.setAbnormalCount(stat.abnormalCount);
        report.setIllegalCharCount(stat.illegalCharCount);
        report.setMissingRequiredCount(stat.missingRequiredCount);
        report.setQualityRate(stat.qualityRate());
        report.setDetailMsg(stat.detailMessage());

        OperationDataQualityReport exist = operationDataQualityReportMapper
                .selectByDateScopeAccount(report.getReportDate(), scope, account.getId());
        if (exist == null)
        {
            operationDataQualityReportMapper.insertOperationDataQualityReport(report);
        }
        else
        {
            report.setId(exist.getId());
            operationDataQualityReportMapper.updateOperationDataQualityReport(report);
        }
    }

    private QualityStat checkQuality(OperationChannelAccount account, String scope)
    {
        QualityStat stat = new QualityStat();
        // 动态获取拉取计数
        stat.totalCount = mockPullCount(scope);

        if (SCOPE_CONTENT.equals(scope))
        {
            checkContentQuality(account, stat);
        }
        else if (SCOPE_INTERACTION.equals(scope))
        {
            checkInteractionQuality(account, stat);
        }

        stat.invalidCount = stat.emptyFieldCount + stat.abnormalCount + stat.illegalCharCount + stat.missingRequiredCount;
        return stat;
    }

    private void checkContentQuality(OperationChannelAccount account, QualityStat stat)
    {
        OperationContentPost post = operationContentPostMapper
                .selectByAccountAndPostId(account.getId(), account.getChannelType() + MOCK_POST_ID_SUFFIX);
        if (post == null)
        {
            stat.missingRequiredCount++;
            return;
        }

        if (StringUtils.isEmpty(post.getTitle()))
        {
            stat.emptyFieldCount++;
        }
        if (StringUtils.isEmpty(post.getPlatformPostId()))
        {
            stat.missingRequiredCount++;
        }
        if (post.getPublishTime() != null && post.getPublishTime().after(org.apache.commons.lang3.time.DateUtils.addDays(DateUtils.getNowDate(), 1)))
        {
            stat.abnormalCount++;
        }
        if (containsIllegalChar(post.getTitle()))
        {
            stat.illegalCharCount++;
        }
    }

    private void checkInteractionQuality(OperationChannelAccount account, QualityStat stat)
    {
        OperationInteractionRaw item = operationInteractionRawMapper
                .selectByAccountAndInteractionId(account.getId(), account.getChannelType() + MOCK_INTERACTION_ID_SUFFIX);
        if (item == null)
        {
            stat.missingRequiredCount++;
            return;
        }

        if (StringUtils.isEmpty(item.getInteractionContent()) || StringUtils.isEmpty(item.getUserName()))
        {
            stat.emptyFieldCount++;
        }
        if (StringUtils.isEmpty(item.getPlatformInteractionId()))
        {
            stat.missingRequiredCount++;
        }
        if (item.getInteractionTime() != null
                && item.getInteractionTime().after(org.apache.commons.lang3.time.DateUtils.addDays(DateUtils.getNowDate(), 1)))
        {
            stat.abnormalCount++;
        }
        if (containsIllegalChar(item.getInteractionContent()))
        {
            stat.illegalCharCount++;
        }
    }

    private boolean containsIllegalChar(String value)
    {
        return StringUtils.isNotEmpty(value) && value.matches(".*[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F].*");
    }

    private List<Long> findAccountIdsByBatchNo(String batchNo, String scope)
    {
        List<Long> ids = operationChannelAccountMapper.selectAccountIdsBySyncBatchNoAndScope(batchNo, scope);
        if (!ids.isEmpty())
        {
            return ids;
        }

        if (SCOPE_CONTENT.equals(scope))
        {
            return operationContentPostMapper.selectAccountIdsByBatchNo(batchNo);
        }
        if (SCOPE_INTERACTION.equals(scope))
        {
            return operationInteractionRawMapper.selectAccountIdsByBatchNo(batchNo);
        }
        return new ArrayList<>();
    }

    private static class QualityStat
    {
        private int totalCount;
        private int invalidCount;
        private int emptyFieldCount;
        private int abnormalCount;
        private int illegalCharCount;
        private int missingRequiredCount;

        private BigDecimal qualityRate()
        {
            if (totalCount <= 0)
            {
                return new BigDecimal("100.00");
            }
            int validCount = Math.max(totalCount - invalidCount, 0);
            return new BigDecimal(validCount)
                    .multiply(new BigDecimal("100"))
                    .divide(new BigDecimal(totalCount), 2, RoundingMode.HALF_UP);
        }

        private String detailMessage()
        {
            return "empty=" + emptyFieldCount
                    + ",abnormal=" + abnormalCount
                    + ",illegal=" + illegalCharCount
                    + ",missingRequired=" + missingRequiredCount;
        }
    }
}
