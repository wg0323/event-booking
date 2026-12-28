package com.evenro.eventbooking.feature.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.datastore.AppPreferencesStore
import com.evenro.eventbooking.core.datastore.SessionManager
import com.evenro.eventbooking.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SplashDestination {
    data object Onboarding : SplashDestination
    data object SignIn : SplashDestination
    data object SelectInterests : SplashDestination
    data object Home : SplashDestination
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val appPreferencesStore: AppPreferencesStore,
    private val sessionManager: SessionManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _destination = MutableStateFlow<SplashDestination?>(null)
    val destination: StateFlow<SplashDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            delay(SPLASH_DURATION_MS)
            _destination.value = try {
                sessionManager.bootstrap()
                val introCompleted = appPreferencesStore.isIntroCompleted()
                val session = sessionManager.session.first()
                when {
                    !introCompleted -> SplashDestination.Onboarding
                    !session.isLoggedIn -> SplashDestination.SignIn
                    session.user?.onboardingCompleted == false -> SplashDestination.SelectInterests
                    else -> SplashDestination.Home
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SplashDestination.Onboarding
            }
        }
    }

    companion object {
        const val SPLASH_DURATION_MS = 900L
    }
}
