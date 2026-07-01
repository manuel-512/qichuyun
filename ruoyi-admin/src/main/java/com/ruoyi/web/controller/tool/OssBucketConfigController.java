package com.ruoyi.web.controller.tool;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.BucketInfo;
import com.aliyun.oss.model.OSSObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.OutputStream;

@RestController
@RequestMapping("/tool/oss")
public class OssBucketConfigController {

    @Value("${aliyun.oss.endpoint}")
    private String endpoint;

    @Value("${aliyun.oss.accessKeyId}")
    private String accessKeyId;

    @Value("${aliyun.oss.accessKeySecret}")
    private String accessKeySecret;

    @Value("${aliyun.oss.bucketName}")
    private String bucketName;

    @GetMapping("/checkBucket")
    public String checkBucketConfig() {
        OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        try {
            BucketInfo info = ossClient.getBucketInfo(bucketName);
            return "Bucket信息: " + info.toString();
        } catch (Exception e) {
            return "错误: " + e.getMessage();
        } finally {
            ossClient.shutdown();
        }
    }

    @GetMapping("/proxy/**")
    public void proxyFile(HttpServletRequest request, HttpServletResponse response) throws Exception {
        String path = request.getRequestURI();
        String objectName = path.substring(path.indexOf("/proxy/") + 7);

        OSS ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        try {
            OSSObject ossObject = ossClient.getObject(bucketName, objectName);
            response.setContentType("audio/wav");
            response.setHeader("Content-Disposition", "inline");

            try (InputStream in = ossObject.getObjectContent();
                 OutputStream out = response.getOutputStream()) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }
        } finally {
            ossClient.shutdown();
        }
    }
}
