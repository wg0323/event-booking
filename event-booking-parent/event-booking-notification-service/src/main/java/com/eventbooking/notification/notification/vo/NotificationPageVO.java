package com.eventbooking.notification.notification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 通知游标分页视图。
 */
@Data
@Schema(description = "通知游标分页视图")
public class NotificationPageVO {

    @Schema(description = "当前页通知列表（按创建时间倒序）")
    private List<NotificationVO> items;

    @Schema(description = "下一页游标；没有下一页时为 null")
    private String nextCursor;

    @Schema(description = "是否还有下一页")
    private Boolean hasMore;

    @Schema(description = "当前用户未读通知总数")
    private Integer unreadCount;
}
