package com.eventbooking.auth.auth.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 邮箱验证码实体（verification_code）。
 */
@Data
@TableName("verification_code")
public class VerificationCode {

    /** 验证码记录 ID（雪花） */
    @TableId
    private Long id;

    /** 验证目标（邮箱） */
    private String target;

    /** 场景：REGISTER-注册，RESET_PASSWORD-重置密码，CHANGE_EMAIL-换绑邮箱 */
    private String scene;

    /** 验证码 HMAC-SHA256 哈希 */
    private String codeHash;

    /** 过期时间（UTC） */
    private LocalDateTime expiresTime;

    /** 已尝试校验次数 */
    private Integer attemptCount;

    /** 使用时间（UTC） */
    private LocalDateTime usedTime;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
