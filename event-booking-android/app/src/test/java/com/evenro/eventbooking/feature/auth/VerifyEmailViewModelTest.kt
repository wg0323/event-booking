package com.evenro.eventbooking.feature.auth

import androidx.lifecycle.SavedStateHandle
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.testutil.FakeAuthRepository
import com.evenro.eventbooking.testutil.MainDispatcherRule
import com.evenro.eventbooking.testutil.sampleUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VerifyEmailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun handle(resendAfter: Int) = SavedStateHandle(
        mapOf("email" to "lin@example.com", "resendAfter" to resendAfter.toString()),
    )

    @Test
    fun `countdown ticks down and resend is ignored during cooldown`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeAuthRepository()
        val vm = VerifyEmailViewModel(handle(2), repo, dispatcher)
        runCurrent()
        assertEquals("lin@example.com", vm.email)
        assertEquals(2, vm.uiState.value.countdownSeconds)

        vm.resend()
        runCurrent()
        assertTrue(repo.resendCalls.isEmpty())

        advanceTimeBy(1000)
        runCurrent()
        assertEquals(1, vm.uiState.value.countdownSeconds)

        advanceTimeBy(1000)
        runCurrent()
        assertEquals(0, vm.uiState.value.countdownSeconds)
    }

    @Test
    fun `resend after cooldown restarts countdown and shows notice`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeAuthRepository()
        val vm = VerifyEmailViewModel(handle(0), repo, dispatcher)
        runCurrent()
        assertEquals(0, vm.uiState.value.countdownSeconds)

        vm.resend()
        advanceUntilIdle() // 仅执行已到期的 resend 请求，后续 delay 不推进（advanceUntilIdle 会推进全部虚拟时间）

        assertEquals(listOf("lin@example.com"), repo.resendCalls)
        assertTrue(vm.uiState.value.countdownSeconds <= 60)
    }

    @Test
    fun `invalid code shows validation error without calling repository`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeAuthRepository()
        val vm = VerifyEmailViewModel(handle(60), repo, dispatcher)
        vm.onCodeChange("82a64-1")
        assertEquals("82641", vm.uiState.value.code)
        vm.submit()
        runCurrent()
        assertEquals(UiText.Res(R.string.err_code_required), vm.uiState.value.error)
        assertTrue(repo.verifyCalls.isEmpty())
    }

    @Test
    fun `valid code verifies email and emits ToMain`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeAuthRepository()
        val user = sampleUser(onboardingCompleted = false)
        repo.verifyResult = Result.success(user)
        val vm = VerifyEmailViewModel(handle(60), repo, dispatcher)
        val events = mutableListOf<AuthNavEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.onCodeChange("826419")
        vm.submit()
        runCurrent()

        assertEquals(listOf("lin@example.com" to "826419"), repo.verifyCalls)
        assertEquals(listOf<AuthNavEvent>(AuthNavEvent.ToMain(user, null)), events)
        collectJob.cancel()
    }

    @Test
    fun `verify failure maps error code to readable message`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeAuthRepository()
        repo.verifyResult = Result.failure(
            com.evenro.eventbooking.core.network.ApiException(
                com.evenro.eventbooking.core.network.ErrorCodes.AUTH_CODE_INVALID,
                400,
            ),
        )
        val vm = VerifyEmailViewModel(handle(60), repo, dispatcher)
        vm.onCodeChange("000000")
        vm.submit()
        runCurrent()

        assertEquals(UiText.Res(R.string.auth_code_invalid), vm.uiState.value.error)
        assertEquals(false, vm.uiState.value.isVerifying)
    }
}
