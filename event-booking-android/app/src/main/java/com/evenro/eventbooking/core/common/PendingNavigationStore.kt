package com.evenro.eventbooking.core.common

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 登录前意图暂存：未登录用户点击订阅 / 通知等需要登录的入口时记录目标路由，
 * 登录成功后恢复跳转到原目标。
 */
@Singleton
class PendingNavigationStore @Inject constructor() {
    private val _route = MutableStateFlow<String?>(null)
    val route: StateFlow<String?> = _route.asStateFlow()

    fun set(route: String) {
        _route.value = route
    }

    fun consume(): String? {
        val current = _route.value
        _route.value = null
        return current
    }

    fun clear() {
        _route.value = null
    }
}
