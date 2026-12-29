package com.evenro.eventbooking.feature.order

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.OrderRepository
import com.evenro.eventbooking.core.model.Order
import com.evenro.eventbooking.core.model.Ticket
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

sealed interface OrderDetailUiState {
    data object Loading : OrderDetailUiState
    data class Error(val message: UiText) : OrderDetailUiState
    data class Content(
        val order: Order,
        val tickets: List<Ticket> = emptyList(),
        val busy: Boolean = false,
        val ticketsLoading: Boolean = false,
    ) : OrderDetailUiState
}

sealed interface OrderDetailEvent {
    data class OpenCashier(val orderId: String, val paymentNo: String) : OrderDetailEvent
}

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    val orderId: String = savedStateHandle.get<String>("orderId").orEmpty()

    private val _uiState = MutableStateFlow<OrderDetailUiState>(OrderDetailUiState.Loading)
    val uiState: StateFlow<OrderDetailUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<OrderDetailEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<OrderDetailEvent> = _events.asSharedFlow()

    private val _messages = MutableSharedFlow<UiText>(extraBufferCapacity = 1)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    init {
        load(showLoading = true, pollTickets = true)
    }

    fun retry() = load(showLoading = true, pollTickets = true)

    fun refresh() = load(showLoading = false, pollTickets = true)

    private fun load(showLoading: Boolean, pollTickets: Boolean) {
        if (showLoading) _uiState.value = OrderDetailUiState.Loading
        viewModelScope.launch(ioDispatcher) {
            val orderResult = orderRepository.getOrder(orderId)
            val order = orderResult.getOrNull()
            if (order == null) {
                _uiState.value = OrderDetailUiState.Error(
                    ErrorMapper.toUiText(orderResult.exceptionOrNull() ?: IllegalStateException("order failed")),
                )
                return@launch
            }
            val ticketsResult = orderRepository.orderTickets(orderId)
            var tickets = ticketsResult.getOrNull() ?: emptyList()
            _uiState.value = OrderDetailUiState.Content(
                order = order,
                tickets = tickets,
                ticketsLoading = order.isPaid && tickets.isEmpty() && pollTickets,
            )
            if (pollTickets && order.isPaid && tickets.isEmpty()) {
                repeat(12) {
                    delay(1000)
                    val again = orderRepository.orderTickets(orderId).getOrNull()
                    if (!again.isNullOrEmpty()) {
                        tickets = again
                        _uiState.value = OrderDetailUiState.Content(order = order, tickets = tickets)
                        return@launch
                    }
                }
                val latest = _uiState.value as? OrderDetailUiState.Content
                if (latest != null) {
                    _uiState.value = latest.copy(ticketsLoading = false)
                    _messages.emit(UiText.Raw("票券生成中，请稍后下拉刷新"))
                }
            }
        }
    }

    fun cancelOrder() {
        val content = _uiState.value as? OrderDetailUiState.Content ?: return
        if (content.busy) return
        _uiState.value = content.copy(busy = true)
        viewModelScope.launch(ioDispatcher) {
            val result = orderRepository.cancelOrder(orderId)
            if (result.isSuccess) {
                _messages.emit(UiText.Raw("订单已取消"))
                load(showLoading = false, pollTickets = false)
            } else {
                _uiState.value = content.copy(busy = false)
                _messages.emit(ErrorMapper.toUiText(result.exceptionOrNull() ?: IllegalStateException("cancel failed")))
            }
        }
    }

    fun payNow() {
        val content = _uiState.value as? OrderDetailUiState.Content ?: return
        if (content.busy) return
        _uiState.value = content.copy(busy = true)
        viewModelScope.launch(ioDispatcher) {
            val result = orderRepository.payOrder(orderId, "WECHAT")
            val payInfo = result.getOrNull()
            if (payInfo == null) {
                _uiState.value = content.copy(busy = false)
                _messages.emit(ErrorMapper.toUiText(result.exceptionOrNull() ?: IllegalStateException("pay failed")))
                return@launch
            }
            _uiState.value = content.copy(busy = false)
            if (payInfo.paymentStatus == "SUCCEEDED") {
                load(showLoading = false, pollTickets = true)
            } else {
                _events.emit(OrderDetailEvent.OpenCashier(orderId, payInfo.paymentNo))
            }
        }
    }
}
