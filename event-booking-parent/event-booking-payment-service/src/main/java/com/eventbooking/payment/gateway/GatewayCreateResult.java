package com.eventbooking.payment.gateway;

import lombok.Data;

import java.util.Map;

/**
 * 渠道下单结果（已归一化）。
 */
@Data
public class GatewayCreateResult {

    /** 渠道交易号/预下单标识 */
    private String providerTradeNo;

    /** 客户端调起参数 */
    private Map<String, String> clientPayload;
}
