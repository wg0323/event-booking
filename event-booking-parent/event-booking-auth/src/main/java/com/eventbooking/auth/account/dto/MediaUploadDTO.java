package com.eventbooking.auth.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 头像上传预签名请求。
 */
@Data
@Schema(description = "头像上传预签名请求")
public class MediaUploadDTO {

    @Schema(description = "文件 Content-Type，仅支持 image/jpeg、image/png、image/webp", example = "image/jpeg")
    @NotBlank(message = "contentType 不能为空")
    private String contentType;

    @Schema(description = "原始文件名（可选，仅用于生成扩展名）", example = "avatar.jpg")
    private String fileName;
}
