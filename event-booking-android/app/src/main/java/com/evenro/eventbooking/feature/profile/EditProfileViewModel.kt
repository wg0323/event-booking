package com.evenro.eventbooking.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.common.Validators
import com.evenro.eventbooking.core.data.UserRepository
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.CatalogOptions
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditProfileUiState(
    val displayName: String = "",
    val bio: String = "",
    val cityCode: String? = null,
    val interests: List<String> = emptyList(),
    val nameError: UiText? = null,
    val interestLimitHint: Boolean = false,
    val submit: SubmitState = SubmitState.Idle,
)

sealed interface EditProfileEvent {
    data object Saved : EditProfileEvent
}

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val sessionSource: SessionSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<EditProfileEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<EditProfileEvent> = _events.asSharedFlow()

    private var initialInterests: List<String> = emptyList()

    init {
        viewModelScope.launch(ioDispatcher) {
            val user = sessionSource.session.first().user ?: return@launch
            initialInterests = user.interests
            _uiState.value = EditProfileUiState(
                displayName = user.displayName,
                bio = user.bio.orEmpty(),
                cityCode = user.cityCode,
                interests = user.interests,
            )
        }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update { it.copy(displayName = value, nameError = null, submit = it.submit.resetIfError()) }
    }

    fun onBioChange(value: String) {
        _uiState.update { it.copy(bio = value, submit = it.submit.resetIfError()) }
    }

    fun onCitySelected(cityCode: String?) {
        val valid = cityCode?.takeIf { CatalogOptions.cityCodes.contains(it) }
        _uiState.update { it.copy(cityCode = valid, submit = it.submit.resetIfError()) }
    }

    fun toggleInterest(categoryCode: String) {
        val normalized = EventCategory.fromCode(categoryCode)?.code ?: return
        if (_uiState.value.submit is SubmitState.Loading) return
        _uiState.update { state ->
            when {
                normalized in state.interests -> state.copy(
                    interests = state.interests - normalized,
                    interestLimitHint = false,
                    submit = state.submit.resetIfError(),
                )
                state.interests.size >= MAX_INTERESTS -> state.copy(interestLimitHint = true)
                else -> state.copy(
                    interests = state.interests + normalized,
                    interestLimitHint = false,
                    submit = state.submit.resetIfError(),
                )
            }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.submit is SubmitState.Loading) return
        if (!Validators.isDisplayNameValid(state.displayName)) {
            _uiState.update { it.copy(nameError = UiText.Res(R.string.err_name_required)) }
            return
        }
        _uiState.update { it.copy(submit = SubmitState.Loading, interestLimitHint = false) }
        viewModelScope.launch(ioDispatcher) {
            val cityCode = state.cityCode
            val profileResult = userRepository.updateProfile(
                displayName = state.displayName.trim(),
                cityCode = cityCode,
                countryCode = cityCode?.let { CatalogOptions.countryCodeForCity(it) },
                bio = state.bio.trim(),
            )
            if (profileResult.isFailure) {
                val error = profileResult.exceptionOrNull() ?: IllegalStateException("update profile failed")
                _uiState.update { it.copy(submit = SubmitState.Error(ErrorMapper.toUiText(error))) }
                return@launch
            }
            if (state.interests != initialInterests) {
                val interestResult = userRepository.updateInterests(state.interests)
                if (interestResult.isFailure) {
                    val error = interestResult.exceptionOrNull() ?: IllegalStateException("update interests failed")
                    _uiState.update { it.copy(submit = SubmitState.Error(ErrorMapper.toUiText(error))) }
                    return@launch
                }
            }
            _uiState.update { it.copy(submit = SubmitState.Idle) }
            _events.emit(EditProfileEvent.Saved)
        }
    }

    companion object {
        const val MAX_INTERESTS = 3
    }
}
