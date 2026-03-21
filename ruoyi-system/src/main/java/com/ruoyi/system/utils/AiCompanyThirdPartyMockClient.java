package com.ruoyi.system.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;
import com.ruoyi.system.domain.OperationCompanyProfile;

/**
 * 企业第三方信息模拟客户端
 *
 * @author 阿然
 */
public final class AiCompanyThirdPartyMockClient
{
    private static final String SOURCE = "mock-enterprise-openapi";

    private static final String[] REGISTER_STATUS = {"存续", "在业", "迁入", "开业"};

    private static final String[] ENTERPRISE_TYPE = {"有限责任公司", "股份有限公司", "个人独资企业", "合伙企业"};

    private static final String[] RISK_LEVEL = {"low", "medium", "high"};

    private static final String[] RISK_TAGS = {"经营异常", "税务异常", "行政处罚", "司法案件", "知识产权纠纷"};

    private AiCompanyThirdPartyMockClient()
    {
    }

    public static boolean validateToken(String accessToken)
    {
        return accessToken != null && accessToken.trim().length() >= 16;
    }

    public static OperationCompanyProfile fetch(String companyName, boolean includeRisk)
    {
        String seedName = companyName == null ? "" : companyName;
        long seed = Integer.toUnsignedLong(seedName.hashCode());
        Random random = new Random(seed);

        OperationCompanyProfile profile = new OperationCompanyProfile();
        profile.setThirdSource(SOURCE);
        profile.setThirdSyncStatus("1");
        profile.setThirdSyncTime(new Date());
        profile.setCreditCode(buildCreditCode(seed));
        profile.setLegalPerson(buildLegalPerson(seedName));
        profile.setEstablishDate(randomDate(random));
        profile.setRegisterStatus(REGISTER_STATUS[random.nextInt(REGISTER_STATUS.length)]);
        profile.setRegisteredCapital((10 + random.nextInt(991)) + "万人民币");
        profile.setEnterpriseType(ENTERPRISE_TYPE[random.nextInt(ENTERPRISE_TYPE.length)]);

        if (includeRisk)
        {
            profile.setRiskLevel(RISK_LEVEL[random.nextInt(RISK_LEVEL.length)]);
            profile.setRiskTags(buildRiskTags(random));
        }
        return profile;
    }

    private static String buildCreditCode(long seed)
    {
        String base = "91310000" + String.format("%010d", seed % 10000000000L);
        return base.substring(0, 18);
    }

    private static String buildLegalPerson(String companyName)
    {
        if (companyName == null || companyName.length() < 2)
        {
            return "未知";
        }
        char first = companyName.charAt(0);
        char second = companyName.charAt(1);
        return first + "" + second + "先生";
    }

    private static Date randomDate(Random random)
    {
        int year = 2000 + random.nextInt(24);
        int month = 1 + random.nextInt(12);
        int day = 1 + random.nextInt(28);
        try
        {
            return new SimpleDateFormat("yyyy-MM-dd").parse(year + "-" + month + "-" + day);
        }
        catch (ParseException e)
        {
            return new Date();
        }
    }

    private static String buildRiskTags(Random random)
    {
        String first = RISK_TAGS[random.nextInt(RISK_TAGS.length)];
        String second = RISK_TAGS[random.nextInt(RISK_TAGS.length)];
        return first.equals(second) ? first : first + "," + second;
    }
}
