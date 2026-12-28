package com.eventbooking.framework.storage.service.impl;

import com.eventbooking.framework.storage.config.StorageProperties;
import com.eventbooking.framework.storage.service.StorageService;
import com.eventbooking.framework.storage.vo.StorageUploadVO;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.concurrent.TimeUnit;

/**
 * MinIO 预签名实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinioStorageServiceImpl implements StorageService {

    private final StorageProperties properties;

    private volatile MinioClient minioClient;

    @Override
    public String presignedGetUrl(String objectKey) {
        if (!StringUtils.hasText(objectKey) || !isConfigured()) {
            return null;
        }
        try {
            return client().getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET)
                    .bucket(properties.getBucket())
                    .object(stripLeadingSlash(objectKey))
                    .expiry(Math.min(properties.getPresignExpiryDays(), 7), TimeUnit.DAYS)
                    .build());
        } catch (Exception e) {
            log.warn("生成对象预签名 URL 失败 objectKey={}", objectKey, e);
            return null;
        }
    }

    @Override
    public StorageUploadVO presignedPutUrl(String objectKey, String contentType) {
        if (!isConfigured()) {
            return null;
        }
        try {
            String url = client().getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.PUT)
                    .bucket(properties.getBucket())
                    .object(stripLeadingSlash(objectKey))
                    .expiry(properties.getUploadExpiryMinutes(), TimeUnit.MINUTES)
                    .build());
            StorageUploadVO vo = new StorageUploadVO();
            vo.setUploadUrl(url);
            vo.setObjectKey(objectKey);
            vo.setExpiresInSeconds(properties.getUploadExpiryMinutes() * 60);
            return vo;
        } catch (Exception e) {
            log.warn("生成对象预签名上传 URL 失败 objectKey={}", objectKey, e);
            return null;
        }
    }

    private boolean isConfigured() {
        return StringUtils.hasText(properties.getEndpoint())
                && StringUtils.hasText(properties.getAccessKey())
                && StringUtils.hasText(properties.getSecretKey());
    }

    private MinioClient client() {
        if (minioClient == null) {
            synchronized (this) {
                if (minioClient == null) {
                    minioClient = MinioClient.builder()
                            .endpoint(properties.getEndpoint())
                            .credentials(properties.getAccessKey(), properties.getSecretKey())
                            .region("us-east-1")
                            .build();
                }
            }
        }
        return minioClient;
    }

    private String stripLeadingSlash(String objectKey) {
        return objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
    }
}
