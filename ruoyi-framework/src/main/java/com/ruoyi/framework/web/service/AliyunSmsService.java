package com.ruoyi.framework.web.service;

import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.dysmsapi.model.v20170525.SendSmsRequest;
import com.aliyuncs.dysmsapi.model.v20170525.SendSmsResponse;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.profile.DefaultProfile;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.config.properties.AliyunSmsProperties;

/**
 * 阿里云短信发送服务
 */
@Component
public class AliyunSmsService
{
    private static final String REGION_ID = "cn-hangzhou";

    private static final String OK = "OK";

    @Autowired
    private AliyunSmsProperties properties;

    public void sendLoginCode(String phonenumber, String code)
    {
        sendCode(phonenumber, code, properties.getTemplates().getLogin());
    }

    public void sendRegisterCode(String phonenumber, String code)
    {
        String template = StringUtils.defaultIfEmpty(properties.getTemplates().getRegister(),
                properties.getTemplates().getLogin());
        sendCode(phonenumber, code, template);
    }

    private void sendCode(String phonenumber, String code, String templateCode)
    {
        if (!properties.isEnabled())
        {
            throw new ServiceException("短信服务未启用");
        }
        if (StringUtils.isAnyEmpty(properties.getAccessKeyId(), properties.getAccessKeySecret(),
                properties.getSignName(), templateCode))
        {
            throw new ServiceException("短信服务配置不完整");
        }

        DefaultProfile profile = DefaultProfile.getProfile(REGION_ID, properties.getAccessKeyId(),
                properties.getAccessKeySecret());
        IAcsClient client = new DefaultAcsClient(profile);

        SendSmsRequest request = new SendSmsRequest();
        request.setPhoneNumbers(phonenumber);
        request.setSignName(properties.getSignName());
        request.setTemplateCode(templateCode);
        request.setTemplateParam("{\"code\":\"" + code + "\"}");

        try
        {
            SendSmsResponse response = client.getAcsResponse(request);
            if (!Objects.equals(OK, response.getCode()))
            {
                throw new ServiceException("短信发送失败：" + StringUtils.defaultIfEmpty(response.getMessage(), response.getCode()));
            }
        }
        catch (ClientException e)
        {
            throw new ServiceException("短信发送失败：" + e.getErrMsg());
        }
    }
}
