package com.evenro.eventbooking.feature.notifications

import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.model.AppNotification
import com.evenro.eventbooking.core.model.NotificationPage
import com.evenro.eventbooking.core.network.ApiException
import com.evenro.eventbooking.core.network.ErrorCodes
import com.evenro.eventbooking.testutil.FakeNotificationRepository
import com.evenro.eventbooking.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun notification(id: String, read: Boolean = false, routePath: String? = "/events/$id") = AppNotification(
        id = id,
        notificationType = "EVENT_CHANGE",
        templateCode = "EVENT_CHANGE",
        title = "标题 $id",
        content = "内容 $id",
        targetType = "EVENT",
        targetId = id,
        routePath = routePath,
        read = read,
        createTime = "2026-10-20T11:52:00Z",
    )

    @Test
    fun `init loads first page and loadMore merges pages without duplicates`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeNotificationRepository().apply {
            pageHandler = { cursor ->
                when (cursor) {
                    null -> Result.success(
                        NotificationPage(
                            items = listOf(notification("n1"), notification("n2")),
                            nextCursor = "cursor-2",
                            hasMore = true,
                            unreadCount = 2,
                        ),
                    )
                    else -> Result.success(
                        NotificationPage(
                            items = listOf(notification("n2"), notification("n3", read = true)),
                            nextCursor = null,
                            hasMore = false,
                            unreadCount = 2,
                        ),
                    )
                }
            }
        }
        val vm = NotificationsViewModel(repo, dispatcher)
        advanceUntilIdle()

        var data = (vm.uiState.value as NotificationsUiState.Content).data
        assertEquals(listOf("n1", "n2"), data.items.map { it.id })
        assertEquals(2, data.unreadCount)
        assertTrue(data.hasMore)

        vm.loadMore()
        advanceUntilIdle()

        data = (vm.uiState.value as NotificationsUiState.Content).data
        assertEquals(listOf("n1", "n2", "n3"), data.items.map { it.id })
        assertEquals(listOf(null, "cursor-2"), repo.pageCalls)
        assertFalse(data.hasMore)
        assertFalse(data.isLoadingMore)
    }

    @Test
    fun `load more failure marks footer retryable without dropping items`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeNotificationRepository().apply {
            pageHandler = { cursor ->
                if (cursor == null) {
                    Result.success(NotificationPage(listOf(notification("n1")), "c2", true, 1))
                } else {
                    Result.failure(ApiException(ErrorCodes.NETWORK))
                }
            }
        }
        val vm = NotificationsViewModel(repo, dispatcher)
        advanceUntilIdle()

        vm.loadMore()
        advanceUntilIdle()

        val data = (vm.uiState.value as NotificationsUiState.Content).data
        assertEquals(listOf("n1"), data.items.map { it.id })
        assertTrue(data.loadMoreFailed)
        assertFalse(data.isLoadingMore)
        assertTrue(data.hasMore)
    }

    @Test
    fun `clicking unread notification marks read optimistically and emits route`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val unread = notification("n1", read = false, routePath = "/events/e1")
        val repo = FakeNotificationRepository().apply {
            pageHandler = { Result.success(NotificationPage(listOf(unread), null, false, 1)) }
        }
        val vm = NotificationsViewModel(repo, dispatcher)
        val events = mutableListOf<NotificationsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }
        advanceUntilIdle()

        vm.onNotificationClick(unread)
        advanceUntilIdle()

        val data = (vm.uiState.value as NotificationsUiState.Content).data
        assertTrue(data.items.single().read)
        assertEquals(0, data.unreadCount)
        assertEquals(listOf("n1"), repo.markReadCalls)
        assertEquals(listOf<NotificationsEvent>(NotificationsEvent.OpenRoute("/events/e1")), events)
        collectJob.cancel()
    }

    @Test
    fun `mark read failure reverts unread state and notifies user`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val unread = notification("n1", read = false)
        val repo = FakeNotificationRepository().apply {
            pageHandler = { Result.success(NotificationPage(listOf(unread), null, false, 1)) }
            markReadResult = Result.failure(ApiException(ErrorCodes.NETWORK))
        }
        val vm = NotificationsViewModel(repo, dispatcher)
        val events = mutableListOf<NotificationsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }
        advanceUntilIdle()

        vm.onNotificationClick(unread)
        advanceUntilIdle()

        val data = (vm.uiState.value as NotificationsUiState.Content).data
        assertFalse(data.items.single().read)
        assertEquals(1, data.unreadCount)
        assertTrue(events.any { it is NotificationsEvent.Message && it.message == UiText.Res(R.string.notif_mark_read_failed) })
        collectJob.cancel()
    }

    @Test
    fun `mark all read clears unread count and marks every item read`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val items = listOf(notification("n1"), notification("n2", read = true))
        val repo = FakeNotificationRepository().apply {
            pageHandler = { Result.success(NotificationPage(items, null, false, 1)) }
            markAllReadResult = Result.success(1)
        }
        val vm = NotificationsViewModel(repo, dispatcher)
        val events = mutableListOf<NotificationsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }
        advanceUntilIdle()

        vm.markAllRead()
        advanceUntilIdle()

        val data = (vm.uiState.value as NotificationsUiState.Content).data
        assertTrue(data.items.all { it.read })
        assertEquals(0, data.unreadCount)
        assertEquals(1, repo.markAllReadCalls)
        assertTrue(events.any { it is NotificationsEvent.Message && it.message == UiText.Res(R.string.notif_mark_all_success) })
        collectJob.cancel()
    }

    @Test
    fun `load failure exposes error state`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeNotificationRepository().apply {
            pageHandler = { Result.failure(ApiException(ErrorCodes.NETWORK)) }
        }
        val vm = NotificationsViewModel(repo, dispatcher)
        advanceUntilIdle()
        assertEquals(NotificationsUiState.Error(UiText.Res(R.string.error_network)), vm.uiState.value)
    }
}
