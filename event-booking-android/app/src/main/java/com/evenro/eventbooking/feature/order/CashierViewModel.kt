package com.evenro.eventbooking.feature.order

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.OrderRepository
import com.evenro.eventbooking.core.network.ErrorMapper
import com.evenro.eventbooking.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CashierUiState(
    val orderId: String = "",
    val paymentNo: String = "",
    val amount: String = "",
    val eventTitle: String? = null,
    val busy: Boolean = false,
    val message: UiText? = null,
)

sealed interface CashierEvent {
    data class Paid(val orderId: String) : CashierEvent
}

@HiltViewModel
class CashierViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CashierUiState(
            orderId = savedStateHandle.get<String>("orderId").orEmpty(),
            paymentNo = savedStateHandle.get<String>("paymentNo").orEmpty(),
        ),
    )
    val uiState: StateFlow<CashierUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CashierEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<CashierEvent> = _events.asSharedFlow()

    init {
        loadOrder()
    }

    private fun loadOrder() {
        val state = _uiState.value
        viewModelScope.launch(ioDispatcher) {
            orderRepository.getOrder(state.orderId).onSuccess { order ->
                _uiState.value = _uiState.value.copy(
                    amount = order.payableAmount ?: order.paidAmount ?: "0.00",
                    eventTitle = order.eventTitle,
                )
            }
        }
    }

    fun paySuccess() = simulate("SUCCESS")
    fun payFail() = simulate("FAIL")

    private fun simulate(outcome: String) {
        val state = _uiState.value
        if (state.busy || state.paymentNo.isBlank()) return
        _uiState.value = state.copy(busy = true, message = null)
        viewModelScope.launch(ioDispatcher) {
            val result = orderRepository.mockNotify(state.paymentNo, outcome)
            if (result.isFailure) {
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    message = ErrorMapper.toUiText(result.exceptionOrNull() ?: IllegalStateException("notify failed")),
                )
                return@launch
            }
            if (outcome == "FAIL") {
                _uiState.value = _uiState.value.copy(busy = false, message = UiText.Raw("支付失败，订单仍可继续支付"))
                return@launch
            }
            var paid = false
            repeat(15) {
                delay(1000)
                val orderResult = orderRepository.getOrder(state.orderId)
                if (orderResult.isSuccess && orderResult.getOrThrow().isPaid) {
                    paid = true
                    return@repeat
                }
            }
            _uiState.value = _uiState.value.copy(busy = false)
            if (paid) {
                _events.emit(CashierEvent.Paid(state.orderId))
            } else {
                _uiState.value = _uiState.value.copy(message = UiText.Raw("支付结果确认超时，请稍后在订单详情查看"))
            }
        }
    }

    fun retryPay() {
        val state = _uiState.value
        if (state.busy) return
        _uiState.value = state.copy(busy = true, message = null)
        viewModelScope.launch(ioDispatcher) {
            val result = orderRepository.payOrder(state.orderId, "WECHAT")
            val payInfo = result.getOrNull()
            if (payInfo == null) {
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    message = ErrorMapper.toUiText(result.exceptionOrNull() ?: IllegalStateException("pay failed")),
                )
                return@launch
            }
            if (payInfo.paymentStatus == "SUCCEEDED") {
                _uiState.value = _uiState.value.copy(busy = false, paymentNo = payInfo.paymentNo)
                _events.emit(CashierEvent.Paid(state.orderId))
            } else {
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    paymentNo = payInfo.paymentNo,
                    amount = payInfo.amount ?: state.amount,
                )
            }
        }
    }
}
