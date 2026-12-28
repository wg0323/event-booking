package com.evenro.eventbooking.feature.onboarding

import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.datastore.AuthSessionState
import com.evenro.eventbooking.core.network.ApiException
import com.evenro.eventbooking.core.network.ErrorCodes
import com.evenro.eventbooking.testutil.FakeSessionSource
import com.evenro.eventbooking.testutil.FakeUserRepository
import com.evenro.eventbooking.testutil.MainDispatcherRule
import com.evenro.eventbooking.testutil.sampleUser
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
class SelectInterestsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun loggedInSession() = FakeSessionSource(
        AuthSessionState(accessToken = "token-1", user = sampleUser(onboardingCompleted = false)),
    )

    private fun successRepo(): FakeUserRepository = FakeUserRepository().apply {
        updateInterestsResult = Result.success(sampleUser(onboardingCompleted = false))
    }

    @Test
    fun `selecting a fourth interest is rejected and shows limit hint`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val vm = SelectInterestsViewModel(successRepo(), loggedInSession(), dispatcher)

        vm.toggle("DESIGN")
        vm.toggle("MUSIC")
        vm.toggle("ART")
        assertEquals(listOf("DESIGN", "MUSIC", "ART"), vm.uiState.value.selected)
        assertFalse(vm.uiState.value.limitHintVisible)

        vm.toggle("SPORTS")
        assertEquals(3, vm.uiState.value.selected.size)
        assertFalse("SPORTS" in vm.uiState.value.selected)
        assertTrue(vm.uiState.value.limitHintVisible)

        vm.toggle("MUSIC")
        assertEquals(listOf("DESIGN", "ART"), vm.uiState.value.selected)
        assertFalse(vm.uiState.value.limitHintVisible)
    }

    @Test
    fun `unknown category codes are ignored`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val vm = SelectInterestsViewModel(successRepo(), loggedInSession(), dispatcher)
        vm.toggle("UNKNOWN")
        assertTrue(vm.uiState.value.selected.isEmpty())
    }

    @Test
    fun `next requires exactly three interests`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = successRepo()
        val vm = SelectInterestsViewModel(repo, loggedInSession(), dispatcher)
        vm.toggle("DESIGN")
        vm.toggle("MUSIC")

        vm.next()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.minHintVisible)
        assertTrue(repo.interestsCalls.isEmpty())
    }

    @Test
    fun `next with three interests saves them and emits Next`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = successRepo()
        val vm = SelectInterestsViewModel(repo, loggedInSession(), dispatcher)
        val events = mutableListOf<SelectInterestsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.toggle("DESIGN")
        vm.toggle("MUSIC")
        vm.toggle("TECH")
        vm.next()
        advanceUntilIdle()

        assertEquals(listOf(listOf("DESIGN", "MUSIC", "TECH")), repo.interestsCalls)
        assertEquals(listOf<SelectInterestsEvent>(SelectInterestsEvent.Next), events)
        assertEquals(SubmitState.Idle, vm.uiState.value.saveState)
        collectJob.cancel()
    }

    @Test
    fun `skip saves currently selected zero to two interests and proceeds`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = successRepo()
        val vm = SelectInterestsViewModel(repo, loggedInSession(), dispatcher)
        val events = mutableListOf<SelectInterestsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.toggle("ART")
        vm.toggle("FOOD")
        vm.skip()
        advanceUntilIdle()

        assertEquals(listOf(listOf("ART", "FOOD")), repo.interestsCalls)
        assertEquals(listOf<SelectInterestsEvent>(SelectInterestsEvent.Next), events)
        collectJob.cancel()
    }

    @Test
    fun `skip with nothing selected still saves empty list`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = successRepo()
        val vm = SelectInterestsViewModel(repo, loggedInSession(), dispatcher)
        vm.skip()
        advanceUntilIdle()
        assertEquals(listOf(emptyList<String>()), repo.interestsCalls)
    }

    @Test
    fun `save failure keeps user on page and shows mapped error`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeUserRepository().apply {
            updateInterestsResult = Result.failure(ApiException(ErrorCodes.NETWORK))
        }
        val vm = SelectInterestsViewModel(repo, loggedInSession(), dispatcher)
        val events = mutableListOf<SelectInterestsEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.toggle("DESIGN")
        vm.skip()
        advanceUntilIdle()

        val saveState = vm.uiState.value.saveState
        assertTrue(saveState is SubmitState.Error)
        assertEquals(UiText.Res(R.string.error_network), (saveState as SubmitState.Error).message)
        assertTrue(events.isEmpty())
        collectJob.cancel()
    }
}
