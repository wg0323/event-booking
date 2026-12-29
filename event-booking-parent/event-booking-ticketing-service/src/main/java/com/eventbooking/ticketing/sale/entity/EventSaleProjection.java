package com.eventbooking.ticketing.sale.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动售卖投影实体（event_sale_projection），消费 catalog.event.* 维护。
 */
@Data
@TableName("event_sale_projection")
public class EventSaleProjection {

    /** 主键 ID（雪花） */
    @TableId
    private Long id;

    /** 活动 ID */
    private Long eventId;

    /** 活动状态：DRAFT/PUBLISHED/ENDED/CANCELLED */
    private String eventStatus;

    /** 活动版本号 */
    private Integer eventVersion;

    /** 售卖模式：NORMAL/HOT_QUEUE */
    private String saleMode;

    /** 活动标题快照 */
    private String title;

    /** 封面对象 key 快照 */
    private String coverObjectKey;

    /** 场馆名称快照 */
    private String venueName;

    /** 活动开始时间快照（UTC） */
    private LocalDateTime startTime;

    /** 活动结束时间快照（UTC） */
    private LocalDateTime endTime;

    /** 开售时间快照（UTC） */
    private LocalDateTime saleStartTime;

    /** 停售时间快照（UTC） */
    private LocalDateTime saleEndTime;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
