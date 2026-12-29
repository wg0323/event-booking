package com.eventbooking.catalog.review.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评价资格本地投影实体（review_eligibility）。
 */
@Data
@TableName("review_eligibility")
public class ReviewEligibility {

    /** 主键 ID（雪花） */
    @TableId
    private Long id;

    /** 活动 ID */
    private Long eventId;

    /** 用户 ID */
    private Long userId;

    /** 订单 ID */
    private Long orderId;

    /** 评价资格状态：ACTIVE-有效，REVOKED-已撤销 */
    private String eligibilityStatus;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
