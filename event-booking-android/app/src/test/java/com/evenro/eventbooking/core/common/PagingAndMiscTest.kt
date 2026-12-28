package com.evenro.eventbooking.core.common

import com.evenro.eventbooking.core.model.AppNotification
import com.evenro.eventbooking.core.model.EventSummary
import com.evenro.eventbooking.core.model.ReminderRule
import com.evenro.eventbooking.core.model.RuleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PagingAndMiscTest {
    private fun event(id: String) = EventSummary(
        id = id,
        title = "活动 $id",
        categoryCode = "MUSIC",
        coverUrl = null,
        startTime = null,
        endTime = null,
        saleStartTime = null,
        saleEndTime = null,
        venueName = null,
        address = null,
        cityCode = null,
        organizerId = "org-1",
        organizerName = null,
        priceMin = null,
        priceMax = null,
    )

    @Test
    fun `mergeById keeps existing order and appends only unseen incoming items`() {
        val existing = listOf(event("1"), event("2"), event("3"))
        val incoming = listOf(event("3"), event("4"), event("2"), event("5"))
        val merged = PagingMerge.mergeById(existing, incoming) { it.id }
        assertEquals(listOf("1", "2", "3", "4", "5"), merged.map { it.id })
    }

    @Test
    fun `mergeById returns existing list when incoming is empty`() {
        val existing = listOf(event("1"), event("2"))
        assertEquals(existing, PagingMerge.mergeById(existing, emptyList()) { it.id })
    }

    @Test
    fun `mergeNotifications deduplicates by id`() {
        val first = AppNotification(id = "n1", notificationType = "ON_SALE", templateCode = "", title = "t1", content = "c1")
        val second = AppNotification(id = "n2", notificationType = "ON_SALE", templateCode = "", title = "t2", content = "c2")
        val merged = PagingMerge.mergeNotifications(listOf(first), listOf(first.copy(read = true), second)) { it.id }
        assertEquals(listOf("n1", "n2"), merged.map { it.id })
        assertFalse(merged.first().read)
    }

    @Test
    fun `route resolver extracts event id from route paths`() {
        assertEquals("evt-123", RouteResolver.eventIdFromRoutePath("/events/evt-123"))
        assertEquals("evt-123", RouteResolver.eventIdFromRoutePath("events/evt-123?from=push"))
        assertEquals("abc", RouteResolver.eventIdFromRoutePath("/events/abc/"))
        assertNull(RouteResolver.eventIdFromRoutePath("/organizers/1"))
        assertNull(RouteResolver.eventIdFromRoutePath("/events/"))
        assertNull(RouteResolver.eventIdFromRoutePath(null))
        assertNull(RouteResolver.eventIdFromRoutePath(""))
    }

    @Test
    fun `rule catalog builds all event rules with defaults when server returns partial rules`() {
        val serverRules = listOf(
            ReminderRule(id = "r1", ruleCode = "ON_SALE", offsetMinutes = 15, enabled = false, mandatory = false),
            ReminderRule(id = "r2", ruleCode = "EVENT_CHANGE", offsetMinutes = 0, enabled = false, mandatory = true),
            ReminderRule(id = "r3", ruleCode = "EVENT_REMIND", offsetMinutes = 60, enabled = true, mandatory = false),
        )
        val items = RuleCatalog.buildEditorItems("EVENT", serverRules)
        assertEquals(6, items.size)
        assertEquals(listOf("ON_SALE", "STOCK_RETURN", "EVENT_CHANGE", "EVENT_CANCEL", "EVENT_REMIND", "EVENT_REMIND"), items.map { it.ruleCode })
        assertEquals(listOf(15, 0, 0, 0, 1440, 60), items.map { it.offsetMinutes })
        assertFalse(items[0].enabled) // 服务端关闭开售提醒
        assertFalse(items[1].enabled) // 缺失规则回落默认关
        assertTrue(items[2].mandatory)
        assertTrue(items[2].enabled) // 必开规则强制开启
        assertTrue(items[3].mandatory)
        assertTrue(items[3].enabled)
        assertFalse(items[4].enabled) // EVENT_REMIND 1440 默认关
        assertTrue(items[5].enabled)
    }

    @Test
    fun `rule catalog builds organizer rule`() {
        val items = RuleCatalog.buildEditorItems("ORGANIZER", emptyList())
        assertEquals(1, items.size)
        assertEquals("ORGANIZER_NEW_EVENT", items.first().ruleCode)
        assertTrue(items.first().enabled)
        assertFalse(items.first().mandatory)
    }
}
