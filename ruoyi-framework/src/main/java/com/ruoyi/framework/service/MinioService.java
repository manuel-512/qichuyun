package com.ruoyi.framework.service;

import io.minio.*;
import io.minio.errors.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/**
 * MinIO文件服务
 *
 * @author ruoyi
 */
@Service
public class MinioService
{
    @Autowired
    private MinioClient minioClient;

    @Value("${minio.bucketName}")
    private String bucketName;

    /**
     * 上传文件
     */
    public String uploadFile(MultipartFile file) throws Exception
    {
        createBucketIfNotExists();
        String fileName = UUID.randomUUID().toString() + "-" + file.getOriginalFilename();
        minioClient.putObject(
            PutObjectArgs.builder()
                .bucket(bucketName)
                .object(fileName)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build()
        );
        return fileName;
    }

    /**
     * 下载文件
     */
    public InputStream downloadFile(String fileName) throws Exception
    {
        return minioClient.getObject(
            GetObjectArgs.builder()
                .bucket(bucketName)
                .object(fileName)
                .build()
        );
    }

    /**
     * 通过 InputStream 上传文件（供 OnlyOffice 回调保存使用）
     */
    public void uploadStream(InputStream inputStream, String fileName, String contentType) throws Exception
    {
        createBucketIfNotExists();
        minioClient.putObject(
            PutObjectArgs.builder()
                .bucket(bucketName)
                .object(fileName)
                .stream(inputStream, -1, 10485760)
                .contentType(contentType)
                .build()
        );
    }

    /**
     * 删除文件
     */
    public void deleteFile(String fileName) throws Exception
    {
        minioClient.removeObject(
            RemoveObjectArgs.builder()
                .bucket(bucketName)
                .object(fileName)
                .build()
        );
    }

    /**
     * 创建bucket
     */
    private void createBucketIfNotExists() throws Exception
    {
        boolean exists = minioClient.bucketExists(
            BucketExistsArgs.builder().bucket(bucketName).build()
        );
        if (!exists)
        {
            minioClient.makeBucket(
                MakeBucketArgs.builder().bucket(bucketName).build()
            );
        }
    }
}
