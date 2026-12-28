package com.evenro.eventbooking.core.data

import com.evenro.eventbooking.core.model.NotificationPage
import com.evenro.eventbooking.core.network.ApiExecutor
import com.evenro.eventbooking.core.network.api.NotificationApi
import com.evenro.eventbooking.core.network.dto.toDomain
import com.evenro.eventbooking.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface NotificationRepository {
    suspend fun page(cursor: String? = null, limit: Int = 20): Result<NotificationPage>
    suspend fun unreadCount(): Result<Int>
    suspend fun markRead(notificationId: String): Result<Unit>
    suspend fun markAllRead(): Result<Int>
}

class DefaultNotificationRepository @Inject constructor(
    private val notificationApi: NotificationApi,
    private val apiExecutor: ApiExecutor,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : NotificationRepository {

    override suspend fun page(cursor: String?, limit: Int): Result<NotificationPage> = withContext(ioDispatcher) {
        apiExecutor.call { notificationApi.list(cursor = cursor, limit = limit) }.map { it.toDomain() }
    }

    override suspend fun unreadCount(): Result<Int> = withContext(ioDispatcher) {
        apiExecutor.call { notificationApi.unreadCount() }.map { it.unreadCount }
    }

    override suspend fun markRead(notificationId: String): Result<Unit> = withContext(ioDispatcher) {
        apiExecutor.callUnit { notificationApi.markRead(notificationId) }
    }

    override suspend fun markAllRead(): Result<Int> = withContext(ioDispatcher) {
        apiExecutor.call { notificationApi.markAllRead() }.map { it.updatedCount }
    }
}
