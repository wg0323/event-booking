package com.eventbooking.api.ticketing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 票档简要信息（跨服务共享契约）。
 */
@Data
@Schema(description = "票档简要信息")
public class TicketTypeBriefDTO {

    @Schema(description = "票档 ID", type = "string")
    private Long id;

    @Schema(description = "所属活动 ID", type = "string")
    private Long eventId;

    @Schema(description = "票档名称")
    private String name;

    @Schema(description = "票档说明")
    private String description;

    @Schema(description = "票面价格（字符串形式的十进制金额）", example = "128.00", type = "string")
    private BigDecimal priceAmount;

    @Schema(description = "币种 ISO 4217", example = "CNY")
    private String currency;

    @Schema(description = "售卖开始时间（UTC）")
    private LocalDateTime saleStartTime;

    @Schema(description = "售卖结束时间（UTC）")
    private LocalDateTime saleEndTime;

    @Schema(description = "每单最少购买张数")
    private Integer minPerOrder;

    @Schema(description = "每单最多购买张数")
    private Integer maxPerOrder;

    @Schema(description = "可售状态：NOT_ON_SALE/ON_SALE/SOLD_OUT/ENDED/INACTIVE")
    private String saleStatus;

    @Schema(description = "剩余可售库存（总库存 - 已售 - 已锁定）")
    private Integer remainingStock;

    @Schema(description = "是否启用：true-启用，false-停用")
    private Boolean active;
}
