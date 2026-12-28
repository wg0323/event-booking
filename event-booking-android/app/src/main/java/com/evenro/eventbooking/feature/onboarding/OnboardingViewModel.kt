package com.evenro.eventbooking.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.datastore.AppPreferencesStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val appPreferencesStore: AppPreferencesStore,
) : ViewModel() {

    /** 持久化“已看过 3 页引导”，完成后回调（由 Route 执行导航）。 */
    fun completeIntro(onCompleted: () -> Unit) {
        viewModelScope.launch {
            appPreferencesStore.setIntroCompleted()
            onCompleted()
        }
    }
}
