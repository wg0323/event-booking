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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface OrdersUiState {
    data object Loading : OrdersUiState
    data class Error(val message: UiText) : OrdersUiState
    data class Content(
        val tab: String = "orders",
        val orders: List<Order> = emptyList(),
        val tickets: List<Ticket> = emptyList(),
        val refreshing: Boolean = false,
    ) : OrdersUiState
}

@HiltViewModel
class OrdersViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val initialTab = savedStateHandle.get<String>("tab") ?: "orders"

    private val _uiState = MutableStateFlow<OrdersUiState>(OrdersUiState.Loading)
    val uiState: StateFlow<OrdersUiState> = _uiState.asStateFlow()

    init {
        load(initialTab)
    }

    fun retry() = load((_uiState.value as? OrdersUiState.Content)?.tab ?: initialTab)

    fun selectTab(tab: String) {
        val state = _uiState.value as? OrdersUiState.Content ?: return
        _uiState.value = state.copy(tab = tab)
    }

    private fun load(tab: String) {
        _uiState.value = OrdersUiState.Loading
        viewModelScope.launch(ioDispatcher) {
            val ordersResult = orderRepository.listOrders(limit = 30)
            val orders = ordersResult.getOrNull()?.items
            if (orders == null) {
                _uiState.value = OrdersUiState.Error(
                    ErrorMapper.toUiText(ordersResult.exceptionOrNull() ?: IllegalStateException("orders failed")),
                )
                return@launch
            }
            val tickets = orderRepository.myTickets().getOrNull() ?: emptyList()
            _uiState.value = OrdersUiState.Content(tab = tab, orders = orders, tickets = tickets)
        }
    }
}
