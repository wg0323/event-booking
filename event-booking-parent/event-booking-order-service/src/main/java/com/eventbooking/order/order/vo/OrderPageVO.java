package com.eventbooking.order.order.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 订单分页 VO。
 */
@Data
@Schema(description = "订单分页结果")
public class OrderPageVO {

    @Schema(description = "订单列表")
    private List<OrderVO> items;

    @Schema(description = "下一页游标，无更多时为 null")
    private String nextCursor;

    @Schema(description = "是否有更多")
    private Boolean hasMore;
}
