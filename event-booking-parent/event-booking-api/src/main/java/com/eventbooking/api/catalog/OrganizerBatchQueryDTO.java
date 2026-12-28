package com.eventbooking.api.catalog;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 批量主办方简要信息查询请求。
 */
@Data
@Schema(description = "批量主办方简要信息查询请求")
public class OrganizerBatchQueryDTO {

    @Schema(description = "主办方 ID 列表", type = "array")
    private List<Long> organizerIds;
}
