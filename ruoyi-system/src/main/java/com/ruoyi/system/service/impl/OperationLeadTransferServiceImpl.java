package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.OperationChannelAccount;
import com.ruoyi.system.domain.OperationCompanyProfile;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.domain.OperationLeadTransferSummary;
import com.ruoyi.system.domain.OperationLeadTransferAuditLog;
import com.ruoyi.system.mapper.OperationChannelAccountMapper;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.OperationCompanyProfileMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.mapper.OperationLeadTransferAuditLogMapper;
import com.ruoyi.system.service.IOperationLeadTransferService;

/**
 * 线索转客户Service实现
 *
 * @author 阿然
 */
@Service
public class OperationLeadTransferServiceImpl implements IOperationLeadTransferService
{
    private static final String VISIT_CHANNEL_DEFAULT = "operation_lead_transfer";
    private static final String STRATEGY_REGION = "region";
    private static final String STRATEGY_INDUSTRY = "industry";
    private static final String STRATEGY_LOAD = "load";
    private static final String PREVIEW_KEY_REGION = "region";
    private static final String PREVIEW_KEY_INDUSTRY = "industry";
    private static final String ACTION_CREATE = "create";
    private static final String ACTION_MERGE = "merge";
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private final OperationCompanyProfileMapper operationCompanyProfileMapper;
    private final CustomerInfoMapper customerInfoMapper;
    private final CustomerFollowRecordMapper customerFollowRecordMapper;
    private final OperationInteractionRawMapper operationInteractionRawMapper;
    private final OperationChannelAccountMapper operationChannelAccountMapper;
    private final OperationLeadTransferAuditLogMapper operationLeadTransferAuditLogMapper;

    public OperationLeadTransferServiceImpl(OperationCompanyProfileMapper operationCompanyProfileMapper,
        CustomerInfoMapper customerInfoMapper, CustomerFollowRecordMapper customerFollowRecordMapper,
        OperationInteractionRawMapper operationInteractionRawMapper,
        OperationChannelAccountMapper operationChannelAccountMapper,
        OperationLeadTransferAuditLogMapper operationLeadTransferAuditLogMapper)
    {
        this.operationCompanyProfileMapper = operationCompanyProfileMapper;
        this.customerInfoMapper = customerInfoMapper;
        this.customerFollowRecordMapper = customerFollowRecordMapper;
        this.operationInteractionRawMapper = operationInteractionRawMapper;
        this.operationChannelAccountMapper = operationChannelAccountMapper;
        this.operationLeadTransferAuditLogMapper = operationLeadTransferAuditLogMapper;
    }

    @Override
    public List<Map<String, Object>> listRecentAuditLogs(int limit)
    {
        int realLimit = limit <= 0 ? 100 : Math.min(limit, 1000);
        List<OperationLeadTransferAuditLog> logs = operationLeadTransferAuditLogMapper.selectRecentAuditList(realLimit);
        if (logs == null)
        {
            return Collections.emptyList();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (OperationLeadTransferAuditLog item : logs)
        {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("profileId", item.getProfileId());
            row.put("customerId", item.getCustomerId());
            row.put("actionType", item.getActionType());
            row.put("operatorId", item.getOperatorId());
            row.put("operatorName", item.getOperatorName());
            row.put("sourceChannel", item.getSourceChannel());
            row.put("sourceRemark", item.getSourceRemark());
            row.put("beforeData", item.getBeforeData());
            row.put("afterData", item.getAfterData());
            row.put("fieldChanges", item.getFieldChanges());
            row.put("createTime", item.getCreateTime());
            result.add(row);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> previewLeadTransfer(int limit)
    {
        int realLimit = limit <= 0 ? 100 : Math.min(limit, 500);
        List<OperationCompanyProfile> profiles = operationCompanyProfileMapper.selectRecentProfileList(realLimit);
        if (profiles == null)
        {
            profiles = new ArrayList<>();
        }

        List<Map<String, Object>> previewList = new ArrayList<>();
        for (OperationCompanyProfile profile : profiles)
        {
            String name = getCompanyName(profile);
            CustomerInfo existing = findExistingByName(name);
            LeadSourceMeta sourceMeta = resolveLeadSource(profile);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("profileId", profile.getId());
            item.put("companyName", name);
            item.put(PREVIEW_KEY_REGION, profile.getRegionHint());
            item.put(PREVIEW_KEY_INDUSTRY, profile.getIndustryHint());
            item.put("intention", mapIntention(profile.getConfidenceScore()));
            item.put("sourceChannel", sourceMeta.getVisitChannel());
            item.put("sourceRemark", sourceMeta.getSourceRemark());
            item.put("dedupStatus", existing == null ? ACTION_CREATE : ACTION_MERGE);
            item.put("customerId", existing == null ? null : existing.getId());
            item.put("confidenceScore", profile.getConfidenceScore());
            previewList.add(item);
        }
        return previewList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OperationLeadTransferSummary runLeadTransfer(int limit, boolean appendFollow, String assignStrategy,
        Long operatorId, String operator)
    {
        int realLimit = limit <= 0 ? 100 : Math.min(limit, 500);
        List<OperationCompanyProfile> profiles = operationCompanyProfileMapper.selectRecentProfileList(realLimit);
        if (profiles == null)
        {
            profiles = new ArrayList<>();
        }

        return executeTransfer(profiles, appendFollow, assignStrategy, operatorId, operator);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OperationLeadTransferSummary runLeadTransferQuick(Long profileId, Long operatorId, String operator)
    {
        OperationCompanyProfile profile = operationCompanyProfileMapper.selectProfileById(profileId);
        List<OperationCompanyProfile> profiles = new ArrayList<>();
        if (profile != null)
        {
            profiles.add(profile);
        }
        OperationLeadTransferSummary summary = executeTransfer(profiles, true, STRATEGY_LOAD, operatorId, operator);
        if (profile == null)
        {
            summary.setMessage("未找到可转化的企业画像");
        }
        else
        {
            summary.setMessage("已完成一键转客户，并自动写入来源与首条跟进");
        }
        return summary;
    }

    private OperationLeadTransferSummary executeTransfer(List<OperationCompanyProfile> profiles, boolean appendFollow,
        String assignStrategy, Long operatorId, String operator)
    {
        if (profiles == null)
        {
            profiles = new ArrayList<>();
        }

        int newCount = 0;
        int mergeCount = 0;
        int followCount = 0;
        Date now = new Date();
        for (OperationCompanyProfile profile : profiles)
        {
            String name = getCompanyName(profile);
            if (!StringUtils.hasText(name))
            {
                continue;
            }
            LeadSourceMeta sourceMeta = resolveLeadSource(profile);
            Assignee assignee = resolveAssignee(profile, assignStrategy, operatorId, operator);
            AuditContext auditContext = new AuditContext(operatorId, operator, sourceMeta);

            CustomerInfo existing = findExistingByName(name);
            if (existing == null)
            {
                CustomerInfo created = buildNewCustomer(profile, now, sourceMeta, assignee);
                customerInfoMapper.insertCustomerInfo(created);
                insertAuditLog(profile, created.getId(), ACTION_CREATE, auditContext, Collections.emptyMap(),
                    buildCustomerSnapshot(created));
                if (appendFollow)
                {
                    followCount += insertFollowRecord(created.getId(), operatorId, profile, true, now, sourceMeta,
                        assignee);
                }
                newCount++;
            }
            else
            {
                Map<String, Object> beforeSnapshot = buildCustomerSnapshot(existing);
                mergeCustomer(existing, profile, now, sourceMeta, assignee);
                customerInfoMapper.updateCustomerInfo(existing);
                insertAuditLog(profile, existing.getId(), ACTION_MERGE, auditContext,
                    beforeSnapshot, buildCustomerSnapshot(existing));
                if (appendFollow)
                {
                    followCount += insertFollowRecord(existing.getId(), operatorId, profile, false, now, sourceMeta,
                        assignee);
                }
                mergeCount++;
            }
        }

        OperationLeadTransferSummary summary = new OperationLeadTransferSummary();
        summary.setScanCount(profiles.size());
        summary.setNewCustomerCount(newCount);
        summary.setMergedCustomerCount(mergeCount);
        summary.setFollowRecordCount(followCount);
        String strategyLabel = mapStrategyLabel(assignStrategy);
        summary.setMessage((appendFollow ? "已执行新建/合并并追加跟进记录" : "已执行新建/合并（未追加跟进）")
            + "；分配策略=" + strategyLabel);
        return summary;
    }

    private void insertAuditLog(OperationCompanyProfile profile, Long customerId, String actionType,
        AuditContext auditContext, Map<String, Object> beforeData, Map<String, Object> afterData)
    {
        OperationLeadTransferAuditLog log = new OperationLeadTransferAuditLog();
        log.setProfileId(profile == null ? null : profile.getId());
        log.setCustomerId(customerId);
        log.setActionType(actionType);
        log.setOperatorId(auditContext.getOperatorId());
        log.setOperatorName(auditContext.getOperatorName());
        log.setSourceChannel(auditContext.getSourceMeta().getVisitChannel());
        log.setSourceRemark(auditContext.getSourceMeta().getSourceRemark());
        log.setBeforeData(toJson(beforeData));
        log.setAfterData(toJson(afterData));
        log.setFieldChanges(toJson(buildFieldChanges(beforeData, afterData)));
        log.setCreateTime(new Date());
        operationLeadTransferAuditLogMapper.insertOperationLeadTransferAuditLog(log);
    }

    private Map<String, Object> buildCustomerSnapshot(CustomerInfo customer)
    {
        if (customer == null)
        {
            return Collections.emptyMap();
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("customerName", customer.getCustomerName());
        data.put(PREVIEW_KEY_REGION, customer.getRegion());
        data.put("industryType", customer.getIndustryType());
        data.put("intention", customer.getIntention());
        data.put("visitChannel", customer.getVisitChannel());
        data.put("ownerId", customer.getOwnerId());
        data.put("ownerName", customer.getOwnerName());
        data.put("follower", customer.getFollower());
        data.put("customerSituation", customer.getCustomerSituation());
        return data;
    }

    private Map<String, Map<String, Object>> buildFieldChanges(Map<String, Object> beforeData,
        Map<String, Object> afterData)
    {
        Map<String, Map<String, Object>> changes = new LinkedHashMap<>();
        Map<String, Object> before = beforeData == null ? Collections.emptyMap() : beforeData;
        Map<String, Object> after = afterData == null ? Collections.emptyMap() : afterData;
        Map<String, Object> all = new HashMap<>();
        all.putAll(before);
        all.putAll(after);
        for (String key : all.keySet())
        {
            Object oldValue = before.get(key);
            Object newValue = after.get(key);
            if (isSameValue(oldValue, newValue))
            {
                continue;
            }
            Map<String, Object> pair = new LinkedHashMap<>();
            pair.put("before", oldValue);
            pair.put("after", newValue);
            changes.put(key, pair);
        }
        return changes;
    }

    private boolean isSameValue(Object left, Object right)
    {
        if (left == null && right == null)
        {
            return true;
        }
        if (left == null || right == null)
        {
            return false;
        }
        return String.valueOf(left).equals(String.valueOf(right));
    }

    private String toJson(Object value)
    {
        try
        {
            return JSON_MAPPER.writeValueAsString(value);
        }
        catch (JsonProcessingException ex)
        {
            return "{}";
        }
    }

    private CustomerInfo buildNewCustomer(OperationCompanyProfile profile, Date now, LeadSourceMeta sourceMeta,
        Assignee assignee)
    {
        CustomerInfo customer = new CustomerInfo();
        customer.setCustomerName(getCompanyName(profile));
        customer.setRegion(profile.getRegionHint());
        customer.setIndustryType(profile.getIndustryHint());
        customer.setCompanyAddress(profile.getRegionHint());
        customer.setCustomerStatus(resolveCustomerStatus(profile.getConfidenceScore()));
        customer.setIntention(mapIntention(profile.getConfidenceScore()));
        customer.setVisitChannel(sourceMeta.getVisitChannel());
        customer.setVisitDate(now);
        customer.setOwnerId(assignee.getOwnerId());
        customer.setOwnerName(assignee.getOwnerName());
        customer.setFollower(assignee.getOwnerName());
        customer.setCustomerSituation(buildSituation(profile, true, sourceMeta, assignee));
        customer.setLastFollowTime(now);
        customer.setNextFollowTime(now);
        customer.setIsInPool(0);
        return customer;
    }

    private void mergeCustomer(CustomerInfo customer, OperationCompanyProfile profile, Date now, LeadSourceMeta sourceMeta,
        Assignee assignee)
    {
        if (!StringUtils.hasText(customer.getRegion()) && StringUtils.hasText(profile.getRegionHint()))
        {
            customer.setRegion(profile.getRegionHint());
        }
        if (!StringUtils.hasText(customer.getIndustryType()) && StringUtils.hasText(profile.getIndustryHint()))
        {
            customer.setIndustryType(profile.getIndustryHint());
        }
        if (!StringUtils.hasText(customer.getCompanyAddress()) && StringUtils.hasText(profile.getRegionHint()))
        {
            customer.setCompanyAddress(profile.getRegionHint());
        }
        if (!StringUtils.hasText(customer.getIntention()))
        {
            customer.setIntention(mapIntention(profile.getConfidenceScore()));
        }
        if (!StringUtils.hasText(customer.getCustomerSituation()))
        {
            customer.setCustomerSituation(buildSituation(profile, false, sourceMeta, assignee));
        }
        if (!StringUtils.hasText(customer.getVisitChannel()))
        {
            customer.setVisitChannel(sourceMeta.getVisitChannel());
        }
        if (customer.getVisitDate() == null)
        {
            customer.setVisitDate(now);
        }
        if (customer.getOwnerId() == null)
        {
            customer.setOwnerId(assignee.getOwnerId());
            customer.setOwnerName(assignee.getOwnerName());
        }
        if (!StringUtils.hasText(customer.getFollower()))
        {
            customer.setFollower(assignee.getOwnerName());
        }
        customer.setLastFollowTime(now);
    }

    private int insertFollowRecord(Long customerId, Long operatorId, OperationCompanyProfile profile, boolean created,
        Date now, LeadSourceMeta sourceMeta, Assignee assignee)
    {
        CustomerFollowRecord followRecordEntity = new CustomerFollowRecord();
        followRecordEntity.setCustomerId(customerId);
        followRecordEntity.setFollowType(2);
        followRecordEntity.setFollowTime(now);
        followRecordEntity.setFollowBy(operatorId);
        followRecordEntity.setCustomerSituation(buildSituation(profile, created, sourceMeta, assignee));
        String action = created ? "新建客户并创建首条跟进记录" : "命中同名客户，执行资料补全与跟进追加";
        followRecordEntity.setFollowContent(action + "；来源=" + sourceMeta.getVisitChannel() + "；负责人="
            + assignee.getOwnerName());
        return customerFollowRecordMapper.insertCustomerFollowRecord(followRecordEntity) > 0 ? 1 : 0;
    }

    private String buildSituation(OperationCompanyProfile profile, boolean created, LeadSourceMeta sourceMeta,
        Assignee assignee)
    {
        StringBuilder sb = new StringBuilder();
        sb.append(created ? "【线索转客户-新建】" : "【线索转客户-合并】");
        sb.append(getCompanyName(profile));
        sb.append("；地区=").append(defaultText(profile.getRegionHint()));
        sb.append("；行业=").append(defaultText(profile.getIndustryHint()));
        sb.append("；置信度=").append(profile.getConfidenceScore() == null ? "-" : profile.getConfidenceScore());
        sb.append("；风险=").append(defaultText(profile.getRiskLevel()));
        sb.append("；来源=").append(defaultText(sourceMeta.getVisitChannel()));
        sb.append("；备注=").append(defaultText(sourceMeta.getSourceRemark()));
        sb.append("；负责人=").append(defaultText(assignee.getOwnerName()));
        return sb.toString();
    }

    private Assignee resolveAssignee(OperationCompanyProfile profile, String assignStrategy, Long operatorId,
        String operator)
    {
        Long ownerId = null;
        String strategy = normalizeStrategy(assignStrategy);
        if (STRATEGY_REGION.equals(strategy) && StringUtils.hasText(profile.getRegionHint()))
        {
            ownerId = customerInfoMapper.selectTopOwnerIdByRegion(profile.getRegionHint());
        }
        else if (STRATEGY_INDUSTRY.equals(strategy) && StringUtils.hasText(profile.getIndustryHint()))
        {
            ownerId = customerInfoMapper.selectTopOwnerIdByIndustry(profile.getIndustryHint());
        }
        if (ownerId == null)
        {
            ownerId = customerInfoMapper.selectLeastLoadedOwnerId();
        }
        if (ownerId == null)
        {
            return new Assignee(operatorId, operator);
        }
        String ownerName = customerInfoMapper.selectOwnerNameByOwnerId(ownerId);
        if (!StringUtils.hasText(ownerName))
        {
            ownerName = operator;
        }
        return new Assignee(ownerId, ownerName);
    }

    private String normalizeStrategy(String assignStrategy)
    {
        if (!StringUtils.hasText(assignStrategy))
        {
            return STRATEGY_LOAD;
        }
        String strategy = assignStrategy.trim().toLowerCase();
        if (STRATEGY_REGION.equals(strategy) || STRATEGY_INDUSTRY.equals(strategy) || STRATEGY_LOAD.equals(strategy))
        {
            return strategy;
        }
        return STRATEGY_LOAD;
    }

    private String mapStrategyLabel(String assignStrategy)
    {
        String strategy = normalizeStrategy(assignStrategy);
        if (STRATEGY_REGION.equals(strategy))
        {
            return "按区域";
        }
        if (STRATEGY_INDUSTRY.equals(strategy))
        {
            return "按行业";
        }
        return "按负载均衡";
    }

    private LeadSourceMeta resolveLeadSource(OperationCompanyProfile profile)
    {
        String visitChannel = VISIT_CHANNEL_DEFAULT;
        String sourceRemark = "线索来源信息未识别";
        if (profile == null || profile.getLatestInteractionId() == null)
        {
            return new LeadSourceMeta(visitChannel, sourceRemark);
        }

        OperationInteractionRaw interaction = operationInteractionRawMapper
            .selectOperationInteractionRawById(profile.getLatestInteractionId());
        if (interaction == null)
        {
            return new LeadSourceMeta(visitChannel, sourceRemark);
        }

        String channelType = null;
        String accountName = null;
        if (interaction.getChannelAccountId() != null)
        {
            OperationChannelAccount account = operationChannelAccountMapper
                .selectOperationChannelAccountById(interaction.getChannelAccountId());
            if (account != null)
            {
                channelType = account.getChannelType();
                accountName = account.getAccountName();
            }
        }

        visitChannel = buildVisitChannel(channelType, accountName);
        String interactionType = defaultText(interaction.getInteractionType());
        String interactionId = defaultText(interaction.getPlatformInteractionId());
        sourceRemark = "来源渠道=" + visitChannel + "，互动类型=" + interactionType + "，平台互动ID=" + interactionId;
        return new LeadSourceMeta(visitChannel, sourceRemark);
    }

    private String buildVisitChannel(String channelType, String accountName)
    {
        String channelLabel = mapChannelLabel(channelType);
        if (!StringUtils.hasText(accountName))
        {
            return channelLabel;
        }
        return channelLabel + "-" + accountName;
    }

    private String mapChannelLabel(String channelType)
    {
        if ("wechat_mp".equals(channelType))
        {
            return "微信公众号";
        }
        if ("wechat_video".equals(channelType))
        {
            return "微信视频号";
        }
        if ("douyin".equals(channelType))
        {
            return "抖音";
        }
        return VISIT_CHANNEL_DEFAULT;
    }

    private String getCompanyName(OperationCompanyProfile profile)
    {
        return StringUtils.hasText(profile.getCompanyNameStd()) ? profile.getCompanyNameStd() : profile.getCompanyName();
    }

    private CustomerInfo findExistingByName(String name)
    {
        if (!StringUtils.hasText(name))
        {
            return null;
        }
        CustomerInfo query = new CustomerInfo();
        query.setCustomerName(name);
        List<CustomerInfo> list = customerInfoMapper.selectCustomerInfoList(query);
        if (list == null)
        {
            return null;
        }
        for (CustomerInfo item : list)
        {
            if (name.equals(item.getCustomerName()))
            {
                return item;
            }
        }
        return null;
    }

    private String mapIntention(BigDecimal confidenceScore)
    {
        double score = confidenceScore == null ? 0.6D : confidenceScore.doubleValue();
        if (score >= 0.85D)
        {
            return "A类客户";
        }
        if (score >= 0.7D)
        {
            return "B类客户";
        }
        if (score >= 0.55D)
        {
            return "C类客户";
        }
        return "D类客户";
    }

    private Integer resolveCustomerStatus(BigDecimal confidenceScore)
    {
        String intention = mapIntention(confidenceScore);
        return ("A类客户".equals(intention) || "B类客户".equals(intention)) ? 1 : 0;
    }

    private String defaultText(String value)
    {
        return StringUtils.hasText(value) ? value : "待补全";
    }

    private static class LeadSourceMeta
    {
        private final String visitChannel;

        private final String sourceRemark;

        LeadSourceMeta(String visitChannel, String sourceRemark)
        {
            this.visitChannel = visitChannel;
            this.sourceRemark = sourceRemark;
        }

        public String getVisitChannel()
        {
            return visitChannel;
        }

        public String getSourceRemark()
        {
            return sourceRemark;
        }
    }

    private static class Assignee
    {
        private final Long ownerId;

        private final String ownerName;

        Assignee(Long ownerId, String ownerName)
        {
            this.ownerId = ownerId;
            this.ownerName = ownerName;
        }

        public Long getOwnerId()
        {
            return ownerId;
        }

        public String getOwnerName()
        {
            return ownerName;
        }
    }

    private static class AuditContext
    {
        private final Long operatorId;

        private final String operatorName;

        private final LeadSourceMeta sourceMeta;

        AuditContext(Long operatorId, String operatorName, LeadSourceMeta sourceMeta)
        {
            this.operatorId = operatorId;
            this.operatorName = operatorName;
            this.sourceMeta = sourceMeta;
        }

        public Long getOperatorId()
        {
            return operatorId;
        }

        public String getOperatorName()
        {
            return operatorName;
        }

        public LeadSourceMeta getSourceMeta()
        {
            return sourceMeta;
        }
    }
}
