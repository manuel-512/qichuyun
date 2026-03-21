package com.ruoyi.common.utils.tencent;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.region.Region;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.InputStream;

@Component
public class TencentCosUtil {

    @Value("${tencent.cos.secretId}")
    private String secretId;

    @Value("${tencent.cos.secretKey}")
    private String secretKey;

    @Value("${tencent.cos.region}")
    private String region;

    @Value("${tencent.cos.bucketName}")
    private String bucketName;

    public String uploadFile(String fileName, InputStream inputStream) throws Exception {
        COSCredentials cred = new BasicCOSCredentials(secretId, secretKey);
        ClientConfig clientConfig = new ClientConfig(new Region(region));
        COSClient cosClient = new COSClient(cred, clientConfig);

        try {
            String sanitizedFileName = fileName.replace(" ", "_");
            String key = "audio/" + System.currentTimeMillis() + "_" + sanitizedFileName;

            byte[] bytes = inputStream.readAllBytes();
            java.io.ByteArrayInputStream byteStream = new java.io.ByteArrayInputStream(bytes);

            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentType("audio/wav");
            metadata.setContentLength(bytes.length);

            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, key, byteStream, metadata);
            cosClient.putObject(putObjectRequest);

            return "https://" + bucketName + ".cos." + region + ".myqcloud.com/" + key;
        } finally {
            cosClient.shutdown();
        }
    }
}
