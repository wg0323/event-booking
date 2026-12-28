package com.evenro.eventbooking.feature.filters

import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.CatalogFilterStore
import com.evenro.eventbooking.core.common.EventFilter
import com.evenro.eventbooking.core.common.TimeFilterOption
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.model.EventPage
import com.evenro.eventbooking.testutil.FakeCatalogRepository
import com.evenro.eventbooking.testutil.MainDispatcherRule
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
class FiltersViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun catalog(total: Int = 7) = FakeCatalogRepository().apply {
        eventsHandler = { Result.success(EventPage(emptyList(), total, null, false)) }
    }

    @Test
    fun `apply stores normalized filter counts results and emits total`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CatalogFilterStore().apply { updateQuery("爵士") }
        val repo = catalog(total = 7)
        val vm = FiltersViewModel(store, repo, dispatcher)
        val events = mutableListOf<FiltersEvent>()
        val collectJob = launch(dispatcher) { vm.events.collect { events += it } }

        vm.toggleCategory("music")
        vm.toggleCategory("DESIGN")
        vm.selectCity("310000")
        vm.togglePricePreset(pricePresets[2]) // 100-300
        vm.apply()
        advanceUntilIdle()

        val applied = store.filter.value
        assertEquals(setOf("MUSIC", "DESIGN"), applied.categories)
        assertEquals("310000", applied.cityCode)
        assertEquals("100", applied.minPrice)
        assertEquals("300", applied.maxPrice)
        assertEquals("爵士", applied.query)

        val countQuery = repo.queries.single()
        assertEquals(1, countQuery.limit)
        assertNull(countQuery.q)
        assertEquals(listOf("DESIGN", "MUSIC"), countQuery.categories)
        assertEquals("310000", countQuery.cityCode)
        assertEquals(listOf<FiltersEvent>(FiltersEvent.Applied(7)), events)
        assertEquals(false, vm.uiState.value.isCounting)
        collectJob.cancel()
    }

    @Test
    fun `toggle price preset twice clears price range`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val vm = FiltersViewModel(CatalogFilterStore(), catalog(), dispatcher)
        vm.togglePricePreset(pricePresets[1])
        assertEquals("0", vm.uiState.value.draft.minPrice)
        assertEquals("100", vm.uiState.value.draft.maxPrice)
        vm.togglePricePreset(pricePresets[1])
        assertNull(vm.uiState.value.draft.minPrice)
        assertNull(vm.uiState.value.draft.maxPrice)
    }

    @Test
    fun `invalid custom date range blocks apply and shows validation error`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CatalogFilterStore()
        val repo = catalog()
        val vm = FiltersViewModel(store, repo, dispatcher)

        vm.selectTimeOption(TimeFilterOption.CUSTOM)
        vm.onStartDateChange("2026-12-05")
        vm.onEndDateChange("2026-12-01")
        vm.apply()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.filter_invalid_date), vm.uiState.value.error)
        assertTrue(repo.queries.isEmpty())
        assertEquals(EventFilter(), store.filter.value)
        assertEquals(false, vm.uiState.value.isCounting)
    }

    @Test
    fun `invalid price range blocks apply`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = catalog()
        val vm = FiltersViewModel(CatalogFilterStore(), repo, dispatcher)

        vm.onMinPriceChange("300")
        vm.onMaxPriceChange("100")
        vm.apply()
        advanceUntilIdle()

        assertEquals(UiText.Res(R.string.filter_invalid_price), vm.uiState.value.error)
        assertTrue(repo.queries.isEmpty())
    }

    @Test
    fun `price inputs keep digits and a single decimal point`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val vm = FiltersViewModel(CatalogFilterStore(), catalog(), dispatcher)
        vm.onMinPriceChange("1a2.3.4")
        assertEquals("12.34", vm.uiState.value.draft.minPrice)
    }

    @Test
    fun `reset clears filters but preserves search keyword`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val store = CatalogFilterStore().apply {
            apply(EventFilter(query = "爵士", categories = setOf("MUSIC"), cityCode = "310000", minPrice = "100"))
        }
        val vm = FiltersViewModel(store, catalog(), dispatcher)
        assertEquals(setOf("MUSIC"), vm.uiState.value.draft.categories)

        vm.reset()

        val draft = vm.uiState.value.draft
        assertTrue(draft.categories.isEmpty())
        assertNull(draft.cityCode)
        assertNull(draft.minPrice)
        assertEquals(TimeFilterOption.ANY, draft.timeOption)
        assertEquals("爵士", draft.query)
    }
}
