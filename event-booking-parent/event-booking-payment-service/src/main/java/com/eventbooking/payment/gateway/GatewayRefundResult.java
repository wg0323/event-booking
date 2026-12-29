package com.eventbooking.payment.gateway;

import lombok.Data;

/**
 * 渠道退款结果（已归一化）。
 */
@Data
public class GatewayRefundResult {

    /** 归一化退款状态：SUCCEEDED/PROCESSING/FAILED */
    private String status;

    /** 渠道退款单号 */
    private String providerRefundId;

    /** 失败编码 */
    private String failureCode;
}
