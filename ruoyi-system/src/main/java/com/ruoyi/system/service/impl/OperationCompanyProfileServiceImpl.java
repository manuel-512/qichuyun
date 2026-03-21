package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.OperationCompanyProfile;
import com.ruoyi.system.domain.OperationCompanyProfileRunSummary;
import com.ruoyi.system.domain.OperationCompanyProfileThirdSyncSummary;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.mapper.OperationCompanyProfileMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.service.IOperationCompanyProfileService;
import com.ruoyi.system.service.IEnterpriseInfoService;
import com.ruoyi.system.utils.AiCompanyProfileUtils;
import com.ruoyi.system.utils.AiCompanyThirdPartyMockClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 企业画像Service实现
 *
 * @author 阿然
 */
@Service
public class OperationCompanyProfileServiceImpl implements IOperationCompanyProfileService
{
    private static final Logger log = LoggerFactory.getLogger(OperationCompanyProfileServiceImpl.class);

    private static final Pattern CAPITAL_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");

    private static final String SCALE_PENDING = "规模待补全";

    private final OperationInteractionRawMapper operationInteractionRawMapper;
    private final OperationCompanyProfileMapper operationCompanyProfileMapper;
    private final IEnterpriseInfoService enterpriseInfoService;

    public OperationCompanyProfileServiceImpl(OperationInteractionRawMapper operationInteractionRawMapper,
        OperationCompanyProfileMapper operationCompanyProfileMapper,
        IEnterpriseInfoService enterpriseInfoService)
    {
        this.operationInteractionRawMapper = operationInteractionRawMapper;
        this.operationCompanyProfileMapper = operationCompanyProfileMapper;
        this.enterpriseInfoService = enterpriseInfoService;
    }

    @Override
    public OperationCompanyProfileRunSummary runCompanyRecognize(int limit, String operator)
    {
        int realLimit = limit <= 0 ? 200 : Math.min(limit, 2000);
        List<OperationInteractionRaw> sourceList = operationInteractionRawMapper.selectRecentReviewedList(realLimit);
        if (sourceList == null)
        {
            sourceList = new ArrayList<>();
        }

        int extractCount = 0;
        int upsertCount = 0;
        Date now = DateUtils.getNowDate();
        for (OperationInteractionRaw item : sourceList)
        {
            int[] result = processInteraction(item, operator, now);
            extractCount += result[0];
            upsertCount += result[1];
        }

        OperationCompanyProfileRunSummary summary = new OperationCompanyProfileRunSummary();
        summary.setScanCount(sourceList.size());
        summary.setExtractCount(extractCount);
        summary.setUpsertCount(upsertCount);
        return summary;
    }

    @Override
    public List<OperationCompanyProfile> listRecentProfiles(int limit)
    {
        int realLimit = limit <= 0 ? 50 : Math.min(limit, 500);
        List<OperationCompanyProfile> list = operationCompanyProfileMapper.selectRecentProfileList(realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public Long countProfiles()
    {
        Long count = operationCompanyProfileMapper.countProfiles();
        return count == null ? 0L : count;
    }

    @Override
    public boolean verifyThirdApiAuth(String accessToken)
    {
        // 优先使用真实API验证
        if (enterpriseInfoService != null && enterpriseInfoService.isAvailable())
        {
            return enterpriseInfoService.validateToken(accessToken);
        }
        // 回退到原始Mock验证
        return AiCompanyThirdPartyMockClient.validateToken(accessToken);
    }

    @Override
    public OperationCompanyProfileThirdSyncSummary runThirdInfoSync(int limit, boolean includeRisk, String accessToken,
        String operator)
    {
        OperationCompanyProfileThirdSyncSummary summary = new OperationCompanyProfileThirdSyncSummary();
        summary.setIncludeRisk(includeRisk);
        if (!verifyThirdApiAuth(accessToken))
        {
            return buildAuthFailedSummary(summary);
        }

        int realLimit = limit <= 0 ? 100 : Math.min(limit, 500);
        List<OperationCompanyProfile> profiles = operationCompanyProfileMapper.selectRecentProfileList(realLimit);
        if (profiles == null)
        {
            profiles = new ArrayList<>();
        }

        int[] counts = new int[] {0, 0};
        Date now = DateUtils.getNowDate();
        for (OperationCompanyProfile profile : profiles)
        {
            syncSingleProfile(profile, includeRisk, operator, now, counts);
        }

        summary.setScanCount(profiles.size());
        summary.setSuccessCount(counts[0]);
        summary.setFailCount(counts[1]);
        summary.setMessage(includeRisk ? "工商+风险信息同步完成" : "工商信息同步完成");
        return summary;
    }

    private OperationCompanyProfileThirdSyncSummary buildAuthFailedSummary(OperationCompanyProfileThirdSyncSummary summary)
    {
        summary.setScanCount(0);
        summary.setSuccessCount(0);
        summary.setFailCount(0);
        summary.setMessage("第三方接口鉴权失败，请检查访问令牌");
        return summary;
    }

    private void syncSingleProfile(OperationCompanyProfile profile, boolean includeRisk, String operator, Date now,
        int[] counts)
    {
        String companyName = resolveCompanyName(profile);
        if (!StringUtils.hasText(companyName))
        {
            counts[1]++;
            return;
        }

        try
        {
            OperationCompanyProfile remote = null;

            // 优先使用真实企业信息API
            if (enterpriseInfoService != null && enterpriseInfoService.isAvailable())
            {
                try
                {
                    remote = enterpriseInfoService.queryByName(companyName, includeRisk);
                    if (remote != null)
                    {
                        log.info("企业信息API查询成功 company={}", companyName);
                    }
                }
                catch (Exception apiEx)
                {
                    log.warn("企业信息API查询失败，回退到Mock company={}: {}", companyName, apiEx.getMessage());
                }
            }

            // 回退到Mock客户端
            if (remote == null)
            {
                remote = AiCompanyThirdPartyMockClient.fetch(companyName, includeRisk);
            }

            OperationCompanyProfile update = buildThirdSuccessUpdate(profile.getId(), remote, includeRisk, operator, now);
            counts[0] += operationCompanyProfileMapper.updateThirdPartyInfo(update) > 0 ? 1 : 0;
        }
        catch (Exception ex)
        {
            operationCompanyProfileMapper.updateThirdPartyInfo(buildThirdFailedUpdate(profile.getId(), operator, now));
            counts[1]++;
        }
    }

    private String resolveCompanyName(OperationCompanyProfile profile)
    {
        return StringUtils.hasText(profile.getCompanyNameStd()) ? profile.getCompanyNameStd() : profile.getCompanyName();
    }

    private OperationCompanyProfile buildThirdSuccessUpdate(Long id, OperationCompanyProfile remote, boolean includeRisk,
        String operator, Date now)
    {
        OperationCompanyProfile update = new OperationCompanyProfile();
        update.setId(id);
        update.setThirdSource(remote.getThirdSource());
        update.setThirdSyncStatus("1");
        update.setThirdSyncTime(now);
        update.setCreditCode(remote.getCreditCode());
        update.setLegalPerson(remote.getLegalPerson());
        update.setEstablishDate(remote.getEstablishDate());
        update.setRegisterStatus(remote.getRegisterStatus());
        update.setRegisteredCapital(remote.getRegisteredCapital());
        update.setEnterpriseType(remote.getEnterpriseType());
        if (includeRisk)
        {
            update.setRiskLevel(remote.getRiskLevel());
            update.setRiskTags(remote.getRiskTags());
        }
        update.setUpdateBy(operator);
        update.setUpdateTime(now);
        return update;
    }

    private OperationCompanyProfile buildThirdFailedUpdate(Long id, String operator, Date now)
    {
        OperationCompanyProfile failed = new OperationCompanyProfile();
        failed.setId(id);
        failed.setThirdSyncStatus("2");
        failed.setThirdSyncTime(now);
        failed.setUpdateBy(operator);
        failed.setUpdateTime(now);
        return failed;
    }

    @Override
    public Long countThirdSyncSuccess()
    {
        Long count = operationCompanyProfileMapper.countByThirdSyncStatus("1");
        return count == null ? 0L : count;
    }

    @Override
    public Long countThirdSyncFailed()
    {
        Long count = operationCompanyProfileMapper.countByThirdSyncStatus("2");
        return count == null ? 0L : count;
    }

    @Override
    public Map<String, Object> getProfileAggregateCard(Long profileId)
    {
        OperationCompanyProfile profile = profileId == null ? pickLatestProfile() : operationCompanyProfileMapper.selectProfileById(profileId);
        if (profile == null)
        {
            return Collections.emptyMap();
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("profileId", profile.getId());
        data.put("companyName", profile.getCompanyName());
        data.put("companyNameStd", profile.getCompanyNameStd());
        data.put("creditCode", profile.getCreditCode());
        data.put("legalPerson", profile.getLegalPerson());
        data.put("registerStatus", profile.getRegisterStatus());
        data.put("enterpriseType", profile.getEnterpriseType());
        data.put("registeredCapital", profile.getRegisteredCapital());
        data.put("regionHint", profile.getRegionHint());
        data.put("industryHint", profile.getIndustryHint());
        data.put("riskLevel", profile.getRiskLevel());
        data.put("riskTags", profile.getRiskTags());
        data.put("scaleTag", calcScaleTag(profile.getRegisteredCapital()));
        data.put("industryTag", defaultTag(profile.getIndustryHint(), "行业待补全"));
        data.put("regionTag", defaultTag(profile.getRegionHint(), "区域待补全"));
        data.put("riskTag", defaultTag(profile.getRiskLevel(), "风险待评估"));
        data.put("completeness", buildCompleteness(profile));
        return data;
    }

    @Override
    public Map<String, Object> getProfileTagSummary(int limit)
    {
        int realLimit = limit <= 0 ? 200 : Math.min(limit, 1000);
        List<OperationCompanyProfile> profiles = operationCompanyProfileMapper.selectRecentProfileList(realLimit);
        if (profiles == null)
        {
            profiles = new ArrayList<>();
        }

        Map<String, Integer> scaleCounter = new LinkedHashMap<>();
        Map<String, Integer> industryCounter = new LinkedHashMap<>();
        Map<String, Integer> regionCounter = new LinkedHashMap<>();
        double totalScore = 0D;
        for (OperationCompanyProfile profile : profiles)
        {
            mergeCount(scaleCounter, calcScaleTag(profile.getRegisteredCapital()));
            mergeCount(industryCounter, defaultTag(profile.getIndustryHint(), "行业待补全"));
            mergeCount(regionCounter, defaultTag(profile.getRegionHint(), "区域待补全"));
            Map<String, Object> completeness = buildCompleteness(profile);
            Object score = completeness.get("score");
            if (score instanceof Number)
            {
                totalScore += ((Number) score).doubleValue();
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sampleCount", profiles.size());
        data.put("avgCompleteness", profiles.isEmpty() ? 0D : round2(totalScore / profiles.size()));
        data.put("scaleTags", toTagItems(scaleCounter));
        data.put("industryTags", toTagItems(industryCounter));
        data.put("regionTags", toTagItems(regionCounter));
        return data;
    }

    private int[] processInteraction(OperationInteractionRaw item, String operator, Date now)
    {
        if (!"pass".equals(item.getReviewResult()))
        {
            return new int[] {0, 0};
        }
        String text = getRecognizeText(item);
        if (text == null || text.isEmpty())
        {
            return new int[] {0, 0};
        }

        List<String> names = AiCompanyProfileUtils.extractCompanyNames(text);
        if (names.isEmpty())
        {
            return new int[] {0, 0};
        }

        return saveProfiles(item, names, text, operator, now);
    }

    private String getRecognizeText(OperationInteractionRaw item)
    {
        String text = item.getCleanContent();
        if (text == null || text.isEmpty())
        {
            text = item.getInteractionContent();
        }
        return text;
    }

    private int[] saveProfiles(OperationInteractionRaw item, List<String> names, String text, String operator, Date now)
    {
        int extractCount = 0;
        int upsertCount = 0;
        String regionHint = AiCompanyProfileUtils.detectRegionHint(text);
        String industryHint = AiCompanyProfileUtils.detectIndustryHint(text, item.getIndustryTags());
        for (String name : names)
        {
            extractCount++;
            OperationCompanyProfile profile = buildProfile(item, name, regionHint, industryHint, operator, now);
            upsertCount += operationCompanyProfileMapper.upsertProfile(profile) > 0 ? 1 : 0;
        }
        return new int[] {extractCount, upsertCount};
    }

    private OperationCompanyProfile buildProfile(OperationInteractionRaw item, String name, String regionHint,
        String industryHint, String operator, Date now)
    {
        OperationCompanyProfile profile = new OperationCompanyProfile();
        profile.setCompanyName(name);
        profile.setCompanyNameStd(AiCompanyProfileUtils.normalizeCompanyName(name));
        profile.setRegionHint(regionHint);
        profile.setIndustryHint(industryHint);
        profile.setDisambiguationStatus(AiCompanyProfileUtils.calcDisambiguationStatus(name, regionHint));
        profile.setSourceCount(1);
        profile.setLatestInteractionId(item.getId());
        profile.setConfidenceScore(AiCompanyProfileUtils.calcConfidence(name, regionHint, industryHint));
        profile.setCreateBy(operator);
        profile.setCreateTime(now);
        profile.setUpdateBy(operator);
        profile.setUpdateTime(now);
        profile.setRemark("from_interaction:" + item.getId());
        return profile;
    }

    private OperationCompanyProfile pickLatestProfile()
    {
        List<OperationCompanyProfile> list = operationCompanyProfileMapper.selectRecentProfileList(1);
        return (list == null || list.isEmpty()) ? null : list.get(0);
    }

    private Map<String, Object> buildCompleteness(OperationCompanyProfile profile)
    {
        List<String> missing = new ArrayList<>();
        int total = 9;
        int filled = 0;

        filled += checkAndMark(StringUtils.hasText(profile.getCompanyNameStd()), "标准企业名", missing);
        filled += checkAndMark(StringUtils.hasText(profile.getRegionHint()), "区域", missing);
        filled += checkAndMark(StringUtils.hasText(profile.getIndustryHint()), "行业", missing);
        filled += checkAndMark(StringUtils.hasText(profile.getCreditCode()), "统一信用代码", missing);
        filled += checkAndMark(StringUtils.hasText(profile.getLegalPerson()), "法人", missing);
        filled += checkAndMark(StringUtils.hasText(profile.getRegisterStatus()), "登记状态", missing);
        filled += checkAndMark(StringUtils.hasText(profile.getEnterpriseType()), "企业类型", missing);
        filled += checkAndMark(StringUtils.hasText(profile.getRegisteredCapital()), "注册资本", missing);
        filled += checkAndMark(StringUtils.hasText(profile.getRiskLevel()), "风险等级", missing);

        double score = round2((filled * 100.0D) / total);
        String level;
        if (score >= 80)
        {
            level = "高";
        }
        else if (score >= 60)
        {
            level = "中";
        }
        else
        {
            level = "低";
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("filled", filled);
        data.put("total", total);
        data.put("score", score);
        data.put("level", level);
        data.put("missingFields", missing);
        return data;
    }

    private int checkAndMark(boolean hasValue, String fieldName, List<String> missing)
    {
        if (hasValue)
        {
            return 1;
        }
        missing.add(fieldName);
        return 0;
    }

    private String calcScaleTag(String registeredCapital)
    {
        if (!StringUtils.hasText(registeredCapital))
        {
            return SCALE_PENDING;
        }
        Matcher matcher = CAPITAL_PATTERN.matcher(registeredCapital);
        if (!matcher.find())
        {
            return SCALE_PENDING;
        }
        double capital;
        try
        {
            capital = Double.parseDouble(matcher.group(1));
        }
        catch (NumberFormatException ex)
        {
            return SCALE_PENDING;
        }
        if (capital < 100D)
        {
            return "小微";
        }
        if (capital < 500D)
        {
            return "中型";
        }
        return "大型";
    }

    private String defaultTag(String value, String fallback)
    {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private void mergeCount(Map<String, Integer> counter, String tag)
    {
        counter.put(tag, counter.getOrDefault(tag, 0) + 1);
    }

    private List<Map<String, Object>> toTagItems(Map<String, Integer> counter)
    {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counter.entrySet())
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("tag", entry.getKey());
            item.put("count", entry.getValue());
            list.add(item);
        }
        return list;
    }

    private double round2(double val)
    {
        return Math.round(val * 100.0D) / 100.0D;
    }
}
