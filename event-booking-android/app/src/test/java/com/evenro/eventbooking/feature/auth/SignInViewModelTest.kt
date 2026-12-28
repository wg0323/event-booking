package com.evenro.eventbooking.feature.auth

import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.PendingNavigationStore
import com.evenro.eventbooking.core.common.SubmitState
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.network.ApiException
import com.evenro.eventbooking.core.network.ErrorCodes
import com.evenro.eventbooking.testutil.FakeAuthRepository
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
class SignInViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `invalid email and empty password show field errors without calling repository`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeAuthRepository()
        val vm = SignInViewModel(repo, PendingNavigationStore(), dispatcher)

        vm.onEmailChange("not-an-email")
        vm.onPasswordChange("")
        vm.submit()

        val state = vm.uiState.value
        assertEquals(UiText.Res(R.string.err_email_invalid), state.emailError)
        assertEquals(UiText.Res(R.string.err_password_required), state.passwordError)
        assertTrue(repo.loginCalls.isEmpty())
        assertEquals(SubmitState.Idle, state.submit)
    }

    @Test
    fun `valid credentials emit ToMain and consume pending route`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeAuthRepository()
        val user = sampleUser()
        repo.loginResult = Result.success(user)
        val pendingStore = PendingNavigationStore().apply { set("notifications") }
        val vm = SignInViewModel(repo, pendingStore, dispatcher)
        val events = mutableListOf<AuthNavEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.onEmailChange("  lin@example.com ")
        vm.onPasswordChange("evenro2026")
        vm.submit()
        advanceUntilIdle()

        assertEquals(listOf("lin@example.com" to "evenro2026"), repo.loginCalls)
        assertEquals(AuthNavEvent.ToMain(user, "notifications"), events.single())
        assertNull(pendingStore.consume())
        assertEquals(SubmitState.Idle, vm.uiState.value.submit)
        collectJob.cancel()
    }

    @Test
    fun `invalid credentials map to readable auth error`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = FakeAuthRepository()
        repo.loginResult = Result.failure(ApiException(ErrorCodes.AUTH_INVALID_CREDENTIALS, 401, "bad credentials"))
        val vm = SignInViewModel(repo, PendingNavigationStore(), dispatcher)

        vm.onEmailChange("lin@example.com")
        vm.onPasswordChange("wrong-pass1")
        vm.submit()
        advanceUntilIdle()

        val submit = vm.uiState.value.submit
        assertTrue(submit is SubmitState.Error)
        assertEquals(UiText.Res(R.string.auth_invalid_credentials), (submit as SubmitState.Error).message)

        // 修改输入后清除错误态
        vm.onPasswordChange("evenro2026")
        assertEquals(SubmitState.Idle, vm.uiState.value.submit)
    }
}
