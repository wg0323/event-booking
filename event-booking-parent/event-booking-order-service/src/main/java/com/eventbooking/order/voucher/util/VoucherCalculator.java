package com.eventbooking.order.voucher.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 优惠码优惠金额计算工具。
 */
public final class VoucherCalculator {

    private VoucherCalculator() {
    }

    /**
     * 计算优惠金额：FIXED 为立减固定金额；PERCENT 的 discountValue 表示折扣百分比（如 20 表示减 20%），
     * 可受 maxDiscountAmount 封顶；优惠金额不超过票面总额。
     */
    public static BigDecimal calculate(String discountType, BigDecimal discountValue, BigDecimal maxDiscountAmount,
                                       BigDecimal totalAmount) {
        BigDecimal total = totalAmount == null ? BigDecimal.ZERO : totalAmount;
        BigDecimal value = discountValue == null ? BigDecimal.ZERO : discountValue;
        BigDecimal discount;
        if ("PERCENT".equalsIgnoreCase(discountType)) {
            discount = total.multiply(value).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            if (maxDiscountAmount != null && discount.compareTo(maxDiscountAmount) > 0) {
                discount = maxDiscountAmount;
            }
        } else {
            discount = value;
        }
        if (discount.compareTo(total) > 0) {
            discount = total;
        }
        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            discount = BigDecimal.ZERO;
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }
}
