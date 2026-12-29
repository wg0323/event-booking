package com.evenro.eventbooking.feature.order

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.data.OrderRepository
import com.evenro.eventbooking.core.model.TicketType
import com.evenro.eventbooking.core.model.VoucherCheck
import com.evenro.eventbooking.core.network.ErrorMapper
import com.evenro.eventbooking.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

sealed interface BuyTicketUiState {
    data object Loading : BuyTicketUiState
    data class Error(val message: UiText) : BuyTicketUiState
    data class Content(
        val eventId: String,
        val title: String,
        val coverUrl: String? = null,
        val venueName: String? = null,
        val startTime: String? = null,
        val ticketTypes: List<TicketType>,
        val selectedTicketTypeId: String?,
        val quantity: Int,
        val voucherCode: String = "",
        val voucherCheck: VoucherCheck? = null,
        val submitting: Boolean = false,
    ) : BuyTicketUiState {
        val selectedTicketType: TicketType?
            get() = ticketTypes.firstOrNull { it.id == selectedTicketTypeId }
        val totalAmount: String
            get() {
                val price = selectedTicketType?.priceAmount?.toBigDecimalOrNull() ?: BigDecimal.ZERO
                return price.multiply(BigDecimal(quantity)).setScale(2, RoundingMode.HALF_UP).toPlainString()
            }
        val payableAmount: String
            get() {
                val total = totalAmount.toBigDecimalOrNull() ?: BigDecimal.ZERO
                val discount = voucherCheck?.takeIf { it.valid }?.discountAmount?.toBigDecimalOrNull()
                    ?: BigDecimal.ZERO
                val payable = total.subtract(discount).max(BigDecimal.ZERO)
                return payable.setScale(2, RoundingMode.HALF_UP).toPlainString()
            }
    }
}

sealed interface BuyTicketEvent {
    data class OpenCashier(val orderId: String, val paymentNo: String) : BuyTicketEvent
    data class OpenOrder(val orderId: String) : BuyTicketEvent
}

@HiltViewModel
class BuyTicketViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val catalogRepository: CatalogRepository,
    private val orderRepository: OrderRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    val eventId: String = savedStateHandle.get<String>("eventId").orEmpty()

    private val _uiState = MutableStateFlow<BuyTicketUiState>(BuyTicketUiState.Loading)
    val uiState: StateFlow<BuyTicketUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 1)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    private val _events = MutableSharedFlow<BuyTicketEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<BuyTicketEvent> = _events.asSharedFlow()

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _uiState.value = BuyTicketUiState.Loading
        viewModelScope.launch(ioDispatcher) {
            val result = catalogRepository.eventDetail(eventId)
            val detail = result.getOrNull()
            if (detail == null) {
                _uiState.value = BuyTicketUiState.Error(
                    ErrorMapper.toUiText(result.exceptionOrNull() ?: IllegalStateException("load failed")),
                )
                return@launch
            }
            val activeTypes = detail.ticketTypes.filter { it.active }
            val defaultType = activeTypes.firstOrNull { it.saleStatus == "ON_SALE" }
                ?: activeTypes.firstOrNull()
            _uiState.value = BuyTicketUiState.Content(
                eventId = eventId,
                title = detail.summary.title,
                coverUrl = detail.summary.coverUrl,
                venueName = detail.summary.venueName,
                startTime = detail.summary.startTime,
                ticketTypes = activeTypes,
                selectedTicketTypeId = defaultType?.id,
                quantity = defaultType?.minPerOrder ?: 1,
            )
        }
    }

    fun selectTicketType(ticketTypeId: String) {
        val current = _uiState.value as? BuyTicketUiState.Content ?: return
        val type = current.ticketTypes.firstOrNull { it.id == ticketTypeId } ?: return
        _uiState.value = current.copy(
            selectedTicketTypeId = ticketTypeId,
            quantity = type.minPerOrder.coerceAtLeast(1),
            voucherCheck = null,
        )
    }

    fun changeQuantity(delta: Int) {
        val current = _uiState.value as? BuyTicketUiState.Content ?: return
        val type = current.selectedTicketType ?: return
        val min = type.minPerOrder.coerceAtLeast(1)
        val stockCap = type.remainingStock ?: Int.MAX_VALUE
        val max = minOf(type.maxPerOrder.coerceAtLeast(min), stockCap)
        val next = (current.quantity + delta).coerceIn(min, max.coerceAtLeast(min))
        if (next != current.quantity) {
            _uiState.value = current.copy(quantity = next, voucherCheck = null)
        }
    }

    fun updateVoucherCode(value: String) {
        val current = _uiState.value as? BuyTicketUiState.Content ?: return
        _uiState.value = current.copy(voucherCode = value.take(32), voucherCheck = null)
    }

    fun validateVoucher() {
        val current = _uiState.value as? BuyTicketUiState.Content ?: return
        val code = current.voucherCode.trim()
        if (code.isEmpty()) {
            _uiState.value = current.copy(voucherCheck = null)
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val result = orderRepository.validateVoucher(code, current.eventId, current.totalAmount)
            val latest = _uiState.value as? BuyTicketUiState.Content ?: return@launch
            if (result.isSuccess) {
                val check = result.getOrThrow()
                _uiState.value = latest.copy(voucherCheck = check)
                if (!check.valid) {
                    _messages.emit(UiText.Raw(check.message ?: "优惠码不可用"))
                }
            } else {
                _messages.emit(ErrorMapper.toUiText(result.exceptionOrNull() ?: IllegalStateException("voucher failed")))
            }
        }
    }

    fun submit() {
        val current = _uiState.value as? BuyTicketUiState.Content ?: return
        val type = current.selectedTicketType ?: return
        if (current.submitting) return
        if (type.saleStatus != "ON_SALE") {
            viewModelScope.launch(ioDispatcher) { _messages.emit(UiText.Raw("当前票档不可购买")) }
            return
        }
        _uiState.value = current.copy(submitting = true)
        viewModelScope.launch(ioDispatcher) {
            val orderResult = orderRepository.createOrder(
                eventId = current.eventId,
                ticketTypeId = type.id,
                quantity = current.quantity,
                voucherCode = current.voucherCode.trim().takeIf { it.isNotEmpty() },
            )
            val order = orderResult.getOrNull()
            if (order == null) {
                val latest = _uiState.value as? BuyTicketUiState.Content
                if (latest != null) _uiState.value = latest.copy(submitting = false)
                _messages.emit(ErrorMapper.toUiText(orderResult.exceptionOrNull() ?: IllegalStateException("create failed")))
                return@launch
            }
            val payResult = orderRepository.payOrder(order.id, "WECHAT")
            val payInfo = payResult.getOrNull()
            val latest = _uiState.value as? BuyTicketUiState.Content
            if (latest != null) _uiState.value = latest.copy(submitting = false)
            if (payInfo == null) {
                _messages.emit(ErrorMapper.toUiText(payResult.exceptionOrNull() ?: IllegalStateException("pay failed")))
                _events.emit(BuyTicketEvent.OpenOrder(order.id))
                return@launch
            }
            if (payInfo.paymentStatus == "SUCCEEDED") {
                _events.emit(BuyTicketEvent.OpenOrder(order.id))
            } else {
                _events.emit(BuyTicketEvent.OpenCashier(order.id, payInfo.paymentNo))
            }
        }
    }
}
