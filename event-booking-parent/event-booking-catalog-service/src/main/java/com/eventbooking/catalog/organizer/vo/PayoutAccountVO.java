package com.eventbooking.catalog.organizer.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 主办方收款账户 VO。
 */
@Data
@Schema(description = "主办方收款账户")
public class PayoutAccountVO {

    @Schema(description = "收款账户绑定 ID", type = "string")
    private Long id;

    @Schema(description = "支付渠道：WECHAT/ALIPAY")
    private String provider;

    @Schema(description = "渠道侧账户标识")
    private String providerAccountId;

    @Schema(description = "收款账户状态：PENDING/ACTIVE/RESTRICTED")
    private String accountStatus;

    @Schema(description = "是否允许收款")
    private Boolean payoutsEnabled;
}
