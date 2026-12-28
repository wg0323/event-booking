package com.evenro.eventbooking.core.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException

/** 展示层格式化纯函数（金额、时间、相对时间、提醒摘要）。集中管理动态文案模板。 */
data class PricePresentation(val amount: String, val suffix: String?)

object Formatters {
    const val CURRENCY_CNY = "CNY"
    private const val DEFAULT_ZONE_ID = "Asia/Shanghai"
    val defaultZone: ZoneId = ZoneId.of(DEFAULT_ZONE_ID)

    // ---------- 金额 ----------

    /**
     * 将服务端金额字符串（如 "299.00"）格式化为 "¥299"；非 CNY 时带币种前缀。
     * 非法或空值返回 null。
     */
    fun formatPrice(amount: String?, currency: String = CURRENCY_CNY): String? {
        val raw = amount?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val decimal = try {
            BigDecimal(raw).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        } catch (e: NumberFormatException) {
            return null
        }
        val number = if (decimal.scale() < 0) decimal.setScale(0) else decimal
        val symbol = if (currency.equals(CURRENCY_CNY, ignoreCase = true) || currency.isBlank()) "¥" else "$currency "
        return symbol + number.toPlainString()
    }

    /**
     * 活动起价展示：priceAvailable=false 时由调用方隐藏价格区（返回 null）；
     * 起价为 0 展示“免费”；min==max 展示固定价；否则展示“¥299 起”。
     */
    fun pricePresentation(
        priceAvailable: Boolean,
        priceMin: String?,
        priceMax: String?,
        currency: String = CURRENCY_CNY,
    ): PricePresentation? {
        if (!priceAvailable) return null
        val minDecimal = priceMin?.toBigDecimalOrNull()
        val maxDecimal = priceMax?.toBigDecimalOrNull()
        val minText = formatPrice(priceMin, currency)
        val maxText = formatPrice(priceMax, currency)
        return when {
            minText == null && maxText == null -> PricePresentation("价格待定", null)
            minText == null -> PricePresentation(maxText.orEmpty() + " 起", null)
            minDecimal != null && minDecimal.compareTo(BigDecimal.ZERO) == 0 -> PricePresentation("免费", null)
            maxDecimal == null -> PricePresentation(minText, "起")
            maxDecimal.compareTo(minDecimal) == 0 -> PricePresentation(minText, null)
            else -> PricePresentation(minText, "起")
        }
    }

    /** 单票价：0 元展示“免费”，否则 "¥128"。 */
    fun formatTicketPrice(amount: String?, currency: String = CURRENCY_CNY): String {
        val decimal = amount?.toBigDecimalOrNull()
        if (decimal != null && decimal.compareTo(BigDecimal.ZERO) == 0) return "免费"
        return formatPrice(amount, currency) ?: "价格待定"
    }

    private fun String.toBigDecimalOrNull(): BigDecimal? = try {
        BigDecimal(trim())
    } catch (e: NumberFormatException) {
        null
    }

    // ---------- 时间 ----------

    fun parseInstant(iso: String?): Instant? {
        val raw = iso?.trim().orEmpty()
        if (raw.isEmpty()) return null
        return try {
            Instant.parse(raw)
        } catch (e: DateTimeParseException) {
            try {
                // 容错：带偏移量（如 +08:00）的时间
                java.time.OffsetDateTime.parse(raw).toInstant()
            } catch (e2: DateTimeParseException) {
                null
            }
        }
    }

    fun toLocalDate(iso: String?, zone: ZoneId = defaultZone): LocalDate? =
        parseInstant(iso)?.atZone(zone)?.toLocalDate()

    private fun ZonedDateTime.hhmm(): String = "%02d:%02d".format(hour, minute)

    /**
     * 活动列表展示时间：
     * - 同一天："11月02日 19:00"
     * - 跨天同月："10月25–27日"
     * - 跨天跨月："10月18日–11月18日"
     * - 非当年："2025年11月20日"
     * - 解析失败："时间待定"
     */
    fun formatEventTime(
        startIso: String?,
        endIso: String?,
        now: Instant = Instant.now(),
        zone: ZoneId = defaultZone,
    ): String {
        val start = parseInstant(startIso)?.atZone(zone) ?: return "时间待定"
        val end = parseInstant(endIso)?.atZone(zone)
        val nowYear = now.atZone(zone).year
        if (end == null || end.toLocalDate() == start.toLocalDate()) {
            return if (start.year != nowYear) {
                "%d年%d月%d日".format(start.year, start.monthValue, start.dayOfMonth)
            } else {
                "%d月%02d日 %s".format(start.monthValue, start.dayOfMonth, start.hhmm())
            }
        }
        if (start.toLocalDate() == end.toLocalDate()) {
            return "%d月%02d日 %s".format(start.monthValue, start.dayOfMonth, start.hhmm())
        }
        return if (start.year != nowYear || end.year != nowYear) {
            "%d年%d月%d日–%d年%d月%d日".format(
                start.year, start.monthValue, start.dayOfMonth, end.year, end.monthValue, end.dayOfMonth,
            )
        } else if (start.monthValue == end.monthValue) {
            "%d月%d–%d日".format(start.monthValue, start.dayOfMonth, end.dayOfMonth)
        } else {
            "%d月%d日–%d月%d日".format(start.monthValue, start.dayOfMonth, end.monthValue, end.dayOfMonth)
        }
    }

    /** 详情页时间：单日展示起止时刻，多日展示“10月25–27日 19:30 开场”。 */
    fun formatDetailTime(
        startIso: String?,
        endIso: String?,
        now: Instant = Instant.now(),
        zone: ZoneId = defaultZone,
    ): String {
        val start = parseInstant(startIso)?.atZone(zone) ?: return "时间待定"
        val end = parseInstant(endIso)?.atZone(zone)
        if (end != null && end.toLocalDate() == start.toLocalDate()) {
            val date = if (start.year != now.atZone(zone).year) {
                "%d年%d月%d日".format(start.year, start.monthValue, start.dayOfMonth)
            } else {
                "%d月%02d日".format(start.monthValue, start.dayOfMonth)
            }
            return "%s %s–%s".format(date, start.hhmm(), end.hhmm())
        }
        val base = formatEventTime(startIso, endIso, now, zone)
        return "$base ${start.hhmm()} 开场"
    }

    /** 日期区间（筛选自定义时间用），格式 yyyy-MM-dd。 */
    fun formatDateIso(date: LocalDate): String = date.toString()

    /** 解析 yyyy-MM-dd，失败返回 null。 */
    fun parseDateInput(text: String): LocalDate? = try {
        LocalDate.parse(text.trim())
    } catch (e: DateTimeParseException) {
        null
    }

    /** 某日 00:00:00（指定时区）对应的 UTC ISO-8601 字符串，用于 dateFrom。 */
    fun startOfDayUtc(date: LocalDate, zone: ZoneId = defaultZone): String =
        date.atStartOfDay(zone).toInstant().toString()

    /** 某日次日 00:00:00（指定时区）对应的 UTC ISO-8601 字符串，用于 dateTo（开区间上界）。 */
    fun endOfDayExclusiveUtc(date: LocalDate, zone: ZoneId = defaultZone): String =
        date.plusDays(1).atStartOfDay(zone).toInstant().toString()

    /** 相对时间：刚刚 / N 分钟前 / N 小时前 / 昨天 HH:mm / M月d日 / yyyy年M月d日。 */
    fun formatRelativeTime(iso: String?, now: Instant = Instant.now(), zone: ZoneId = defaultZone): String {
        val time = parseInstant(iso)?.atZone(zone) ?: return ""
        val nowZoned = now.atZone(zone)
        val diff = Duration.between(time.toInstant(), nowZoned.toInstant())
        val minutes = diff.toMinutes()
        if (!diff.isNegative && minutes < 1) return "刚刚"
        if (!diff.isNegative && minutes < 60) return "${minutes} 分钟前"
        if (!diff.isNegative && minutes < 24 * 60 && time.toLocalDate() == nowZoned.toLocalDate()) {
            return "${diff.toHours()} 小时前"
        }
        val today = nowZoned.toLocalDate()
        return when {
            time.toLocalDate() == today.minusDays(1) -> "昨天 ${time.hhmm()}"
            time.year == today.year -> "%d月%d日 %s".format(time.monthValue, time.dayOfMonth, time.hhmm())
            else -> "%d年%d月%d日".format(time.year, time.monthValue, time.dayOfMonth)
        }
    }

    /** 订阅卡片副标题：开始时间 · 场馆。 */
    fun formatSubscriptionMeta(startIso: String?, endIso: String?, venueName: String?, now: Instant = Instant.now()): String {
        if (startIso.isNullOrBlank() && venueName.isNullOrBlank()) return "时间地点待定"
        val time = formatEventTime(startIso, endIso, now)
        return if (venueName.isNullOrBlank()) time else "$time · $venueName"
    }

    // ---------- 提醒规则摘要 ----------

    /**
     * 把启用的提醒规则拼成摘要，例如“开售前15分钟 · 开始前1天、1小时”。
     * 规则顺序固定：开售 → 库存回流 → 活动变更 → 活动取消 → 开始前1天 → 开始前1小时；主办方订阅为“新活动发布”。
     */
    fun formatRuleSummary(rules: List<RuleSummaryItem>, isOrganizer: Boolean): String {
        if (isOrganizer) {
            val enabled = rules.any { it.ruleCode == "ORGANIZER_NEW_EVENT" && it.enabled }
            return if (enabled) "新活动发布时提醒" else "未开启提醒"
        }
        val enabled = rules.filter { it.enabled }
        if (enabled.isEmpty()) return "未开启提醒"
        val parts = mutableListOf<String>()
        if (enabled.any { it.ruleCode == "ON_SALE" }) parts += "开售前15分钟"
        if (enabled.any { it.ruleCode == "STOCK_RETURN" }) parts += "库存回流"
        if (enabled.any { it.ruleCode == "EVENT_CHANGE" }) parts += "活动变更"
        if (enabled.any { it.ruleCode == "EVENT_CANCEL" }) parts += "活动取消"
        val reminds = enabled.filter { it.ruleCode == "EVENT_REMIND" }.map { it.offsetMinutes }.distinct().sortedDescending()
        if (reminds.isNotEmpty()) {
            val labels = reminds.mapNotNull { minutes ->
                when (minutes) {
                    1440 -> "1天"
                    60 -> "1小时"
                    else -> null
                }
            }
            if (labels.isNotEmpty()) parts += "开始前" + labels.joinToString("、")
        }
        return parts.joinToString(" · ").ifEmpty { "未开启提醒" }
    }
}

/** 规则摘要所需的纯数据，避免 Formatters 依赖领域模型。 */
data class RuleSummaryItem(val ruleCode: String, val offsetMinutes: Int, val enabled: Boolean)
