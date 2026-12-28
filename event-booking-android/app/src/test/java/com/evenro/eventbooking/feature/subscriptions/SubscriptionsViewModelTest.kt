package com.evenro.eventbooking.feature.subscriptions

import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.model.ReminderRule
import com.evenro.eventbooking.core.model.Subscription
import com.evenro.eventbooking.core.model.TargetSnapshot
import com.evenro.eventbooking.core.model.TargetType
import com.evenro.eventbooking.core.network.ApiException
import com.evenro.eventbooking.core.network.ErrorCodes
import com.evenro.eventbooking.testutil.FakeSubscriptionRepository
import com.evenro.eventbooking.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun rule(code: String, offset: Int, enabled: Boolean, mandatory: Boolean = false) =
        ReminderRule(id = "$code-$offset", ruleCode = code, offsetMinutes = offset, enabled = enabled, mandatory = mandatory)

    private fun eventSubscription(): Subscription = Subscription(
        id = "sub-e1",
        targetType = "EVENT",
        targetId = "e1",
        subscriptionStatus = "ACTIVE",
        createTime = "2026-12-20T10:00:00Z",
        target = TargetSnapshot(
            id = "e1",
            targetType = "EVENT",
            title = "城市热浪音乐节 2026",
            startTime = "2026-10-25T11:30:00Z",
            endTime = "2026-10-27T13:00:00Z",
            venueName = "世博公园",
        ),
        rules = listOf(
            rule("ON_SALE", 15, true),
            rule("STOCK_RETURN", 0, false),
            rule("EVENT_CHANGE", 0, true, mandatory = true),
            rule("EVENT_CANCEL", 0, true, mandatory = true),
            rule("EVENT_REMIND", 1440, false),
            rule("EVENT_REMIND", 60, true),
        ),
    )

    private fun organizerSubscription(): Subscription = Subscription(
        id = "sub-o1",
        targetType = "ORGANIZER",
        targetId = "org-1",
        subscriptionStatus = "ACTIVE",
        target = TargetSnapshot(id = "org-1", targetType = "ORGANIZER", title = "Evenro 音乐现场"),
        rules = listOf(rule("ORGANIZER_NEW_EVENT", 0, true)),
    )

    private fun repoWithData(events: List<Subscription>, organizers: List<Subscription>): FakeSubscriptionRepository =
        FakeSubscriptionRepository().apply {
            listHandler = { type ->
                when (type) {
                    TargetType.EVENT -> Result.success(events)
                    TargetType.ORGANIZER -> Result.success(organizers)
                    null -> Result.success(events + organizers)
                }
            }
        }

    @Test
    fun `init loads active subscriptions for both tabs`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val cancelled = eventSubscription().copy(id = "sub-cancelled", subscriptionStatus = "CANCELLED")
        val repo = repoWithData(listOf(eventSubscription(), cancelled), listOf(organizerSubscription()))
        val vm = SubscriptionsViewModel(repo, dispatcher)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state is SubscriptionsUiState.Content)
        state as SubscriptionsUiState.Content
        assertEquals(listOf("sub-e1"), state.events.map { it.id })
        assertEquals(listOf("sub-o1"), state.organizers.map { it.id })
        assertEquals(SubscriptionTab.EVENTS, state.tab)
    }

    @Test
    fun `load failure exposes retryable error state`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeSubscriptionRepository().apply {
            listHandler = { Result.failure(ApiException(ErrorCodes.NETWORK)) }
        }
        val vm = SubscriptionsViewModel(repo, dispatcher)
        advanceUntilIdle()
        assertEquals(SubscriptionsUiState.Error(UiText.Res(R.string.error_network)), vm.uiState.value)
    }

    @Test
    fun `rules editor shows all six rules and locks mandatory switches`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = repoWithData(listOf(eventSubscription()), listOf(organizerSubscription()))
        val vm = SubscriptionsViewModel(repo, dispatcher)
        advanceUntilIdle()

        vm.openRules("sub-e1")
        val editor = (vm.uiState.value as SubscriptionsUiState.Content).rulesEditor
        assertTrue(editor != null)
        editor ?: return@runTest
        assertEquals(6, editor.items.size)
        assertTrue(editor.items[2].mandatory && editor.items[2].enabled)
        assertTrue(editor.items[3].mandatory && editor.items[3].enabled)

        vm.toggleRule(2) // EVENT_CHANGE 必开，忽略
        assertTrue((vm.uiState.value as SubscriptionsUiState.Content).rulesEditor?.items?.get(2)?.enabled == true)

        vm.toggleRule(0) // 关闭开售提醒
        vm.toggleRule(4) // 开启开始前 1 天
        val updated = (vm.uiState.value as SubscriptionsUiState.Content).rulesEditor
        assertFalse(updated?.items?.get(0)?.enabled == true)
        assertTrue(updated?.items?.get(4)?.enabled == true)
    }

    @Test
    fun `saving rules sends mandatory enabled and refreshes subscription`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val original = eventSubscription()
        val repo = repoWithData(listOf(original), emptyList())
        val saved = original.copy(rules = original.rules.map { if (it.ruleCode == "ON_SALE") it.copy(enabled = false) else it })
        repo.updateRulesResult = Result.success(saved)
        val vm = SubscriptionsViewModel(repo, dispatcher)
        val events = mutableListOf<SubscriptionsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }
        advanceUntilIdle()

        vm.openRules("sub-e1")
        vm.toggleRule(0)
        vm.toggleRule(4)
        vm.saveRules()
        advanceUntilIdle()

        val call = repo.updateRulesCalls.single()
        assertEquals("sub-e1", call.first)
        val sent = call.second.associateBy { it.ruleCode + ":" + it.offsetMinutes }
        assertEquals(false, sent["ON_SALE:15"]?.enabled)
        assertEquals(true, sent["EVENT_CHANGE:0"]?.enabled)
        assertEquals(true, sent["EVENT_CANCEL:0"]?.enabled)
        assertEquals(true, sent["EVENT_REMIND:1440"]?.enabled)
        assertEquals(true, sent["EVENT_REMIND:60"]?.enabled)
        assertEquals(6, call.second.size)

        val content = vm.uiState.value as SubscriptionsUiState.Content
        assertNull(content.rulesEditor)
        assertEquals(saved, content.events.single())
        assertTrue(events.single() is SubscriptionsEvent.RulesSaved)
        collectJob.cancel()
    }

    @Test
    fun `saving rules failure keeps editor open with mapped error`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = repoWithData(listOf(eventSubscription()), emptyList())
        repo.updateRulesResult = Result.failure(ApiException(ErrorCodes.SUBSCRIPTION_RULE_MANDATORY, 409))
        val vm = SubscriptionsViewModel(repo, dispatcher)
        advanceUntilIdle()

        vm.openRules("sub-e1")
        vm.saveRules()
        advanceUntilIdle()

        val editor = (vm.uiState.value as SubscriptionsUiState.Content).rulesEditor
        assertTrue(editor != null)
        assertEquals(UiText.Res(R.string.error_conflict), editor?.error)
        assertEquals(false, editor?.isSaving)
    }

    @Test
    fun `cancel subscription removes item and undo resubscribes`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val original = eventSubscription()
        val repo = repoWithData(listOf(original), listOf(organizerSubscription()))
        val restored = original.copy(id = "sub-e1-restored")
        repo.subscribeResult = Result.success(restored)
        val vm = SubscriptionsViewModel(repo, dispatcher)
        val events = mutableListOf<SubscriptionsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }
        advanceUntilIdle()

        vm.cancelSubscription(original)
        advanceUntilIdle()

        assertEquals(listOf(TargetType.EVENT to "e1"), repo.unsubscribeCalls)
        assertTrue((vm.uiState.value as SubscriptionsUiState.Content).events.isEmpty())
        val cancelledEvent = events.filterIsInstance<SubscriptionsEvent.Cancelled>().single()
        assertEquals(original, cancelledEvent.undone)
        assertEquals(UiText.Res(R.string.subs_cancelled), cancelledEvent.message)

        vm.resubscribe(cancelledEvent.undone)
        advanceUntilIdle()

        assertEquals(listOf(TargetType.EVENT to "e1"), repo.subscribeCalls)
        val content = vm.uiState.value as SubscriptionsUiState.Content
        assertEquals(listOf("sub-e1-restored"), content.events.map { it.id })
        assertEquals(listOf("sub-o1"), content.organizers.map { it.id })
        collectJob.cancel()
    }

    @Test
    fun `cancel failure keeps item and emits error message`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val original = eventSubscription()
        val repo = repoWithData(listOf(original), emptyList())
        repo.unsubscribeResult = Result.failure(ApiException(ErrorCodes.NETWORK))
        val vm = SubscriptionsViewModel(repo, dispatcher)
        val events = mutableListOf<SubscriptionsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }
        advanceUntilIdle()

        vm.cancelSubscription(original)
        advanceUntilIdle()

        assertEquals(listOf("sub-e1"), (vm.uiState.value as SubscriptionsUiState.Content).events.map { it.id })
        val messageEvent = events.filterIsInstance<SubscriptionsEvent.Message>().single()
        assertEquals(UiText.Res(R.string.error_network), messageEvent.message)
        collectJob.cancel()
    }
}
