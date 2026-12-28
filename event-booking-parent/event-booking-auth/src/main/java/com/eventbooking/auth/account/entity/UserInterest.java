package com.eventbooking.auth.account.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户兴趣分类实体（user_interest）。
 */
@Data
@TableName("user_interest")
public class UserInterest {

    /** 主键 ID（雪花） */
    @TableId
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** 兴趣分类编码：MUSIC/ART/TECH/SPORTS/FOOD/DESIGN */
    private String categoryCode;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
