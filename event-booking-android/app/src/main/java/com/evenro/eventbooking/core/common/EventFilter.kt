package com.evenro.eventbooking.core.common

import com.evenro.eventbooking.core.model.EventCategory
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class TimeFilterOption { ANY, TODAY, TOMORROW, THIS_WEEK, CUSTOM }

/** 搜索 / 筛选页共享的筛选条件（纯数据，可测试）。 */
data class EventFilter(
    val query: String = "",
    val categories: Set<String> = emptySet(),
    val timeOption: TimeFilterOption = TimeFilterOption.ANY,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val cityCode: String? = null,
    val minPrice: String? = null,
    val maxPrice: String? = null,
) {
    val activeFilterCount: Int
        get() = listOf(
            categories.isNotEmpty(),
            timeOption != TimeFilterOption.ANY,
            !cityCode.isNullOrBlank(),
            !minPrice.isNullOrBlank() || !maxPrice.isNullOrBlank(),
        ).count { it }

    val hasActiveFilters: Boolean get() = activeFilterCount > 0

    fun normalized(): EventFilter = copy(
        query = query.trim(),
        categories = EventCategory.codesOf(categories).toSet(),
        customStartDate = customStartDate.trim(),
        customEndDate = customEndDate.trim(),
        cityCode = cityCode?.trim()?.takeIf { it.isNotEmpty() },
        minPrice = minPrice?.trim()?.takeIf { it.isNotEmpty() },
        maxPrice = maxPrice?.trim()?.takeIf { it.isNotEmpty() },
    )
}

/** 服务端查询参数（GET /api/catalog/events）。 */
data class EventQuery(
    val q: String? = null,
    val categories: List<String> = emptyList(),
    val dateFrom: String? = null,
    val dateTo: String? = null,
    val cityCode: String? = null,
    val minPrice: String? = null,
    val maxPrice: String? = null,
    val scope: String? = null,
    val cursor: String? = null,
    val limit: Int? = null,
)

/** 将筛选条件转换为查询参数；时间以当天 00:00（Asia/Shanghai）对应的 UTC ISO-8601 传入。 */
object EventQueryBuilder {
    const val SCOPE_UPCOMING = "upcoming"
    const val SCOPE_PAST = "past"
    const val DEFAULT_LIMIT = 10

    fun build(
        filter: EventFilter,
        scope: String = SCOPE_UPCOMING,
        cursor: String? = null,
        limit: Int = DEFAULT_LIMIT,
        today: LocalDate = LocalDate.now(Formatters.defaultZone),
    ): EventQuery {
        val clean = filter.normalized()
        val (dateFrom, dateTo) = resolveDateRange(clean, today)
        return EventQuery(
            q = clean.query.takeIf { it.isNotEmpty() },
            categories = clean.categories.toList().sorted(),
            dateFrom = dateFrom,
            dateTo = dateTo,
            cityCode = clean.cityCode,
            minPrice = clean.minPrice,
            maxPrice = clean.maxPrice,
            scope = scope,
            cursor = cursor?.takeIf { it.isNotBlank() },
            limit = limit,
        )
    }

    fun resolveDateRange(filter: EventFilter, today: LocalDate): Pair<String?, String?> {
        return when (filter.timeOption) {
            TimeFilterOption.ANY -> null to null
            TimeFilterOption.TODAY -> Formatters.startOfDayUtc(today) to Formatters.endOfDayExclusiveUtc(today)
            TimeFilterOption.TOMORROW -> {
                val tomorrow = today.plusDays(1)
                Formatters.startOfDayUtc(tomorrow) to Formatters.endOfDayExclusiveUtc(tomorrow)
            }
            TimeFilterOption.THIS_WEEK -> {
                val sunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                Formatters.startOfDayUtc(today) to Formatters.endOfDayExclusiveUtc(sunday)
            }
            TimeFilterOption.CUSTOM -> {
                val start = Formatters.parseDateInput(filter.customStartDate)
                val end = Formatters.parseDateInput(filter.customEndDate)
                val from = start?.let { Formatters.startOfDayUtc(it) }
                val to = end?.let { Formatters.endOfDayExclusiveUtc(it) }
                from to to
            }
        }
    }

    /** 自定义时间校验：返回 false 表示日期格式错误或起止顺序颠倒。 */
    fun isCustomRangeValid(filter: EventFilter): Boolean {
        val startText = filter.customStartDate.trim()
        val endText = filter.customEndDate.trim()
        val start = if (startText.isEmpty()) null else Formatters.parseDateInput(startText) ?: return false
        val end = if (endText.isEmpty()) null else Formatters.parseDateInput(endText) ?: return false
        if (start != null && end != null && end.isBefore(start)) return false
        return true
    }

    /** 价格区间校验：返回 false 表示非数字/负数或最低价高于最高价。 */
    fun isPriceRangeValid(minPrice: String?, maxPrice: String?): Boolean {
        val min = parsePrice(minPrice) ?: return minPrice.isNullOrBlank()
        val max = parsePrice(maxPrice) ?: return maxPrice.isNullOrBlank()
        return min <= max
    }

    private fun parsePrice(raw: String?): Double? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        return text.toDoubleOrNull()?.takeIf { it >= 0 }
    }
}
