package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.http.HttpUtils;
import com.ruoyi.system.domain.FactoryLead;
import com.ruoyi.system.domain.FactoryLeadProfile;
import com.ruoyi.system.domain.FactoryLeadTask;
import com.ruoyi.system.domain.FactoryPoiCache;
import com.ruoyi.system.domain.FactoryScanCoverage;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.dto.FactoryLeadProfileParseRequest;
import com.ruoyi.system.domain.dto.FactoryLeadScanRequest;
import com.ruoyi.system.domain.dto.FactoryLeadScanResult;
import com.ruoyi.system.mapper.FactoryLeadMapper;
import com.ruoyi.system.mapper.FactoryLeadProfileMapper;
import com.ruoyi.system.mapper.FactoryLeadTaskMapper;
import com.ruoyi.system.mapper.FactoryPoiCacheMapper;
import com.ruoyi.system.mapper.FactoryScanCoverageMapper;
import com.ruoyi.system.service.IFactoryLeadService;
import com.ruoyi.system.service.agent.IAgentLlmGateway;

/**
 * 厂房获客服务实现
 */
@Service
public class FactoryLeadServiceImpl implements IFactoryLeadService
{
    private static final int DEFAULT_PAGES_PER_KEYWORD = 20;
    private static final int MAX_PAGES_PER_KEYWORD = 50;
    private static final int MAX_KEYWORDS_PER_SCAN = 120;
    private static final int MAX_LEADS_PER_TASK = 5000;
    private static final long AMAP_MIN_INTERVAL_MILLIS = 2500L;
    private static final int AMAP_MAX_RETRY = 4;
    private static final Pattern LEGAL_COMPANY_NAME_PATTERN = Pattern.compile("公司|有限|股份|集团|厂|制造|实业|科技|工业|产业|机械|金属|汽配|汽车|物流|仓储|供应链|电子|电气|设备|材料");
    private static final Pattern AMAP_COMPANY_TYPE_PATTERN = Pattern.compile("公司企业|公司|工厂|厂矿|产业园|工业园|园区|物流|仓储");
    private static final Pattern CONSUMER_POI_TYPE_PATTERN = Pattern.compile("购物|餐饮|住宿|生活服务|商务住宅|金融保险|医疗|学校|科教|汽车销售|汽车维修|摩托车|体育休闲|公共设施");
    private static final Pattern SHOP_NAME_PATTERN = Pattern.compile("超市|便利店|商店|门店|店$|餐厅|饭店|酒店|宾馆|民宿|诊所|药房|药店|学校|学院|银行|支行|营业厅|营业部|加油站|停车场|彩票|维修|汽修|洗车|美容|养生|足浴|棋牌|网吧|KTV|茶楼|烟酒|副食|小吃|快餐|面馆|粉店|商行|经营部|批发部|经销部|销售部|服务部|服务中心|门市部|个体");
    private static final Pattern INCLUDE_COMPANY_PATTERN = Pattern.compile("公司|厂|工厂|制造|科技|工业|实业|机械|金属|汽配|汽车|物流|仓储|供应链|设备|电气|电子|五金");
    private static final Pattern EXCLUDE_SHOP_PATTERN = Pattern.compile("超市|便利店|餐馆|饭店|酒店|诊所|药房|学校|银行|营业厅|加油站|停车场|彩票站|彩票|维修店|门市|经营部|商行|批发部");

    private final Object amapThrottleLock = new Object();
    private long lastAmapRequestAt = 0L;

    @Value("${factory-leads.amap-key:${AMAP_KEY:}}")
    private String amapKey;

    @Autowired
    private FactoryLeadTaskMapper taskMapper;

    @Autowired
    private FactoryLeadMapper leadMapper;

    @Autowired
    private FactoryLeadProfileMapper profileMapper;

    @Autowired
    private FactoryPoiCacheMapper poiCacheMapper;

    @Autowired
    private FactoryScanCoverageMapper coverageMapper;

    @Autowired
    private IAgentLlmGateway agentLlmGateway;

    @Override
    public FactoryLeadScanResult scan(FactoryLeadScanRequest request, Long userId, String userName)
    {
        validateScanRequest(request);
        FactoryLeadTask task = buildTask(request, userId, userName);
        taskMapper.insertFactoryLeadTask(task);

        CompletableFuture.runAsync(() -> runScanTask(task, request));

        FactoryLeadScanResult result = new FactoryLeadScanResult();
        result.setTask(task);
        result.setRows(new ArrayList<>());
        return result;
    }

    @Override
    public FactoryLeadTask selectTaskById(Long id)
    {
        return taskMapper.selectFactoryLeadTaskById(id);
    }

    @Override
    public List<FactoryLeadTask> selectTaskList(FactoryLeadTask task)
    {
        return taskMapper.selectFactoryLeadTaskList(task);
    }

    @Override
    public List<FactoryLead> selectLeadList(FactoryLead lead)
    {
        return leadMapper.selectFactoryLeadList(lead);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactoryLead analyzeLead(Long leadId)
    {
        FactoryLead lead = leadMapper.selectFactoryLeadById(leadId);
        if (lead == null)
        {
            throw new ServiceException("企业线索不存在");
        }

        AgentLlmRequest request = new AgentLlmRequest();
        request.setScenario("factory_lead_analysis");
        request.setJsonMode(true);
        request.setMaxTokens(900);
        request.setTemperature(0.2D);
        request.setSystemPrompt("你是厂房招商获客AI，只能基于已给出的地图POI信息做低成本初筛，不要编造联系人和电话。");
        request.setUserPrompt(buildAnalysisPrompt(lead));
        AgentLlmResponse response = agentLlmGateway.chat(request);
        applyAnalysisResult(lead, response);
        leadMapper.updateFactoryLead(lead);
        return leadMapper.selectFactoryLeadById(leadId);
    }

    @Override
    public int updateLead(FactoryLead lead)
    {
        return leadMapper.updateFactoryLead(lead);
    }

    @Override
    public FactoryLeadProfile selectProfileByLeadId(Long leadId)
    {
        return profileMapper.selectFactoryLeadProfileByLeadId(leadId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactoryLeadProfile parseProfile(FactoryLeadProfileParseRequest request)
    {
        if (request == null || request.getLeadId() == null)
        {
            throw new ServiceException("leadId不能为空");
        }
        if (StringUtils.isBlank(request.getRawText()))
        {
            throw new ServiceException("请先粘贴或读取企业页面文本");
        }
        FactoryLead lead = leadMapper.selectFactoryLeadById(request.getLeadId());
        if (lead == null)
        {
            throw new ServiceException("企业线索不存在");
        }

        FactoryLeadProfile profile = profileMapper.selectFactoryLeadProfileByLeadId(request.getLeadId());
        if (profile == null)
        {
            profile = new FactoryLeadProfile();
            profile.setLeadId(request.getLeadId());
            profile.setConfirmed(0);
        }
        profile.setCompanyName(trimToLength(lead.getCompanyName(), 200));
        profile.setSourceUrl(trimToLength(request.getSourceUrl(), 1000));
        profile.setRawText(trimToLength(request.getRawText(), 20000));

        boolean parsedByAi = applyAiProfileParse(profile, lead, request.getRawText());
        if (!parsedByAi)
        {
            applyLocalProfileParse(profile, request.getRawText());
        }
        if (StringUtils.isBlank(profile.getContactPhone()))
        {
            profile.setContactPhone(lead.getTel());
        }
        profileMapper.upsertFactoryLeadProfile(profile);
        return profileMapper.selectFactoryLeadProfileByLeadId(request.getLeadId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FactoryLeadProfile saveProfile(FactoryLeadProfile profile)
    {
        if (profile == null || profile.getLeadId() == null)
        {
            throw new ServiceException("leadId不能为空");
        }
        profile.setConfirmed(profile.getConfirmed() == null ? 1 : profile.getConfirmed());
        profileMapper.upsertFactoryLeadProfile(profile);
        return profileMapper.selectFactoryLeadProfileByLeadId(profile.getLeadId());
    }

    @Override
    public List<Map<String, Object>> searchAddressTips(String keyword)
    {
        if (StringUtils.isBlank(keyword) || keyword.trim().length() < 2)
        {
            return new ArrayList<>();
        }
        if (StringUtils.isBlank(amapKey))
        {
            throw new ServiceException("后端未配置高德Web服务Key：请配置 factory-leads.amap-key 或环境变量 AMAP_KEY");
        }

        String params = "key=" + url(amapKey)
                + "&keywords=" + url(keyword.trim())
                + "&datatype=all";
        String body = HttpUtils.sendGet("https://restapi.amap.com/v3/assistant/inputtips", params);
        if (StringUtils.isBlank(body))
        {
            return new ArrayList<>();
        }
        JSONObject json = JSON.parseObject(body);
        if (!"1".equals(json.getString("status")))
        {
            throw buildAmapException(json.getString("info"), json.getString("infocode"), body);
        }

        JSONArray tips = json.getJSONArray("tips");
        List<Map<String, Object>> result = new ArrayList<>();
        if (tips == null)
        {
            return result;
        }
        for (int i = 0; i < tips.size() && result.size() < 10; i++)
        {
            JSONObject tip = tips.getJSONObject(i);
            if (tip == null || StringUtils.isBlank(tip.getString("name")))
            {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", firstNotBlank(tip.getString("id"), tip.getString("name") + "-" + i));
            item.put("name", tip.getString("name"));
            item.put("district", normalizePoiText(tip.get("district")));
            item.put("address", normalizePoiText(tip.get("address")));
            item.put("location", normalizePoiText(tip.get("location")));
            result.add(item);
        }
        return result;
    }

    private boolean applyAiProfileParse(FactoryLeadProfile profile, FactoryLead lead, String rawText)
    {
        AgentLlmRequest llmRequest = new AgentLlmRequest();
        llmRequest.setScenario("factory_lead_profile_parse");
        llmRequest.setJsonMode(true);
        llmRequest.setMaxTokens(1200);
        llmRequest.setTemperature(0.1D);
        llmRequest.setSystemPrompt("你是企业工商信息抽取助手，只能从用户提供的页面文本中抽取字段，不能编造。输出严格JSON。");
        llmRequest.setUserPrompt(buildProfileParsePrompt(lead, rawText));
        AgentLlmResponse response = agentLlmGateway.chat(llmRequest);
        if (response == null || !response.isSuccess() || response.getJsonContent() == null)
        {
            return false;
        }
        JSONObject json = response.getJsonContent();
        profile.setCompanyName(trimToLength(firstNotBlank(json.getString("companyName"), lead.getCompanyName()), 200));
        profile.setUnifiedCreditCode(trimToLength(json.getString("unifiedCreditCode"), 64));
        profile.setLegalPerson(trimToLength(json.getString("legalPerson"), 100));
        profile.setRegisteredCapital(trimToLength(json.getString("registeredCapital"), 100));
        profile.setEstablishedDate(trimToLength(json.getString("establishedDate"), 50));
        profile.setBusinessStatus(trimToLength(json.getString("businessStatus"), 50));
        profile.setRegisteredAddress(trimToLength(json.getString("registeredAddress"), 500));
        profile.setBusinessScope(trimToLength(json.getString("businessScope"), 4000));
        profile.setConfirmedIndustry(trimToLength(json.getString("confirmedIndustry"), 200));
        profile.setCompanyType(trimToLength(json.getString("companyType"), 100));
        profile.setContactPerson(trimToLength(json.getString("contactPerson"), 100));
        profile.setContactPhone(trimToLength(json.getString("contactPhone"), 100));
        profile.setWebsite(trimToLength(json.getString("website"), 300));
        profile.setEmail(trimToLength(json.getString("email"), 200));
        profile.setAiParseResult(trimToLength(json.toJSONString(), 4000));
        return true;
    }

    private String buildProfileParsePrompt(FactoryLead lead, String rawText)
    {
        return "目标企业：" + nullToDash(lead.getCompanyName()) + "\n"
                + "地图地址：" + nullToDash(lead.getAddress()) + "\n"
                + "请从下面页面文本中抽取企业画像，字段缺失就返回空字符串。"
                + "JSON字段：companyName, unifiedCreditCode, legalPerson, registeredCapital, establishedDate,"
                + "businessStatus, registeredAddress, businessScope, confirmedIndustry, companyType,"
                + "contactPerson, contactPhone, website, email。\n"
                + "不要根据常识补全联系人和电话；只抽文本中出现的内容。\n"
                + "页面文本：\n" + trimToLength(rawText, 12000);
    }

    private void applyLocalProfileParse(FactoryLeadProfile profile, String rawText)
    {
        profile.setUnifiedCreditCode(firstNotBlank(profile.getUnifiedCreditCode(), match(rawText, "([0-9A-Z]{18})")));
        profile.setContactPhone(firstNotBlank(profile.getContactPhone(), match(rawText, "((?:1[3-9]\\d{9})|(?:0\\d{2,3}[- ]?\\d{7,8}))")));
        profile.setEmail(firstNotBlank(profile.getEmail(), match(rawText, "([A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})")));
        profile.setWebsite(firstNotBlank(profile.getWebsite(), match(rawText, "((?:https?://)?(?:www\\.)?[A-Za-z0-9.-]+\\.(?:com|cn|net|org|com\\.cn))")));
        profile.setLegalPerson(firstNotBlank(profile.getLegalPerson(), match(rawText, "(?:法定代表人|法人)[:：\\s]*([^\\s，,；;]{2,20})")));
        profile.setRegisteredCapital(firstNotBlank(profile.getRegisteredCapital(), match(rawText, "(?:注册资本)[:：\\s]*([^\\n，,；;]{2,40})")));
        profile.setEstablishedDate(firstNotBlank(profile.getEstablishedDate(), match(rawText, "(?:成立日期|成立时间)[:：\\s]*(\\d{4}[-年]\\d{1,2}[-月]\\d{1,2}日?)")));
        profile.setBusinessStatus(firstNotBlank(profile.getBusinessStatus(), match(rawText, "(?:经营状态|登记状态)[:：\\s]*([^\\s，,；;]{2,20})")));
        profile.setRegisteredAddress(firstNotBlank(profile.getRegisteredAddress(), match(rawText, "(?:注册地址|住所|企业地址)[:：\\s]*([^\\n]{6,160})")));
        profile.setAiParseResult("local_regex_fallback");
    }

    private String match(String text, String regex)
    {
        if (StringUtils.isBlank(text))
        {
            return "";
        }
        Matcher matcher = Pattern.compile(regex).matcher(text);
        return matcher.find() ? trimToLength(matcher.group(1).trim(), 500) : "";
    }

    private String firstNotBlank(String first, String second)
    {
        return StringUtils.isNotBlank(first) ? first : (StringUtils.isNotBlank(second) ? second : "");
    }

    private void validateScanRequest(FactoryLeadScanRequest request)
    {
        if (request == null)
        {
            throw new ServiceException("筛选参数不能为空");
        }
        if (StringUtils.isBlank(amapKey))
        {
            throw new ServiceException("后端未配置高德Web服务Key：请配置 factory-leads.amap-key 或环境变量 AMAP_KEY");
        }
        if (StringUtils.isBlank(request.getCenterLocation()))
        {
            throw new ServiceException("请先选择地址并定位中心点");
        }
        if (request.getKeywords() == null || request.getKeywords().isEmpty())
        {
            throw new ServiceException("请至少选择一个行业关键词");
        }
    }

    private FactoryLeadTask buildTask(FactoryLeadScanRequest request, Long userId, String userName)
    {
        FactoryLeadTask task = new FactoryLeadTask();
        task.setAddress(trimToLength(request.getAddress(), 500));
        task.setCenterLocation(request.getCenterLocation());
        task.setRadiusMeters(request.getRadiusMeters() == null ? 20000 : request.getRadiusMeters());
        task.setIndustryIds(join(request.getIndustryIds()));
        task.setIndustryNames(join(request.getIndustryNames()));
        task.setKeywords(join(request.getKeywords()));
        task.setLeadCount(0);
        task.setStatus("running");
        task.setCreatedByUserId(userId);
        task.setCreatedByUserName(userName);
        task.setStartedAt(new Date());
        return task;
    }

    private void runScanTask(FactoryLeadTask task, FactoryLeadScanRequest request)
    {
        try
        {
            int count = collectAmapLeads(task, request);
            task.setLeadCount(count);
            task.setStatus("completed");
            task.setFinishedAt(new Date());
            taskMapper.updateFactoryLeadTask(task);
        }
        catch (Exception e)
        {
            task.setStatus("failed");
            task.setErrorMessage(trimToLength(e.getMessage(), 1000));
            task.setFinishedAt(new Date());
            taskMapper.updateFactoryLeadTask(task);
        }
    }

    private int collectAmapLeads(FactoryLeadTask task, FactoryLeadScanRequest request)
    {
        Map<String, FactoryLead> deduped = new LinkedHashMap<>();
        double[] center = parseLocation(task.getCenterLocation());
        int pages = Math.min(Math.max(request.getPagesPerKeyword() == null ? DEFAULT_PAGES_PER_KEYWORD : request.getPagesPerKeyword(), 1), MAX_PAGES_PER_KEYWORD);
        List<String> keywords = request.getKeywords().stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .limit(MAX_KEYWORDS_PER_SCAN)
                .collect(Collectors.toList());
        int inserted = 0;
        for (String keyword : keywords)
        {
            int keywordInserted = 0;
            List<FactoryPoiCache> cachedPois = poiCacheMapper.selectFactoryPoiCacheByKeyword(keyword);
            for (FactoryPoiCache cache : cachedPois)
            {
                if (inserted >= MAX_LEADS_PER_TASK)
                {
                    break;
                }
                FactoryLead cachedLead = toLead(cache, keyword, center);
                if (cachedLead == null || !isLikelyCompany(cachedLead) || !isWithinTaskRadius(cachedLead, task.getRadiusMeters()))
                {
                    continue;
                }
                if (insertLeadIfNew(deduped, cachedLead, task))
                {
                    inserted++;
                    keywordInserted++;
                    updateTaskProgressIfNeeded(task, inserted);
                }
            }
            if (inserted >= MAX_LEADS_PER_TASK)
            {
                break;
            }
            if (isCoveredByPreviousScan(keyword, center, task.getRadiusMeters()))
            {
                continue;
            }

            int pagesScanned = 0;
            for (int page = 1; page <= pages; page++)
            {
                AmapSearchResult result = searchAround(task.getCenterLocation(), task.getRadiusMeters(), keyword, page);
                pagesScanned = page;
                JSONArray pois = result.getPois();
                if (pois.isEmpty())
                {
                    break;
                }
                for (int i = 0; i < pois.size(); i++)
                {
                    JSONObject poi = pois.getJSONObject(i);
                    FactoryLead lead = toLead(poi, keyword);
                    if (lead == null || !isLikelyCompany(lead) || !isWithinTaskRadius(lead, task.getRadiusMeters()))
                    {
                        continue;
                    }
                    upsertPoiCache(poi, lead, keyword);
                    if (insertLeadIfNew(deduped, lead, task))
                    {
                        inserted++;
                        keywordInserted++;
                        updateTaskProgressIfNeeded(task, inserted);
                    }
                }
                if (inserted >= MAX_LEADS_PER_TASK || pois.size() < 25 || result.isLastPage(page, 25))
                {
                    break;
                }
            }
            saveCoverage(task, keyword, center, pagesScanned, keywordInserted, "completed");
            if (inserted >= MAX_LEADS_PER_TASK)
            {
                break;
            }
        }
        return inserted;
    }

    private int collectAmapLeadsLegacy(FactoryLeadTask task, FactoryLeadScanRequest request)
    {
        Map<String, FactoryLead> deduped = new LinkedHashMap<>();
        int pages = Math.min(Math.max(request.getPagesPerKeyword() == null ? DEFAULT_PAGES_PER_KEYWORD : request.getPagesPerKeyword(), 1), MAX_PAGES_PER_KEYWORD);
        List<String> keywords = request.getKeywords().stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .limit(MAX_KEYWORDS_PER_SCAN)
                .collect(Collectors.toList());
        int inserted = 0;
        for (String keyword : keywords)
        {
            for (int page = 1; page <= pages; page++)
            {
                AmapSearchResult result = searchAround(task.getCenterLocation(), task.getRadiusMeters(), keyword, page);
                JSONArray pois = result.getPois();
                if (pois.isEmpty())
                {
                    break;
                }
                for (int i = 0; i < pois.size(); i++)
                {
                    JSONObject poi = pois.getJSONObject(i);
                    FactoryLead lead = toLead(poi, keyword);
                    if (lead == null || !isLikelyCompany(lead))
                    {
                        continue;
                    }
                    String key = StringUtils.isNotBlank(lead.getPoiId())
                            ? lead.getPoiId()
                            : lead.getCompanyName() + "|" + lead.getAddress();
                    if (!deduped.containsKey(key))
                    {
                        deduped.put(key, lead);
                        lead.setTaskId(task.getId());
                        lead.setFollowStatus("未联系");
                        lead.setSource("高德地图POI");
                        leadMapper.insertFactoryLead(lead);
                        inserted++;
                        if (inserted % 10 == 0)
                        {
                            task.setLeadCount(inserted);
                            taskMapper.updateFactoryLeadTask(task);
                        }
                    }
                }
                if (inserted >= MAX_LEADS_PER_TASK || pois.size() < 25 || result.isLastPage(page, 25))
                {
                    break;
                }
            }
            if (inserted >= MAX_LEADS_PER_TASK)
            {
                break;
            }
        }
        return inserted;
    }

    private boolean insertLeadIfNew(Map<String, FactoryLead> deduped, FactoryLead lead, FactoryLeadTask task)
    {
        String key = dedupeKey(lead);
        if (deduped.containsKey(key))
        {
            return false;
        }
        deduped.put(key, lead);
        lead.setTaskId(task.getId());
        lead.setFollowStatus("未联系");
        lead.setSource(StringUtils.defaultIfBlank(lead.getSource(), "高德地图POI"));
        leadMapper.insertFactoryLead(lead);
        return true;
    }

    private void updateTaskProgressIfNeeded(FactoryLeadTask task, int inserted)
    {
        if (inserted % 10 == 0)
        {
            task.setLeadCount(inserted);
            taskMapper.updateFactoryLeadTask(task);
        }
    }

    private String dedupeKey(FactoryLead lead)
    {
        return StringUtils.isNotBlank(lead.getPoiId())
                ? lead.getPoiId()
                : lead.getCompanyName() + "|" + lead.getAddress();
    }

    private boolean isWithinTaskRadius(FactoryLead lead, Integer radiusMeters)
    {
        if (lead == null || lead.getDistanceMeters() == null)
        {
            return true;
        }
        int radius = radiusMeters == null ? 20000 : radiusMeters;
        return lead.getDistanceMeters() <= radius;
    }

    private boolean isCoveredByPreviousScan(String keyword, double[] center, Integer radiusMeters)
    {
        if (center == null)
        {
            return false;
        }
        int radius = radiusMeters == null ? 20000 : radiusMeters;
        List<FactoryScanCoverage> coverages = coverageMapper.selectRecentCompletedCoverage(keyword);
        for (FactoryScanCoverage coverage : coverages)
        {
            if (coverage.getLng() == null || coverage.getLat() == null || coverage.getRadiusMeters() == null)
            {
                continue;
            }
            int distance = distanceMeters(center[0], center[1], coverage.getLng().doubleValue(), coverage.getLat().doubleValue());
            if (distance + radius <= coverage.getRadiusMeters())
            {
                return true;
            }
        }
        return false;
    }

    private void saveCoverage(FactoryLeadTask task, String keyword, double[] center, int pagesScanned, int leadCount, String status)
    {
        if (center == null || pagesScanned <= 0)
        {
            return;
        }
        FactoryScanCoverage coverage = new FactoryScanCoverage();
        coverage.setCenterLocation(task.getCenterLocation());
        coverage.setLng(BigDecimal.valueOf(center[0]));
        coverage.setLat(BigDecimal.valueOf(center[1]));
        coverage.setRadiusMeters(task.getRadiusMeters());
        coverage.setKeyword(trimToLength(keyword, 100));
        coverage.setPagesScanned(pagesScanned);
        coverage.setLeadCount(leadCount);
        coverage.setStatus(status);
        coverage.setStartedAt(task.getStartedAt());
        coverage.setFinishedAt(new Date());
        coverageMapper.insertFactoryScanCoverage(coverage);
    }

    private void upsertPoiCache(JSONObject poi, FactoryLead lead, String keyword)
    {
        if (lead == null || StringUtils.isBlank(lead.getPoiId()))
        {
            return;
        }
        double[] location = parseLocation(lead.getLocation());
        FactoryPoiCache cache = new FactoryPoiCache();
        cache.setPoiId(lead.getPoiId());
        cache.setCompanyName(lead.getCompanyName());
        cache.setAddress(lead.getAddress());
        cache.setTel(lead.getTel());
        cache.setPoiType(lead.getPoiType());
        cache.setLocation(lead.getLocation());
        if (location != null)
        {
            cache.setLng(BigDecimal.valueOf(location[0]));
            cache.setLat(BigDecimal.valueOf(location[1]));
        }
        cache.setKeyword(trimToLength(keyword, 100));
        cache.setSource("高德地图POI");
        cache.setRawJson(poi == null ? "" : poi.toJSONString());
        poiCacheMapper.upsertFactoryPoiCache(cache);
    }

    private AmapSearchResult searchAround(String location, Integer radius, String keyword, int page)
    {
        String params = "key=" + url(amapKey)
                + "&keywords=" + url(keyword)
                + "&location=" + url(location)
                + "&radius=" + (radius == null ? 20000 : radius)
                + "&types=170000"
                + "&sortrule=distance"
                + "&offset=25"
                + "&page=" + page
                + "&extensions=all";
        for (int attempt = 0; attempt <= AMAP_MAX_RETRY; attempt++)
        {
            throttleAmapRequest();
            String body = HttpUtils.sendGet("https://restapi.amap.com/v3/place/around", params);
            if (StringUtils.isBlank(body))
            {
                return new AmapSearchResult(new JSONArray(), 0);
            }
            JSONObject json = JSON.parseObject(body);
            if ("1".equals(json.getString("status")))
            {
                JSONArray pois = json.getJSONArray("pois");
                return new AmapSearchResult(pois == null ? new JSONArray() : pois, parseInteger(json.getString("count")));
            }
            String info = json.getString("info");
            String infocode = json.getString("infocode");
            if (isAmapRateLimited(info, infocode) && attempt < AMAP_MAX_RETRY)
            {
                sleepQuietly(2500L * (attempt + 1));
                continue;
            }
            throw buildAmapException(info, infocode, body);
        }
        return new AmapSearchResult(new JSONArray(), 0);
    }

    private static class AmapSearchResult
    {
        private final JSONArray pois;
        private final int totalCount;

        AmapSearchResult(JSONArray pois, Integer totalCount)
        {
            this.pois = pois == null ? new JSONArray() : pois;
            this.totalCount = totalCount == null ? 0 : totalCount;
        }

        JSONArray getPois()
        {
            return pois;
        }

        boolean isLastPage(int page, int pageSize)
        {
            return totalCount > 0 && page * pageSize >= totalCount;
        }
    }

    private void throttleAmapRequest()
    {
        synchronized (amapThrottleLock)
        {
            long now = System.currentTimeMillis();
            long wait = lastAmapRequestAt + AMAP_MIN_INTERVAL_MILLIS - now;
            if (wait > 0)
            {
                sleepQuietly(wait);
            }
            lastAmapRequestAt = System.currentTimeMillis();
        }
    }

    private void sleepQuietly(long millis)
    {
        try
        {
            Thread.sleep(millis);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("高德周边搜索被中断，请稍后重试");
        }
    }

    private boolean isAmapRateLimited(String info, String infocode)
    {
        String text = (StringUtils.defaultString(info) + " " + StringUtils.defaultString(infocode)).toUpperCase();
        return text.contains("QPS") || text.contains("LIMIT") || text.contains("10021");
    }

    private ServiceException buildAmapException(String info, String infocode, String body)
    {
        if (isAmapRateLimited(info, infocode))
        {
            return new ServiceException("高德周边搜索触发限流，系统已自动降速重试但仍未通过。请等待1-2分钟后重试，或减少行业关键词/搜索半径。原始错误：" + StringUtils.defaultIfBlank(info, body));
        }
        return new ServiceException("高德周边搜索失败：" + StringUtils.defaultIfBlank(info, body));
    }

    private FactoryLead toLead(JSONObject poi, String keyword)
    {
        String name = poi.getString("name");
        if (StringUtils.isBlank(name))
        {
            return null;
        }
        FactoryLead lead = new FactoryLead();
        lead.setPoiId(poi.getString("id"));
        lead.setCompanyName(trimToLength(name, 200));
        lead.setAddress(trimToLength(poi.getString("address"), 500));
        lead.setTel(trimToLength(normalizePoiText(poi.get("tel")), 100));
        lead.setPoiType(trimToLength(poi.getString("type"), 200));
        lead.setLocation(poi.getString("location"));
        lead.setDistanceMeters(parseInteger(poi.getString("distance")));
        lead.setKeyword(trimToLength(keyword, 100));
        return lead;
    }

    private FactoryLead toLead(FactoryPoiCache cache, String keyword, double[] center)
    {
        if (cache == null || StringUtils.isBlank(cache.getCompanyName()))
        {
            return null;
        }
        FactoryLead lead = new FactoryLead();
        lead.setPoiId(cache.getPoiId());
        lead.setCompanyName(trimToLength(cache.getCompanyName(), 200));
        lead.setAddress(trimToLength(cache.getAddress(), 500));
        lead.setTel(trimToLength(cache.getTel(), 100));
        lead.setPoiType(trimToLength(cache.getPoiType(), 200));
        lead.setLocation(cache.getLocation());
        lead.setKeyword(trimToLength(keyword, 100));
        lead.setSource("本地POI缓存");
        if (center != null && cache.getLng() != null && cache.getLat() != null)
        {
            lead.setDistanceMeters(distanceMeters(center[0], center[1], cache.getLng().doubleValue(), cache.getLat().doubleValue()));
        }
        return lead;
    }

    private double[] parseLocation(String location)
    {
        if (StringUtils.isBlank(location) || !location.contains(","))
        {
            return null;
        }
        try
        {
            String[] parts = location.split(",");
            return new double[] { Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim()) };
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private int distanceMeters(double lng1, double lat1, double lng2, double lat2)
    {
        double earthRadius = 6371000D;
        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);
        double deltaLat = Math.toRadians(lat2 - lat1);
        double deltaLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(deltaLat / 2D) * Math.sin(deltaLat / 2D)
                + Math.cos(radLat1) * Math.cos(radLat2)
                * Math.sin(deltaLng / 2D) * Math.sin(deltaLng / 2D);
        double c = 2D * Math.atan2(Math.sqrt(a), Math.sqrt(1D - a));
        return (int) Math.round(earthRadius * c);
    }

    private boolean isLikelyCompany(FactoryLead lead)
    {
        String name = StringUtils.defaultString(lead.getCompanyName());
        String type = StringUtils.defaultString(lead.getPoiType());
        String text = name + " " + type;
        if (StringUtils.isBlank(name) || SHOP_NAME_PATTERN.matcher(name).find() || CONSUMER_POI_TYPE_PATTERN.matcher(type).find())
        {
            return false;
        }
        boolean hasLegalCompanySignal = LEGAL_COMPANY_NAME_PATTERN.matcher(name).find();
        boolean hasAmapCompanySignal = AMAP_COMPANY_TYPE_PATTERN.matcher(type).find();
        return hasLegalCompanySignal && hasAmapCompanySignal;
    }

    private String buildAnalysisPrompt(FactoryLead lead)
    {
        return "请分析以下地图半径筛选出的企业是否可能有厂房、仓储、扩产或搬迁需求，并输出JSON："
                + "{\"score\":0-100,\"level\":\"高/中/低\",\"summary\":\"一句话摘要\",\"reason\":\"判断理由\","
                + "\"script\":\"销售电话开场白\",\"questions\":[\"需确认问题\"]}。\n"
                + "企业：" + nullToDash(lead.getCompanyName()) + "\n"
                + "地址：" + nullToDash(lead.getAddress()) + "\n"
                + "电话：" + nullToDash(lead.getTel()) + "\n"
                + "地图分类：" + nullToDash(lead.getPoiType()) + "\n"
                + "命中关键词：" + nullToDash(lead.getKeyword()) + "\n"
                + "距离中心点：" + nullToDash(String.valueOf(lead.getDistanceMeters())) + "米\n"
                + "约束：不得编造联系人；如果信息不足，要明确提示销售电话确认。";
    }

    private void applyAnalysisResult(FactoryLead lead, AgentLlmResponse response)
    {
        lead.setAiAnalyzedAt(new Date());
        if (response != null && response.isSuccess() && response.getJsonContent() != null)
        {
            JSONObject json = response.getJsonContent();
            lead.setAiScore(json.getInteger("score"));
            lead.setAiLevel(trimToLength(json.getString("level"), 20));
            lead.setAiSummary(trimToLength(json.getString("summary"), 500));
            lead.setAiResult(trimToLength(json.toJSONString(), 4000));
            lead.setAiModel(response.getModelName());
            return;
        }
        lead.setAiScore(localScore(lead));
        lead.setAiLevel(lead.getAiScore() >= 80 ? "高" : lead.getAiScore() >= 65 ? "中" : "低");
        lead.setAiSummary("后端AI暂不可用，已生成规则预判");
        lead.setAiResult(buildLocalAnalysis(lead, response == null ? null : response.getErrorMessage()));
        lead.setAiModel(response == null ? "规则兜底" : response.getModelName());
    }

    private int localScore(FactoryLead lead)
    {
        int score = 55;
        String text = (lead.getCompanyName() == null ? "" : lead.getCompanyName()) + " " + (lead.getPoiType() == null ? "" : lead.getPoiType());
        if (Pattern.compile("汽车|汽配|制造|机械|金属|设备|仓储|物流").matcher(text).find())
        {
            score += 18;
        }
        if (lead.getDistanceMeters() != null && lead.getDistanceMeters() <= 5000)
        {
            score += 10;
        }
        if (StringUtils.isNotBlank(lead.getTel()))
        {
            score += 5;
        }
        return Math.min(score, 92);
    }

    private String buildLocalAnalysis(FactoryLead lead, String error)
    {
        return "规则预判：" + lead.getCompanyName() + " 命中「" + lead.getKeyword() + "」，距离中心点约 "
                + nullToDash(String.valueOf(lead.getDistanceMeters())) + " 米，地图分类为「"
                + nullToDash(lead.getPoiType()) + "」。建议销售确认是否存在生产扩张、仓储周转、设备增加、搬迁或租赁需求。"
                + (StringUtils.isBlank(error) ? "" : " AI接口信息：" + error);
    }

    private String join(List<String> values)
    {
        if (values == null)
        {
            return "";
        }
        return values.stream().filter(StringUtils::isNotBlank).distinct().collect(Collectors.joining(","));
    }

    private String url(String value)
    {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private Integer parseInteger(String value)
    {
        try
        {
            return StringUtils.isBlank(value) ? null : Integer.parseInt(value);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private int nullToMax(Integer value)
    {
        return value == null ? Integer.MAX_VALUE : value;
    }

    private String normalizePoiText(Object value)
    {
        if (value == null)
        {
            return "";
        }
        if (value instanceof JSONArray array)
        {
            List<String> values = new ArrayList<>();
            for (int i = 0; i < array.size(); i++)
            {
                values.add(array.getString(i));
            }
            return String.join("、", values);
        }
        return String.valueOf(value);
    }

    private String trimToLength(String value, int max)
    {
        if (value == null)
        {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    private String nullToDash(String value)
    {
        return StringUtils.isBlank(value) ? "-" : value;
    }
}
