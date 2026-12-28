package com.eventbooking.api.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量用户查询请求。
 */
@Data
@Schema(description = "批量用户查询请求")
public class UserBatchQueryDTO {

    @Schema(description = "用户 ID 列表", type = "array")
    private List<Long> userIds;
}
