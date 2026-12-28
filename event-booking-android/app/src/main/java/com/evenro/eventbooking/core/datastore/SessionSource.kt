package com.evenro.eventbooking.core.datastore

import kotlinx.coroutines.flow.Flow

/** 会话只读视图：ViewModel 只依赖该接口读取登录态，测试可用假实现替换。 */
interface SessionSource {
    val session: Flow<AuthSessionState>
    fun currentToken(): String?
}
