package com.eventbooking.catalog.event.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动媒体实体（event_media）。
 */
@Data
@TableName("event_media")
public class EventMedia {

    /** 主键 ID（雪花） */
    @TableId
    private Long id;

    /** 活动 ID */
    private Long eventId;

    /** 对象 key（event/ 前缀） */
    private String objectKey;

    /** 媒体类型：COVER-封面，GALLERY-相册 */
    private String mediaType;

    /** 排序号，越小越靠前 */
    private Integer sortNo;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
