package com.evenro.eventbooking.core.data

import com.evenro.eventbooking.core.model.Order
import com.evenro.eventbooking.core.model.OrderPage
import com.evenro.eventbooking.core.model.PayInfo
import com.evenro.eventbooking.core.model.Ticket
import com.evenro.eventbooking.core.model.VoucherCheck
import com.evenro.eventbooking.core.network.ApiExecutor
import com.evenro.eventbooking.core.network.api.OrderApi
import com.evenro.eventbooking.core.network.api.PaymentDevApi
import com.evenro.eventbooking.core.network.api.TicketingApi
import com.evenro.eventbooking.core.network.dto.CreateOrderRequest
import com.evenro.eventbooking.core.network.dto.MockNotifyRequest
import com.evenro.eventbooking.core.network.dto.OrderItemRequestDto
import com.evenro.eventbooking.core.network.dto.PayRequest
import com.evenro.eventbooking.core.network.dto.VoucherValidateRequest
import com.evenro.eventbooking.core.network.dto.toDomain
import com.evenro.eventbooking.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface OrderRepository {
    suspend fun createOrder(
        eventId: String,
        ticketTypeId: String,
        quantity: Int,
        voucherCode: String? = null,
    ): Result<Order>

    suspend fun payOrder(orderId: String, channel: String): Result<PayInfo>
    suspend fun getOrder(orderId: String): Result<Order>
    suspend fun listOrders(cursor: String? = null, status: String? = null, limit: Int = 20): Result<OrderPage>
    suspend fun cancelOrder(orderId: String): Result<Order>
    suspend fun validateVoucher(code: String, eventId: String, amount: String): Result<VoucherCheck>
    suspend fun myTickets(): Result<List<Ticket>>
    suspend fun orderTickets(orderId: String): Result<List<Ticket>>
    suspend fun mockNotify(paymentNo: String, outcome: String): Result<Unit>
}

class DefaultOrderRepository @Inject constructor(
    private val orderApi: OrderApi,
    private val ticketingApi: TicketingApi,
    private val paymentDevApi: PaymentDevApi,
    private val apiExecutor: ApiExecutor,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : OrderRepository {

    override suspend fun createOrder(
        eventId: String,
        ticketTypeId: String,
        quantity: Int,
        voucherCode: String?,
    ): Result<Order> = withContext(ioDispatcher) {
        apiExecutor.call {
            orderApi.createOrder(
                CreateOrderRequest(
                    eventId = eventId,
                    items = listOf(OrderItemRequestDto(ticketTypeId, quantity)),
                    voucherCode = voucherCode?.takeIf { it.isNotBlank() },
                ),
            )
        }.map { it.toDomain() }
    }

    override suspend fun payOrder(orderId: String, channel: String): Result<PayInfo> = withContext(ioDispatcher) {
        apiExecutor.call { orderApi.payOrder(orderId, PayRequest(channel)) }.map { it.toDomain() }
    }

    override suspend fun getOrder(orderId: String): Result<Order> = withContext(ioDispatcher) {
        apiExecutor.call { orderApi.orderDetail(orderId) }.map { it.toDomain() }
    }

    override suspend fun listOrders(cursor: String?, status: String?, limit: Int): Result<OrderPage> =
        withContext(ioDispatcher) {
            apiExecutor.call { orderApi.orders(status = status, cursor = cursor, limit = limit) }
                .map { it.toDomain() }
        }

    override suspend fun cancelOrder(orderId: String): Result<Order> = withContext(ioDispatcher) {
        apiExecutor.call { orderApi.cancelOrder(orderId) }.map { it.toDomain() }
    }

    override suspend fun validateVoucher(code: String, eventId: String, amount: String): Result<VoucherCheck> =
        withContext(ioDispatcher) {
            apiExecutor.call { orderApi.validateVoucher(VoucherValidateRequest(code, eventId, amount)) }
                .map { it.toDomain() }
        }

    override suspend fun myTickets(): Result<List<Ticket>> = withContext(ioDispatcher) {
        apiExecutor.call { ticketingApi.myTickets() }.map { list -> list.map { it.toDomain() } }
    }

    override suspend fun orderTickets(orderId: String): Result<List<Ticket>> = withContext(ioDispatcher) {
        apiExecutor.call { ticketingApi.orderTickets(orderId) }.map { list -> list.map { it.toDomain() } }
    }

    override suspend fun mockNotify(paymentNo: String, outcome: String): Result<Unit> = withContext(ioDispatcher) {
        apiExecutor.call { paymentDevApi.mockNotify(paymentNo, MockNotifyRequest(outcome)) }.map { }
    }
}
