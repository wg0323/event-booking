package com.eventbooking.ticketing.ticket.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 主办方新建票档请求。
 */
@Data
@Schema(description = "新建票档请求")
public class TicketTypeCreateDTO {

    @Schema(description = "票档名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "票档名称不能为空")
    @Size(max = 100, message = "票档名称不能超过 100 个字符")
    private String name;

    @Schema(description = "票档说明")
    @Size(max = 500, message = "票档说明不能超过 500 个字符")
    private String description;

    @Schema(description = "票面单价（元）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.00", message = "价格不能为负数")
    private BigDecimal priceAmount;

    @Schema(description = "币种 ISO 4217，默认 CNY")
    private String currency;

    @Schema(description = "总库存", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "总库存不能为空")
    @Min(value = 1, message = "总库存至少为 1")
    private Integer totalStock;

    @Schema(description = "每单最少购买张数")
    @Min(value = 1, message = "最少购买张数至少为 1")
    private Integer minPerOrder;

    @Schema(description = "每单最多购买张数")
    @Min(value = 1, message = "最多购买张数至少为 1")
    @Max(value = 99, message = "最多购买张数不能超过 99")
    private Integer maxPerOrder;

    @Schema(description = "售卖开始时间（UTC）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "售卖开始时间不能为空")
    private LocalDateTime saleStartTime;

    @Schema(description = "售卖结束时间（UTC）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "售卖结束时间不能为空")
    private LocalDateTime saleEndTime;
}
