package com.ruoyi.common.utils.aliyun;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ResponseHeaderOverrides;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.InputStream;
import java.net.URL;
import java.util.Date;

/**
 * 阿里云OSS工具类
 */
@Component
public class AliOssUtil {

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.accessKeyId}")
    private String accessKeyId;

    @Value("${aliyun.oss.accessKeySecret}")
    private String accessKeySecret;

    @Value("${aliyun.oss.bucketName}")
    private String bucketName;

    @Value("${server.public-url:http://localhost:8080}")
    private String serverPublicUrl;

    /**
     * 上传文件到OSS
     */
    public String uploadFile(String fileName, InputStream inputStream) throws Exception {
        OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        try {
            String sanitizedFileName = fileName.replace(" ", "_");
            String objectName = "audio/" + System.currentTimeMillis() + "_" + sanitizedFileName;

            com.aliyun.oss.model.ObjectMetadata metadata = new com.aliyun.oss.model.ObjectMetadata();
            metadata.setContentType("audio/wav");
            metadata.setContentDisposition("inline");
            metadata.setCacheControl("no-cache");

            ossClient.putObject(bucketName, objectName, inputStream, metadata);
            ossClient.setObjectAcl(bucketName, objectName, CannedAccessControlList.PublicRead);

            return "https://" + bucketName + "." + endpoint.replace("https://", "").replace("http://", "") + "/" + objectName;
        } finally {
            ossClient.shutdown();
        }
    }

    /**
     * 生成带签名的URL，覆盖Content-Disposition
     */
    public String generateSignedUrl(String fileUrl) throws Exception {
        OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        try {
            String objectName = fileUrl.substring(fileUrl.indexOf("/audio/") + 1);
            Date expiration = new Date(System.currentTimeMillis() + 3600 * 1000);

            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucketName, objectName);
            request.setExpiration(expiration);

            ResponseHeaderOverrides overrides = new ResponseHeaderOverrides();
            overrides.setContentDisposition("inline");
            overrides.setContentType("audio/wav");
            request.setResponseHeaders(overrides);

            URL signedUrl = ossClient.generatePresignedUrl(request);
            return signedUrl.toString().replace("http://", "https://");
        } finally {
            ossClient.shutdown();
        }
    }
}
