package com.eventbooking.auth.account.controller;

import com.eventbooking.api.auth.UserBatchQueryDTO;
import com.eventbooking.api.auth.UserBriefDTO;
import com.eventbooking.auth.account.service.UserService;
import com.eventbooking.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 账号服务内部接口（服务间 Feign 只读批量查询）。
 */
@Tag(name = "账号内部接口", description = "服务间批量查询用户展示资料，不经网关对外暴露")
@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserService userService;

    @Operation(summary = "批量查询用户简要资料", description = "按用户 ID 列表批量返回昵称与头像，供其他服务展示使用")
    @ApiResponse(responseCode = "200", description = "查询成功")
    @PostMapping("/batch")
    public Result<List<UserBriefDTO>> batchGet(@RequestBody UserBatchQueryDTO query) {
        return Result.ok(userService.batchGetUsers(query == null ? null : query.getUserIds()));
    }
}
