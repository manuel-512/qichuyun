package com.ruoyi.system.service;

import com.ruoyi.system.domain.OperationCompanyProfile;

/**
 * 企业信息查询服务接口
 *
 * @author 阿然
 */
public interface IEnterpriseInfoService
{
    /**
     * 根据企业名称查询企业工商信息
     *
     * @param companyName 企业名称
     * @param includeRisk 是否包含风险信息
     * @return 企业画像信息（不存在返回null）
     */
    OperationCompanyProfile queryByName(String companyName, boolean includeRisk);

    /**
     * 验证API令牌是否有效
     */
    boolean validateToken(String token);

    /**
     * 判断服务是否可用
     */
    boolean isAvailable();
}
