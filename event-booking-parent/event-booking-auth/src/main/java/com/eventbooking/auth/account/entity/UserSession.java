package com.eventbooking.auth.account.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户会话实体（user_session）。
 */
@Data
@TableName("user_session")
public class UserSession {

    /** 会话 ID（雪花，作为 JWT 的 sid） */
    @TableId
    private Long id;

    /** 用户 ID */
    private Long userId;

    /** refresh token 的 SHA-256 哈希 */
    private String refreshTokenHash;

    /** 设备标识 */
    private String deviceId;

    /** 设备名称 */
    private String deviceName;

    /** 会话过期时间（UTC） */
    private LocalDateTime expiresTime;

    /** 撤销时间（UTC） */
    private LocalDateTime revokedTime;

    /** 最近活跃时间（UTC） */
    private LocalDateTime lastActiveTime;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
