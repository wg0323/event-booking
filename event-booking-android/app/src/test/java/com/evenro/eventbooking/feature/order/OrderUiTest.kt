package com.evenro.eventbooking.feature.order

import com.evenro.eventbooking.core.model.TicketType
import com.evenro.eventbooking.core.model.VoucherCheck
import com.evenro.eventbooking.core.network.ErrorMapper
import com.evenro.eventbooking.core.common.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderUiTest {

    private fun ticketType(id: String, price: String, min: Int = 1, max: Int = 4, stock: Int? = 10) = TicketType(
        id = id,
        eventId = "e1",
        name = "标准票",
        priceAmount = price,
        minPerOrder = min,
        maxPerOrder = max,
        remainingStock = stock,
        saleStatus = "ON_SALE",
    )

    private fun content(
        quantity: Int = 2,
        voucher: VoucherCheck? = null,
    ) = BuyTicketUiState.Content(
        eventId = "e1",
        title = "演出",
        ticketTypes = listOf(ticketType("t1", "100.00")),
        selectedTicketTypeId = "t1",
        quantity = quantity,
        voucherCheck = voucher,
    )

    @Test
    fun should_calculate_total_and_payable_with_voucher() {
        val plain = content(quantity = 2)
        assertEquals("200.00", plain.totalAmount)
        assertEquals("200.00", plain.payableAmount)

        val withVoucher = content(
            quantity = 2,
            voucher = VoucherCheck(valid = true, discountAmount = "20.00"),
        )
        assertEquals("200.00", withVoucher.totalAmount)
        assertEquals("180.00", withVoucher.payableAmount)
    }

    @Test
    fun should_never_show_negative_payable_when_discount_exceeds_total() {
        val discounted = content(
            quantity = 1,
            voucher = VoucherCheck(valid = true, discountAmount = "150.00"),
        )
        assertEquals("0.00", discounted.payableAmount)
    }

    @Test
    fun should_map_order_and_payment_error_codes_to_server_message() {
        val error = com.evenro.eventbooking.core.network.ApiException(
            code = "TICKETING_STOCK_UNAVAILABLE",
            httpStatus = 409,
            serverMessage = "余票不足",
        )
        val ui = ErrorMapper.toUiText(error)
        assertTrue(ui is UiText.Raw)
        assertEquals("余票不足", (ui as UiText.Raw).value)
    }

    @Test
    fun should_mark_order_flags_by_status() {
        val base = com.evenro.eventbooking.core.model.Order(id = "1", orderNo = "O1", orderStatus = "PAID")
        assertTrue(base.isPaid)
        assertEquals(false, base.isClosed)
        assertEquals(false, base.isRefunded)
    }
}
