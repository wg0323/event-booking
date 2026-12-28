package com.eventbooking.catalog.event.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 活动信息实体（event_info）。
 */
@Data
@TableName("event_info")
public class EventInfo {

    /** 活动 ID（雪花） */
    @TableId
    private Long id;

    /** 主办方 ID */
    private Long organizerId;

    /** 活动标题 */
    private String title;

    /** 活动详情介绍 */
    private String description;

    /** 分类编码：MUSIC/ART/TECH/SPORTS/FOOD/DESIGN */
    private String categoryCode;

    /** 封面对象 key（event/ 前缀） */
    private String coverObjectKey;

    /** 活动开始时间（UTC） */
    private LocalDateTime startTime;

    /** 活动结束时间（UTC） */
    private LocalDateTime endTime;

    /** 活动时区（IANA） */
    private String timezone;

    /** 场馆名称 */
    private String venueName;

    /** 场馆详细地址 */
    private String address;

    /** 城市编码 */
    private String cityCode;

    /** 纬度 */
    private BigDecimal latitude;

    /** 经度 */
    private BigDecimal longitude;

    /** 开售时间（UTC） */
    private LocalDateTime saleStartTime;

    /** 停售时间（UTC） */
    private LocalDateTime saleEndTime;

    /** 币种 ISO 4217 */
    private String currency;

    /** 活动状态：DRAFT-草稿，PUBLISHED-已发布，ENDED-已结束，CANCELLED-已取消 */
    private String eventStatus;

    /** 售卖模式：NORMAL-普通模式，HOT_QUEUE-热门排队模式 */
    private String saleMode;

    /** 活动版本号，实质变更递增 */
    private Integer eventVersion;

    /** 推荐权重，越大越靠前 */
    private Integer recommendWeight;

    /** 取消原因 */
    private String cancelReason;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
