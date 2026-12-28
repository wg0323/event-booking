package com.evenro.eventbooking.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.UserRepository
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.EventCategory
import com.evenro.eventbooking.core.network.ErrorMapper
import com.evenro.eventbooking.di.IoDispatcher
import com.evenro.eventbooking.feature.auth.resetIfError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SelectInterestsUiState(
    val selected: List<String> = emptyList(),
    val limitHintVisible: Boolean = false,
    val minHintVisible: Boolean = false,
    val saveState: SubmitState = SubmitState.Idle,
)

sealed interface SelectInterestsEvent {
    data object Next : SelectInterestsEvent
}

@HiltViewModel
class SelectInterestsViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val sessionSource: SessionSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SelectInterestsUiState())
    val uiState: StateFlow<SelectInterestsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SelectInterestsEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SelectInterestsEvent> = _events.asSharedFlow()

    fun toggle(categoryCode: String) {
        val normalized = EventCategory.fromCode(categoryCode)?.code ?: return
        if (_uiState.value.saveState is SubmitState.Loading) return
        _uiState.update { state ->
            when {
                normalized in state.selected -> state.copy(
                    selected = state.selected - normalized,
                    limitHintVisible = false,
                    minHintVisible = false,
                    saveState = state.saveState.resetIfError(),
                )
                state.selected.size >= MAX_INTERESTS -> state.copy(limitHintVisible = true)
                else -> state.copy(
                    selected = state.selected + normalized,
                    limitHintVisible = false,
                    minHintVisible = false,
                    saveState = state.saveState.resetIfError(),
                )
            }
        }
    }

    /** “下一步”须满 3 个兴趣。 */
    fun next() {
        val state = _uiState.value
        if (state.selected.size != MAX_INTERESTS) {
            _uiState.update { it.copy(minHintVisible = true, limitHintVisible = false) }
            return
        }
        save(state.selected)
    }

    /** “跳过”直接保存当前已选（0~2 个）并进入下一步，不阻塞流程。 */
    fun skip() {
        save(_uiState.value.selected)
    }

    private fun save(codes: List<String>) {
        if (_uiState.value.saveState is SubmitState.Loading) return
        _uiState.update {
            it.copy(saveState = SubmitState.Loading, limitHintVisible = false, minHintVisible = false)
        }
        viewModelScope.launch(ioDispatcher) {
            val result: Result<Unit> = if (sessionSource.currentToken() == null) {
                Result.success(Unit)
            } else {
                userRepository.updateInterests(codes).map { Unit }
            }
            if (result.isSuccess) {
                _uiState.update { it.copy(saveState = SubmitState.Idle) }
                _events.emit(SelectInterestsEvent.Next)
            } else {
                val error: Throwable = result.exceptionOrNull() ?: IllegalStateException("save interests failed")
                val message: UiText = ErrorMapper.toUiText(error)
                _uiState.update { it.copy(saveState = SubmitState.Error(message)) }
            }
        }
    }

    companion object {
        const val MAX_INTERESTS = 3
    }
}
