package com.evenro.eventbooking.feature.search

import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.CatalogFilterStore
import com.evenro.eventbooking.core.common.EventFilter
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.model.EventPage
import com.evenro.eventbooking.core.network.ApiException
import com.evenro.eventbooking.core.network.ErrorCodes
import com.evenro.eventbooking.testutil.FakeCatalogRepository
import com.evenro.eventbooking.testutil.MainDispatcherRule
import com.evenro.eventbooking.testutil.sampleEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class SearchViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `keyword search is debounced before hitting repository`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CatalogFilterStore()
        val repo = FakeCatalogRepository().apply {
            eventsHandler = { query ->
                Result.success(EventPage(listOf(sampleEvent("e-${query.q.orEmpty()}")), 1, null, false))
            }
        }
        val vm = SearchViewModel(repo, store, dispatcher)
        advanceUntilIdle()
        assertEquals(1, repo.queries.size) // 首次进入空关键词直接查询

        vm.onQueryChange("音")
        runCurrent()
        advanceTimeBy(200)
        runCurrent()
        vm.onQueryChange("音乐")
        runCurrent()
        advanceTimeBy(349)
        runCurrent()
        assertEquals(1, repo.queries.size) // 仍在防抖窗口内

        advanceTimeBy(2)
        runCurrent()

        assertEquals(2, repo.queries.size)
        assertEquals("音乐", repo.queries.last().q)

        val state = vm.uiState.value
        assertTrue(state is SearchUiState.Content)
        state as SearchUiState.Content
        assertEquals("音乐", state.query)
        assertEquals(1, state.total)
        assertEquals("e-音乐", state.items.single().id)
    }

    @Test
    fun `empty result exposes empty state with query and filter`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CatalogFilterStore()
        val repo = FakeCatalogRepository().apply {
            eventsHandler = { Result.success(EventPage(emptyList(), 0, null, false)) }
        }
        val vm = SearchViewModel(repo, store, dispatcher)
        vm.onQueryChange("不存在")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 10)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state is SearchUiState.Empty)
        state as SearchUiState.Empty
        assertEquals("不存在", state.query)
        assertEquals("不存在", state.filter.query)
    }

    @Test
    fun `clearFilters keeps keyword and drops other filter conditions`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CatalogFilterStore().apply {
            apply(
                EventFilter(
                    query = "设计",
                    categories = setOf("DESIGN"),
                    cityCode = "310000",
                    minPrice = "0",
                    maxPrice = "100",
                ),
            )
        }
        val repo = FakeCatalogRepository()
        val vm = SearchViewModel(repo, store, dispatcher)
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 10)
        advanceUntilIdle()

        vm.clearFilters()
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS + 10)
        advanceUntilIdle()

        assertEquals(EventFilter(query = "设计"), store.filter.value)
        val lastQuery = repo.queries.last()
        assertEquals("设计", lastQuery.q)
        assertTrue(lastQuery.categories.isEmpty())
        assertEquals(null, lastQuery.cityCode)
        assertEquals(null, lastQuery.minPrice)
    }

    @Test
    fun `failure maps to error state and retry re-queries`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CatalogFilterStore()
        val repo = FakeCatalogRepository().apply {
            eventsHandler = { Result.failure(ApiException(ErrorCodes.NETWORK)) }
        }
        val vm = SearchViewModel(repo, store, dispatcher)
        advanceUntilIdle()

        assertEquals(
            SearchUiState.Error("", UiText.Res(R.string.error_network)),
            vm.uiState.value,
        )
        val callsBeforeRetry = repo.queries.size
        repo.eventsHandler = { Result.success(EventPage(listOf(sampleEvent()), 1, null, false)) }

        vm.retry()
        advanceUntilIdle()

        assertEquals(callsBeforeRetry + 1, repo.queries.size)
        assertTrue(vm.uiState.value is SearchUiState.Content)
    }

    @Test
    fun `load more appends next page and keeps stable order`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CatalogFilterStore()
        val repo = FakeCatalogRepository().apply {
            eventsHandler = { query ->
                if (query.cursor == null) {
                    Result.success(EventPage(listOf(sampleEvent("e1"), sampleEvent("e2")), 3, "c2", true))
                } else {
                    Result.success(EventPage(listOf(sampleEvent("e2"), sampleEvent("e3")), 3, null, false))
                }
            }
        }
        val vm = SearchViewModel(repo, store, dispatcher)
        advanceUntilIdle()
        vm.loadMore()
        advanceUntilIdle()

        val state = vm.uiState.value as SearchUiState.Content
        assertEquals(listOf("e1", "e2", "e3"), state.items.map { it.id })
        assertEquals(3, state.total)
        assertEquals(false, state.hasMore)
    }
}
