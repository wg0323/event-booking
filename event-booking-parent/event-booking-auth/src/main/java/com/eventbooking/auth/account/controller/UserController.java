package com.eventbooking.auth.account.controller;

import com.eventbooking.auth.account.dto.MediaUploadDTO;
import com.eventbooking.auth.account.dto.UserInterestUpdateDTO;
import com.eventbooking.auth.account.dto.UserUpdateDTO;
import com.eventbooking.auth.account.service.UserService;
import com.eventbooking.auth.account.vo.UserProfileVO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.framework.idempotent.Idempotent;
import com.eventbooking.framework.security.CurrentUserProvider;
import com.eventbooking.framework.storage.vo.StorageUploadVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户资料接口。
 */
@Tag(name = "用户资料", description = "当前登录用户的资料查询、更新、兴趣偏好与头像上传")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final CurrentUserProvider currentUserProvider;

    @Operation(summary = "查询当前用户资料", description = "返回当前登录用户的资料、兴趣与引导状态")
    @ApiResponse(responseCode = "200", description = "查询成功，返回用户资料")
    @ApiResponse(responseCode = "401", description = "未登录或会话失效")
    @GetMapping("/users/me")
    public Result<UserProfileVO> getMe() {
        return Result.ok(userService.getProfile(currentUserId()));
    }

    @Operation(summary = "更新当前用户资料", description = "仅更新请求体中非空的字段；城市/国家编码需在白名单内")
    @ApiResponse(responseCode = "200", description = "更新成功，返回最新用户资料")
    @ApiResponse(responseCode = "400", description = "参数不合法")
    @Idempotent
    @PatchMapping("/users/me")
    public Result<UserProfileVO> updateMe(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody UserUpdateDTO dto) {
        return Result.ok(userService.updateProfile(currentUserId(), dto));
    }

    @Operation(summary = "保存当前用户兴趣分类", description = "覆盖保存 0~3 个合法分类编码；引导跳过时允许 0~2 个")
    @ApiResponse(responseCode = "200", description = "保存成功，返回最新用户资料")
    @ApiResponse(responseCode = "400", description = "分类编码非法或超过 3 个")
    @Idempotent
    @PutMapping("/users/me/interests")
    public Result<UserProfileVO> updateInterests(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody UserInterestUpdateDTO dto) {
        return Result.ok(userService.updateInterests(currentUserId(), dto));
    }

    @Operation(summary = "获取头像上传预签名 URL", description = "返回带 avatar/ 前缀对象 key 的预签名 PUT 地址，有效期 15 分钟")
    @ApiResponse(responseCode = "200", description = "生成成功，返回预签名上传信息")
    @ApiResponse(responseCode = "400", description = "文件类型不支持")
    @Idempotent
    @PostMapping("/media/upload-url")
    public Result<StorageUploadVO> createAvatarUploadUrl(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]，同一操作重试必须复用", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要 sha-256=:<base64>:，由客户端按实际 body 计算", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Valid @RequestBody MediaUploadDTO dto) {
        return Result.ok(userService.createAvatarUploadUrl(currentUserId(), dto));
    }

    private Long currentUserId() {
        String userId = currentUserProvider.getUserId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(userId);
    }
}
