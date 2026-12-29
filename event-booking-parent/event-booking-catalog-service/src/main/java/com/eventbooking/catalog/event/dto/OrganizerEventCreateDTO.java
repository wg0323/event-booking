package com.eventbooking.catalog.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 主办方创建活动草稿请求。
 */
@Data
@Schema(description = "主办方创建活动请求")
public class OrganizerEventCreateDTO {

    @Schema(description = "活动标题", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "活动标题不能为空")
    @Size(max = 200, message = "活动标题不能超过 200 个字符")
    private String title;

    @Schema(description = "活动详情介绍")
    private String description;

    @Schema(description = "分类编码：MUSIC/ART/TECH/SPORTS/FOOD/DESIGN", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "分类编码不能为空")
    private String categoryCode;

    @Schema(description = "封面对象 key（event/ 前缀）")
    @Size(max = 255, message = "封面对象 key 过长")
    private String coverObjectKey;

    @Schema(description = "活动开始时间（UTC）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    @Schema(description = "活动结束时间（UTC）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;

    @Schema(description = "活动时区 IANA，默认 Asia/Shanghai")
    @Size(max = 64, message = "时区过长")
    private String timezone;

    @Schema(description = "场馆名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "场馆名称不能为空")
    @Size(max = 128, message = "场馆名称不能超过 128 个字符")
    private String venueName;

    @Schema(description = "场馆详细地址", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "场馆地址不能为空")
    @Size(max = 255, message = "场馆地址不能超过 255 个字符")
    private String address;

    @Schema(description = "城市编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "城市编码不能为空")
    private String cityCode;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "开售时间（UTC）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "开售时间不能为空")
    private LocalDateTime saleStartTime;

    @Schema(description = "停售时间（UTC）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "停售时间不能为空")
    private LocalDateTime saleEndTime;

    @Schema(description = "币种 ISO 4217，默认 CNY")
    @Size(max = 8, message = "币种编码过长")
    private String currency;
}
