package com.eventbooking.framework.storage.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 预签名上传信息。
 */
@Data
@Schema(description = "预签名上传信息")
public class StorageUploadVO {

    @Schema(description = "预签名上传 URL", example = "http://10.0.2.2:9000/event-booking/avatar/xxx.png?X-Amz-Signature=...")
    private String uploadUrl;

    @Schema(description = "对象 key", example = "avatar/3f2c9c0e.png")
    private String objectKey;

    @Schema(description = "上传 URL 有效秒数", example = "900")
    private Integer expiresInSeconds;
}
