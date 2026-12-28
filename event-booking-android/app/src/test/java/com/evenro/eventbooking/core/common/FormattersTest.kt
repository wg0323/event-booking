package com.evenro.eventbooking.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class FormattersTest {
    private val now: Instant = Instant.parse("2026-10-20T04:00:00Z")

    @Test
    fun `formatPrice trims trailing zeros and keeps two-decimal rounding`() {
        assertEquals("¥299", Formatters.formatPrice("299.00"))
        assertEquals("¥79.5", Formatters.formatPrice("79.50"))
        assertEquals("¥0", Formatters.formatPrice("0.00"))
        assertEquals("¥128", Formatters.formatPrice("128"))
        assertEquals("USD 128", Formatters.formatPrice("128.00", "USD"))
        assertNull(Formatters.formatPrice(null))
        assertNull(Formatters.formatPrice("  "))
        assertNull(Formatters.formatPrice("abc"))
    }

    @Test
    fun `pricePresentation hides price when service degraded`() {
        assertNull(Formatters.pricePresentation(priceAvailable = false, priceMin = "299.00", priceMax = "599.00"))
    }

    @Test
    fun `pricePresentation handles free fixed and range prices`() {
        assertEquals(PricePresentation("¥299", null), Formatters.pricePresentation(true, "299.00", "299.00"))
        assertEquals(PricePresentation("¥299", "起"), Formatters.pricePresentation(true, "299.00", "599.00"))
        assertEquals(PricePresentation("免费", null), Formatters.pricePresentation(true, "0.00", "0.00"))
        assertEquals(PricePresentation("价格待定", null), Formatters.pricePresentation(true, null, null))
    }

    @Test
    fun `formatTicketPrice shows free for zero amount`() {
        assertEquals("免费", Formatters.formatTicketPrice("0"))
        assertEquals("¥128", Formatters.formatTicketPrice("128.00"))
        assertEquals("价格待定", Formatters.formatTicketPrice(null))
    }

    @Test
    fun `formatEventTime renders single day and multi day ranges in Asia-Shanghai`() {
        assertEquals(
            "11月02日 19:00",
            Formatters.formatEventTime("2026-11-02T11:00:00Z", "2026-11-02T13:00:00Z", now),
        )
        assertEquals(
            "10月25–27日",
            Formatters.formatEventTime("2026-10-25T11:30:00Z", "2026-10-27T13:00:00Z", now),
        )
        assertEquals(
            "10月18日–11月18日",
            Formatters.formatEventTime("2026-10-18T02:00:00Z", "2026-11-18T10:00:00Z", now),
        )
        assertEquals(
            "2025年11月20日",
            Formatters.formatEventTime("2025-11-20T02:00:00Z", "2025-11-20T10:00:00Z", now),
        )
        assertEquals("时间待定", Formatters.formatEventTime(null, null, now))
    }

    @Test
    fun `formatDetailTime includes start-end clock for single day and opening time for multi day`() {
        assertEquals(
            "11月02日 19:00–21:00",
            Formatters.formatDetailTime("2026-11-02T11:00:00Z", "2026-11-02T13:00:00Z", now),
        )
        assertEquals(
            "10月25–27日 19:30 开场",
            Formatters.formatDetailTime("2026-10-25T11:30:00Z", "2026-10-27T13:00:00Z", now),
        )
    }

    @Test
    fun `formatRelativeTime renders minutes hours yesterday and dates`() {
        val base = Instant.parse("2026-10-20T12:00:00Z")
        assertEquals("8 分钟前", Formatters.formatRelativeTime("2026-10-20T11:52:00Z", base))
        assertEquals("1 小时前", Formatters.formatRelativeTime("2026-10-20T11:00:00Z", base))
        assertEquals("昨天 18:20", Formatters.formatRelativeTime("2026-10-19T10:20:00Z", base))
        assertEquals("10月10日 10:00", Formatters.formatRelativeTime("2026-10-10T02:00:00Z", base))
        assertEquals("2025年10月10日", Formatters.formatRelativeTime("2025-10-10T02:00:00Z", base))
        assertEquals("", Formatters.formatRelativeTime(null, base))
    }

    @Test
    fun `formatRuleSummary lists enabled rules in canonical order`() {
        val defaults = listOf(
            RuleSummaryItem("ON_SALE", 15, true),
            RuleSummaryItem("STOCK_RETURN", 0, false),
            RuleSummaryItem("EVENT_CHANGE", 0, true),
            RuleSummaryItem("EVENT_CANCEL", 0, true),
            RuleSummaryItem("EVENT_REMIND", 1440, false),
            RuleSummaryItem("EVENT_REMIND", 60, true),
        )
        assertEquals(
            "开售前15分钟 · 活动变更 · 活动取消 · 开始前1小时",
            Formatters.formatRuleSummary(defaults, isOrganizer = false),
        )
        val bothReminders = defaults.map { item ->
            if (item.ruleCode == "EVENT_REMIND" && item.offsetMinutes == 1440) item.copy(enabled = true) else item
        }
        assertEquals(
            "开售前15分钟 · 活动变更 · 活动取消 · 开始前1天、1小时",
            Formatters.formatRuleSummary(bothReminders, isOrganizer = false),
        )
        assertEquals(
            "新活动发布时提醒",
            Formatters.formatRuleSummary(listOf(RuleSummaryItem("ORGANIZER_NEW_EVENT", 0, true)), isOrganizer = true),
        )
        assertEquals("未开启提醒", Formatters.formatRuleSummary(emptyList(), isOrganizer = false))
        assertEquals("未开启提醒", Formatters.formatRuleSummary(emptyList(), isOrganizer = true))
    }

    @Test
    fun `date helpers convert local day boundary to UTC ISO`() {
        val date = LocalDate.of(2026, 12, 28)
        assertEquals("2026-12-27T16:00:00Z", Formatters.startOfDayUtc(date))
        assertEquals("2026-12-28T16:00:00Z", Formatters.endOfDayExclusiveUtc(date))
        assertEquals(date, Formatters.parseDateInput("2026-12-28"))
        assertNull(Formatters.parseDateInput("2026/12/28"))
        assertNull(Formatters.parseDateInput(""))
    }
}
