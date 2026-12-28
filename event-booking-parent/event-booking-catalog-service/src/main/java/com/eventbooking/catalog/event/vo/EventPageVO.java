package com.eventbooking.catalog.event.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 活动游标分页视图。
 */
@Data
@Schema(description = "活动游标分页视图")
public class EventPageVO {

    @Schema(description = "当前页活动列表")
    private List<EventSummaryVO> items;

    @Schema(description = "满足筛选条件的总数量")
    private Integer total;

    @Schema(description = "下一页游标；没有下一页时为 null")
    private String nextCursor;

    @Schema(description = "是否还有下一页")
    private Boolean hasMore;
}
