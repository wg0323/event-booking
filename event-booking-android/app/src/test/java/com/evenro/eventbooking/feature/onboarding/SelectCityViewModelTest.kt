package com.evenro.eventbooking.feature.onboarding

import com.evenro.eventbooking.core.common.SubmitState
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SelectCityViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun session(cityCode: String? = null) = FakeSessionSource(
        AuthSessionState(
            accessToken = "token-1",
            user = sampleUser(onboardingCompleted = false, cityCode = cityCode, cityName = null),
        ),
    )

    @Test
    fun `init loads existing city preference from session`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val vm = SelectCityViewModel(FakeUserRepository(), session(cityCode = "110000"), dispatcher)
        advanceUntilIdle()
        assertEquals("110000", vm.uiState.value.selectedCityCode)
        assertEquals("CN", vm.uiState.value.selectedCountryCode)
    }

    @Test
    fun `selecting a city syncs country code and selecting foreign country clears city`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val vm = SelectCityViewModel(FakeUserRepository(), session(), dispatcher)
        advanceUntilIdle()

        vm.selectCity("310000")
        assertEquals("310000", vm.uiState.value.selectedCityCode)
        assertEquals("CN", vm.uiState.value.selectedCountryCode)

        vm.selectCountry("US")
        assertEquals("US", vm.uiState.value.selectedCountryCode)
        assertNull(vm.uiState.value.selectedCityCode)

        vm.selectCity("440300")
        assertEquals("440300", vm.uiState.value.selectedCityCode)
        assertEquals("CN", vm.uiState.value.selectedCountryCode)
    }

    @Test
    fun `unknown city or country codes are ignored`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val vm = SelectCityViewModel(FakeUserRepository(), session(), dispatcher)
        vm.selectCity("999999")
        vm.selectCountry("XX")
        assertNull(vm.uiState.value.selectedCityCode)
        assertEquals("CN", vm.uiState.value.selectedCountryCode)
    }

    @Test
    fun `finish saves city country and onboardingCompleted true`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeUserRepository().apply { updateProfileResult = Result.success(sampleUser()) }
        val vm = SelectCityViewModel(repo, session(), dispatcher)
        val events = mutableListOf<SelectCityEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.selectCity("330100")
        vm.finish()
        advanceUntilIdle()

        assertEquals(1, repo.profileCalls.size)
        val call = repo.profileCalls.single()
        assertEquals("330100", call.cityCode)
        assertEquals("CN", call.countryCode)
        assertEquals(true, call.onboardingCompleted)
        assertEquals(listOf<SelectCityEvent>(SelectCityEvent.Done), events)
        collectJob.cancel()
    }

    @Test
    fun `skip saves only onboardingCompleted without city preference`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeUserRepository().apply { updateProfileResult = Result.success(sampleUser()) }
        val vm = SelectCityViewModel(repo, session(), dispatcher)
        val events = mutableListOf<SelectCityEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.skip()
        advanceUntilIdle()

        val call = repo.profileCalls.single()
        assertNull(call.cityCode)
        assertNull(call.countryCode)
        assertEquals(true, call.onboardingCompleted)
        assertEquals(listOf<SelectCityEvent>(SelectCityEvent.Done), events)
        collectJob.cancel()
    }

    @Test
    fun `save failure shows error and does not emit Done`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeUserRepository().apply {
            updateProfileResult = Result.failure(ApiException(ErrorCodes.NETWORK))
        }
        val vm = SelectCityViewModel(repo, session(), dispatcher)
        val events = mutableListOf<SelectCityEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.finish()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.saveState is SubmitState.Error)
        assertTrue(events.isEmpty())
        collectJob.cancel()
    }
}
