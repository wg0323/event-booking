package com.evenro.eventbooking.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.data.UserRepository
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.CatalogOptions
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

data class SelectCityUiState(
    val selectedCityCode: String? = null,
    val selectedCountryCode: String = CatalogOptions.DEFAULT_COUNTRY,
    val saveState: SubmitState = SubmitState.Idle,
)

sealed interface SelectCityEvent {
    data object Done : SelectCityEvent
}

@HiltViewModel
class SelectCityViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val sessionSource: SessionSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SelectCityUiState())
    val uiState: StateFlow<SelectCityUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SelectCityEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SelectCityEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            val user = sessionSource.session.first().user
            if (user != null) {
                _uiState.update {
                    it.copy(
                        selectedCityCode = user.cityCode?.takeIf { code -> CatalogOptions.cityCodes.contains(code) },
                        selectedCountryCode = user.countryCode?.takeIf { code -> CatalogOptions.countryCodes.contains(code) }
                            ?: CatalogOptions.DEFAULT_COUNTRY,
                    )
                }
            }
        }
    }

    fun selectCity(cityCode: String) {
        val city = CatalogOptions.findCity(cityCode) ?: return
        if (_uiState.value.saveState is SubmitState.Loading) return
        _uiState.update {
            it.copy(
                selectedCityCode = city.code,
                selectedCountryCode = city.countryCode,
                saveState = it.saveState.resetIfError(),
            )
        }
    }

    fun selectCountry(countryCode: String) {
        val country = CatalogOptions.findCountry(countryCode) ?: return
        if (_uiState.value.saveState is SubmitState.Loading) return
        _uiState.update { state ->
            val keepCity = state.selectedCityCode?.takeIf {
                CatalogOptions.countryCodeForCity(it) == country.code
            }
            state.copy(
                selectedCountryCode = country.code,
                selectedCityCode = keepCity,
                saveState = state.saveState.resetIfError(),
            )
        }
    }

    /** 完成：保存城市/国家偏好并标记引导完成。 */
    fun finish() {
        val state = _uiState.value
        save(
            cityCode = state.selectedCityCode,
            countryCode = state.selectedCountryCode,
            onboardingCompleted = true,
        )
    }

    /** 跳过：保留空城市偏好并标记引导完成。 */
    fun skip() {
        save(cityCode = null, countryCode = null, onboardingCompleted = true)
    }

    private fun save(cityCode: String?, countryCode: String?, onboardingCompleted: Boolean) {
        if (_uiState.value.saveState is SubmitState.Loading) return
        _uiState.update { it.copy(saveState = SubmitState.Loading) }
        viewModelScope.launch(ioDispatcher) {
            val result: Result<Unit> = if (sessionSource.currentToken() == null) {
                Result.success(Unit)
            } else {
                userRepository.updateProfile(
                    cityCode = cityCode,
                    countryCode = countryCode,
                    onboardingCompleted = onboardingCompleted,
                ).map { Unit }
            }
            if (result.isSuccess) {
                _uiState.update { it.copy(saveState = SubmitState.Idle) }
                _events.emit(SelectCityEvent.Done)
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("save city failed")
                _uiState.update { it.copy(saveState = SubmitState.Error(ErrorMapper.toUiText(error))) }
            }
        }
    }
}
