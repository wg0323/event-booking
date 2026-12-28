package com.eventbooking.catalog.event.vo;

import com.eventbooking.api.ticketing.TicketTypeBriefDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 活动详情视图。
 */
@Data
@Schema(description = "活动详情视图")
public class EventDetailVO {

    @Schema(description = "活动 ID（字符串形式）", type = "string")
    private Long id;

    @Schema(description = "活动标题")
    private String title;

    @Schema(description = "活动介绍")
    private String description;

    @Schema(description = "分类编码：MUSIC/ART/TECH/SPORTS/FOOD/DESIGN")
    private String categoryCode;

    @Schema(description = "封面预签名 URL")
    private String coverUrl;

    @Schema(description = "开始时间（UTC，ISO-8601）")
    private LocalDateTime startTime;

    @Schema(description = "结束时间（UTC，ISO-8601）")
    private LocalDateTime endTime;

    @Schema(description = "开售时间（UTC）")
    private LocalDateTime saleStartTime;

    @Schema(description = "停售时间（UTC）")
    private LocalDateTime saleEndTime;

    @Schema(description = "场馆名称")
    private String venueName;

    @Schema(description = "场馆地址")
    private String address;

    @Schema(description = "城市编码")
    private String cityCode;

    @Schema(description = "主办方 ID（字符串形式）", type = "string")
    private Long organizerId;

    @Schema(description = "主办方名称")
    private String organizerName;

    @Schema(description = "最低票价（字符串金额）", type = "string")
    private BigDecimal priceMin;

    @Schema(description = "最高票价（字符串金额）", type = "string")
    private BigDecimal priceMax;

    @Schema(description = "币种 ISO 4217", example = "CNY")
    private String currency;

    @Schema(description = "票档摘要是否可用；false 表示票档服务降级，客户端应隐藏价格区")
    private Boolean priceAvailable;

    @Schema(description = "活动状态：PUBLISHED/ENDED/CANCELLED")
    private String eventStatus;

    @Schema(description = "活动版本号")
    private Integer eventVersion;

    @Schema(description = "取消原因（仅已取消活动有值）")
    private String cancelReason;

    @Schema(description = "主办方信息")
    private OrganizerBriefVO organizer;

    @Schema(description = "相册图片预签名 URL 列表")
    private List<String> galleryUrls;

    @Schema(description = "票档摘要列表")
    private List<TicketTypeBriefDTO> ticketTypes;
}
