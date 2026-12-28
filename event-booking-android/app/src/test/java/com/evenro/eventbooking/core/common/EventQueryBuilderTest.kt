package com.evenro.eventbooking.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EventQueryBuilderTest {
    private val today = LocalDate.of(2026, 12, 28) // Monday

    @Test
    fun `empty filter builds default upcoming query without optional params`() {
        val query = EventQueryBuilder.build(EventFilter(), scope = EventQueryBuilder.SCOPE_UPCOMING, limit = 10, today = today)
        assertNull(query.q)
        assertTrue(query.categories.isEmpty())
        assertNull(query.dateFrom)
        assertNull(query.dateTo)
        assertNull(query.cityCode)
        assertNull(query.minPrice)
        assertNull(query.maxPrice)
        assertEquals("upcoming", query.scope)
        assertNull(query.cursor)
        assertEquals(10, query.limit)
    }

    @Test
    fun `blank query is omitted while keyword is trimmed`() {
        assertNull(EventQueryBuilder.build(EventFilter(query = "   "), today = today).q)
        assertEquals("音乐", EventQueryBuilder.build(EventFilter(query = "  音乐 "), today = today).q)
    }

    @Test
    fun `categories are normalized deduplicated and sorted`() {
        val filter = EventFilter(categories = setOf("music", "DESIGN", "unknown", "MUSIC"))
        val query = EventQueryBuilder.build(filter, today = today)
        assertEquals(listOf("DESIGN", "MUSIC"), query.categories)
    }

    @Test
    fun `today and tomorrow map to shanghai day boundaries in UTC`() {
        val todayQuery = EventQueryBuilder.build(EventFilter(timeOption = TimeFilterOption.TODAY), today = today)
        assertEquals("2026-12-27T16:00:00Z", todayQuery.dateFrom)
        assertEquals("2026-12-28T16:00:00Z", todayQuery.dateTo)

        val tomorrowQuery = EventQueryBuilder.build(EventFilter(timeOption = TimeFilterOption.TOMORROW), today = today)
        assertEquals("2026-12-28T16:00:00Z", tomorrowQuery.dateFrom)
        assertEquals("2026-12-29T16:00:00Z", tomorrowQuery.dateTo)
    }

    @Test
    fun `this week spans from today to end of sunday`() {
        val query = EventQueryBuilder.build(EventFilter(timeOption = TimeFilterOption.THIS_WEEK), today = today)
        assertEquals("2026-12-27T16:00:00Z", query.dateFrom)
        assertEquals("2027-01-03T16:00:00Z", query.dateTo)
    }

    @Test
    fun `custom range maps start and end dates inclusively`() {
        val filter = EventFilter(
            timeOption = TimeFilterOption.CUSTOM,
            customStartDate = "2026-12-01",
            customEndDate = "2026-12-05",
        )
        val query = EventQueryBuilder.build(filter, today = today)
        assertEquals("2026-11-30T16:00:00Z", query.dateFrom)
        assertEquals("2026-12-05T16:00:00Z", query.dateTo)
    }

    @Test
    fun `city price scope cursor and limit are passed through`() {
        val filter = EventFilter(
            query = "爵士",
            categories = setOf("MUSIC"),
            timeOption = TimeFilterOption.TOMORROW,
            cityCode = "310000",
            minPrice = "100",
            maxPrice = "300",
        )
        val query = EventQueryBuilder.build(
            filter = filter,
            scope = EventQueryBuilder.SCOPE_PAST,
            cursor = "cursor-2",
            limit = 20,
            today = today,
        )
        assertEquals("爵士", query.q)
        assertEquals(listOf("MUSIC"), query.categories)
        assertEquals("310000", query.cityCode)
        assertEquals("100", query.minPrice)
        assertEquals("300", query.maxPrice)
        assertEquals("past", query.scope)
        assertEquals("cursor-2", query.cursor)
        assertEquals(20, query.limit)
    }

    @Test
    fun `custom range validation rejects malformed or reversed dates`() {
        assertTrue(EventQueryBuilder.isCustomRangeValid(EventFilter(customStartDate = "2026-12-01", customEndDate = "2026-12-05")))
        assertTrue(EventQueryBuilder.isCustomRangeValid(EventFilter(customStartDate = "", customEndDate = "")))
        assertFalse(EventQueryBuilder.isCustomRangeValid(EventFilter(customStartDate = "2026-12-05", customEndDate = "2026-12-01")))
        assertFalse(EventQueryBuilder.isCustomRangeValid(EventFilter(customStartDate = "12/01", customEndDate = "")))
        assertFalse(EventQueryBuilder.isCustomRangeValid(EventFilter(customStartDate = "", customEndDate = "bad")))
    }

    @Test
    fun `price range validation rejects negative non numeric and reversed input`() {
        assertTrue(EventQueryBuilder.isPriceRangeValid(null, null))
        assertTrue(EventQueryBuilder.isPriceRangeValid("0", "100"))
        assertTrue(EventQueryBuilder.isPriceRangeValid("100", "100"))
        assertTrue(EventQueryBuilder.isPriceRangeValid("300", null))
        assertFalse(EventQueryBuilder.isPriceRangeValid("300", "100"))
        assertFalse(EventQueryBuilder.isPriceRangeValid("abc", null))
        assertFalse(EventQueryBuilder.isPriceRangeValid("-1", "10"))
    }

    @Test
    fun `active filter count counts filter groups and ignores keyword`() {
        assertEquals(0, EventFilter(query = "音乐").activeFilterCount)
        val filter = EventFilter(
            categories = setOf("MUSIC"),
            timeOption = TimeFilterOption.TODAY,
            cityCode = "310000",
            minPrice = "0",
        )
        assertEquals(4, filter.activeFilterCount)
        assertTrue(filter.hasActiveFilters)
    }
}
