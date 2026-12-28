package com.eventbooking.catalog.organizer.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 主办方资料实体（organizer_profile）。
 */
@Data
@TableName("organizer_profile")
public class OrganizerProfile {

    /** 主办方 ID（雪花） */
    @TableId
    private Long id;

    /** 所属用户 ID */
    private Long userId;

    /** 主办方名称 */
    private String name;

    /** 主办方简介 */
    private String bio;

    /** 头像对象 key（avatar/ 前缀） */
    private String avatarObjectKey;

    /** 联系邮箱 */
    private String contactEmail;

    /** 主办方状态：PENDING-待审核，ACTIVE-正常，SUSPENDED-已停用 */
    private String organizerStatus;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
