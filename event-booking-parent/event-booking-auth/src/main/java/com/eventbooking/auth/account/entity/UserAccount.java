package com.eventbooking.auth.account.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户账号实体（user_account）。
 */
@Data
@TableName("user_account")
public class UserAccount {

    /** 用户 ID（雪花） */
    @TableId
    private Long id;

    /** 登录邮箱（小写存储） */
    private String email;

    /** 密码哈希（BCrypt，禁止明文） */
    private String passwordHash;

    /** 用户昵称 */
    private String displayName;

    /** 头像对象 key（avatar/ 前缀） */
    private String avatarObjectKey;

    /** 生日 */
    private LocalDate birthDate;

    /** 城市编码（15 个种子城市之一） */
    private String cityCode;

    /** 国家/地区编码 */
    private String countryCode;

    /** 个人简介 */
    private String bio;

    /** 账号状态：ACTIVE-正常，DISABLED-禁用，DELETED-已注销 */
    private String accountStatus;

    /** 是否完成引导：false-否，true-是 */
    @TableField("is_onboarding_completed")
    private Boolean onboardingCompleted;

    /** 邮箱验证时间（UTC） */
    private LocalDateTime emailVerifiedTime;

    /** 最近登录时间（UTC） */
    private LocalDateTime lastLoginTime;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
