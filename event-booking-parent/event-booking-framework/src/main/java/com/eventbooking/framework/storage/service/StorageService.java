package com.eventbooking.framework.storage.service;

import com.eventbooking.framework.storage.vo.StorageUploadVO;

/**
 * 对象存储适配（预签名）。
 */
public interface StorageService {

    /**
     * 生成对象的预签名访问 URL；对象存储未配置或异常时返回 null。
     */
    String presignedGetUrl(String objectKey);

    /**
     * 生成带对象 key 的预签名上传信息。
     */
    StorageUploadVO presignedPutUrl(String objectKey, String contentType);
}
