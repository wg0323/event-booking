package com.eventbooking.order.voucher.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VoucherCalculatorTest {

    @Test
    void should_calculate_fixed_discount_when_fixed_type() {
        assertEquals(new BigDecimal("20.00"), VoucherCalculator.calculate(
                "FIXED", new BigDecimal("20.00"), null, new BigDecimal("299.00")));
        assertEquals(new BigDecimal("50.00"), VoucherCalculator.calculate(
                "FIXED", new BigDecimal("80.00"), null, new BigDecimal("50.00")));
    }

    @Test
    void should_apply_percent_cap_when_percent_type() {
        assertEquals(new BigDecimal("40.00"), VoucherCalculator.calculate(
                "PERCENT", new BigDecimal("20"), null, new BigDecimal("200.00")));
        assertEquals(new BigDecimal("30.00"), VoucherCalculator.calculate(
                "PERCENT", new BigDecimal("20"), new BigDecimal("30.00"), new BigDecimal("200.00")));
    }

    @Test
    void should_not_return_negative_or_exceed_total() {
        assertEquals(new BigDecimal("0.00"), VoucherCalculator.calculate(
                "FIXED", new BigDecimal("-5"), null, new BigDecimal("100.00")));
        assertEquals(new BigDecimal("100.00"), VoucherCalculator.calculate(
                "FIXED", new BigDecimal("150"), null, new BigDecimal("100.00")));
    }
}
