package com.eventbooking.catalog.organizer.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 主办方收款账户实体（organizer_payout_account）。
 */
@Data
@TableName("organizer_payout_account")
public class OrganizerPayoutAccount {

    /** 收款账户绑定 ID（雪花） */
    @TableId
    private Long id;

    /** 主办方 ID */
    private Long organizerId;

    /** 支付渠道：WECHAT/ALIPAY */
    private String provider;

    /** 渠道侧商户/收款账户标识 */
    private String providerAccountId;

    /** 收款账户状态：PENDING-待开通，ACTIVE-可用，RESTRICTED-受限 */
    private String accountStatus;

    /** 是否允许收款：0-否，1-是 */
    @TableField("is_payouts_enabled")
    private Integer payoutsEnabled;

    /** 创建时间（UTC） */
    private LocalDateTime createTime;

    /** 更新时间（UTC） */
    private LocalDateTime updateTime;
}
