package com.ruoyi.system.service.impl;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Date;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.ruoyi.system.config.EnterpriseConfig;
import com.ruoyi.system.domain.OperationCompanyProfile;
import com.ruoyi.system.service.IEnterpriseInfoService;
import com.ruoyi.system.utils.AiCompanyThirdPartyMockClient;

/**
 * 企业信息查询服务实现
 * 支持天眼查/爱企查真实API，自动回退到模拟数据
 *
 * @author 阿然
 */
@Service
public class EnterpriseInfoServiceImpl implements IEnterpriseInfoService
{
    private static final Logger log = LoggerFactory.getLogger(EnterpriseInfoServiceImpl.class);

    private final EnterpriseConfig config;
    private final HttpClient httpClient;

    public EnterpriseInfoServiceImpl(EnterpriseConfig config)
    {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public boolean isAvailable()
    {
        return config != null && config.isApiConfigured();
    }

    @Override
    public boolean validateToken(String token)
    {
        if (!isAvailable())
        {
            return AiCompanyThirdPartyMockClient.validateToken(token);
        }
        // 真实API通过实际调用验证
        return token != null && !token.trim().isEmpty();
    }

    @Override
    public OperationCompanyProfile queryByName(String companyName, boolean includeRisk)
    {
        if (companyName == null || companyName.trim().isEmpty())
        {
            return null;
        }

        // 如果配置了真实API且非演示模式，使用真实API
        if (isAvailable() && !config.isDemoMode())
        {
            try
            {
                if ("tianyancha".equals(config.getProvider()))
                {
                    return queryFromTianyanCha(companyName, includeRisk);
                }
                if ("aiqicha".equals(config.getProvider()))
                {
                    return queryFromAiqicha(companyName, includeRisk);
                }
            }
            catch (Exception e)
            {
                log.error("企业信息API查询失败，回退到模拟数据: company={}, error={}", companyName, e.getMessage());
            }
        }

        // 回退到模拟数据（开发/演示模式）
        log.debug("使用模拟企业数据: company={}", companyName);
        return AiCompanyThirdPartyMockClient.fetch(companyName, includeRisk);
    }

    /**
     * 天眼查API查询
     * 文档: https://open.tianyancha.com/open/818
     */
    private OperationCompanyProfile queryFromTianyanCha(String companyName, boolean includeRisk)
    {
        OperationCompanyProfile profile = new OperationCompanyProfile();
        profile.setThirdSource("tianyancha");
        profile.setThirdSyncTime(new Date());

        try
        {
            // 1. 企业基本信息查询
            String baseUrl = config.getTianyancha().getApiUrl()
                    + "/services/open/ic/baseinfo/normal?keyword="
                    + java.net.URLEncoder.encode(companyName, "UTF-8");

            String baseResponse = httpGetWithAuth(baseUrl, config.getTianyancha().getApiKey());
            JSONObject baseJson = JSON.parseObject(baseResponse);

            if (baseJson.getIntValue("error_code") != 0)
            {
                log.warn("天眼查基本信息查询失败: {}", baseJson.getString("reason"));
                profile.setThirdSyncStatus("2");
                return profile;
            }

            JSONObject result = baseJson.getJSONObject("result");
            if (result != null)
            {
                profile.setCreditCode(result.getString("creditCode"));
                profile.setLegalPerson(result.getString("legalPersonName"));
                profile.setRegisteredCapital(result.getString("regCapital"));
                profile.setRegisterStatus(result.getString("regStatus"));
                profile.setEnterpriseType(result.getString("companyOrgType"));

                String estiblishTime = result.getString("estiblishTime");
                if (estiblishTime != null && !estiblishTime.isEmpty())
                {
                    try
                    {
                        long timestamp = Long.parseLong(estiblishTime);
                        profile.setEstablishDate(new Date(timestamp));
                    }
                    catch (NumberFormatException e)
                    {
                        // 忽略日期解析错误
                    }
                }
            }

            // 2. 风险信息查询（可选）
            if (includeRisk)
            {
                try
                {
                    String riskUrl = config.getTianyancha().getApiUrl()
                            + "/services/open/risk/riskInfo?keyword="
                            + java.net.URLEncoder.encode(companyName, "UTF-8");

                    String riskResponse = httpGetWithAuth(riskUrl, config.getTianyancha().getApiKey());
                    JSONObject riskJson = JSON.parseObject(riskResponse);

                    if (riskJson.getIntValue("error_code") == 0)
                    {
                        JSONObject riskResult = riskJson.getJSONObject("result");
                        if (riskResult != null)
                        {
                            int riskCount = riskResult.getIntValue("riskCount");
                            if (riskCount > 10)
                            {
                                profile.setRiskLevel("high");
                            }
                            else if (riskCount > 3)
                            {
                                profile.setRiskLevel("medium");
                            }
                            else
                            {
                                profile.setRiskLevel("low");
                            }

                            // 风险标签
                            JSONArray riskList = riskResult.getJSONArray("riskList");
                            if (riskList != null && !riskList.isEmpty())
                            {
                                StringBuilder tags = new StringBuilder();
                                for (int i = 0; i < Math.min(riskList.size(), 5); i++)
                                {
                                    JSONObject risk = riskList.getJSONObject(i);
                                    if (i > 0) tags.append(",");
                                    tags.append(risk.getString("riskType"));
                                }
                                profile.setRiskTags(tags.toString());
                            }
                        }
                    }
                }
                catch (Exception e)
                {
                    log.warn("天眼查风险信息查询失败: {}", e.getMessage());
                }
            }

            profile.setThirdSyncStatus("1");
            log.info("天眼查查询成功: company={}, creditCode={}", companyName, profile.getCreditCode());
        }
        catch (Exception e)
        {
            log.error("天眼查API请求异常: {}", e.getMessage());
            profile.setThirdSyncStatus("2");
        }
        return profile;
    }

    /**
     * 爱企查API查询
     * 文档: https://aiqicha.baidu.com/openapi/doc
     */
    private OperationCompanyProfile queryFromAiqicha(String companyName, boolean includeRisk)
    {
        OperationCompanyProfile profile = new OperationCompanyProfile();
        profile.setThirdSource("aiqicha");
        profile.setThirdSyncTime(new Date());

        try
        {
            String searchUrl = config.getAiqicha().getApiUrl()
                    + "/api/detail/basicAllDataV2?keyword="
                    + java.net.URLEncoder.encode(companyName, "UTF-8");

            String response = httpGetWithAuth(searchUrl, config.getAiqicha().getApiKey());
            JSONObject json = JSON.parseObject(response);

            if (json.getIntValue("status") != 0)
            {
                log.warn("爱企查查询失败: {}", json.getString("msg"));
                profile.setThirdSyncStatus("2");
                return profile;
            }

            JSONObject data = json.getJSONObject("data");
            if (data != null)
            {
                profile.setCreditCode(data.getString("unifiedSocialCreditCode"));
                profile.setLegalPerson(data.getString("legalPerson"));
                profile.setRegisteredCapital(data.getString("registeredCapital"));
                profile.setRegisterStatus(data.getString("openStatus"));
                profile.setEnterpriseType(data.getString("entType"));

                String startDate = data.getString("startDate");
                if (startDate != null && !startDate.isEmpty())
                {
                    try
                    {
                        profile.setEstablishDate(new java.text.SimpleDateFormat("yyyy-MM-dd").parse(startDate));
                    }
                    catch (Exception e)
                    {
                        // 忽略
                    }
                }
            }

            profile.setThirdSyncStatus("1");
            log.info("爱企查查询成功: company={}", companyName);
        }
        catch (Exception e)
        {
            log.error("爱企查API请求异常: {}", e.getMessage());
            profile.setThirdSyncStatus("2");
        }
        return profile;
    }

    /**
     * 带认证头的GET请求
     */
    private String httpGetWithAuth(String url, String apiKey) throws Exception
    {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Authorization", apiKey)
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return response.body();
    }
}
