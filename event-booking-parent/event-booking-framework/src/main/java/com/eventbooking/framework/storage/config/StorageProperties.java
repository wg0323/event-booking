package com.eventbooking.framework.storage.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 对象存储配置（MinIO）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "event-booking.storage")
public class StorageProperties {

    /** 客户端可访问的 MinIO 地址（用于生成预签名 URL） */
    private String endpoint;

    /** Access Key */
    private String accessKey;

    /** Secret Key */
    private String secretKey;

    /** 存储桶名称 */
    private String bucket = "event-booking";

    /** 预签名 GET 有效期（天，最大 7） */
    private int presignExpiryDays = 7;

    /** 预签名 PUT 有效期（分钟） */
    private int uploadExpiryMinutes = 15;
}
