package com.evenro.eventbooking.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.core.common.CatalogFilterStore
import com.evenro.eventbooking.core.common.PendingNavigationStore
import com.evenro.eventbooking.core.datastore.SessionManager
import com.evenro.eventbooking.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 应用级会话监听：业务接口 401 → 清理会话并通知根导航回登录页。 */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    init {
        viewModelScope.launch(ioDispatcher) {
            sessionManager.sessionExpired.collect {
                sessionManager.clearSession()
                _sessionExpired.emit(Unit)
            }
        }
    }
}

/** 导航层共享的轻量依赖（搜索筛选条件、登录前意图暂存）。 */
@HiltViewModel
class NavigationDepsViewModel @Inject constructor(
    val filterStore: CatalogFilterStore,
    val pendingNavigationStore: PendingNavigationStore,
) : ViewModel()
