package com.evenro.eventbooking.core.model

import androidx.annotation.StringRes
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.RuleSummaryItem

/** 一条提醒规则的静态定义（展示名、说明、是否必开、默认开关）。 */
data class RuleSpec(
    val ruleCode: String,
    val offsetMinutes: Int,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val mandatory: Boolean,
    val defaultEnabled: Boolean,
    val iconRes: Int,
)

/** 编辑态的单条规则。 */
data class RuleEditorItem(
    val ruleCode: String,
    val offsetMinutes: Int,
    val enabled: Boolean,
    val mandatory: Boolean,
    val spec: RuleSpec,
)

/**
 * 提醒规则目录与合并逻辑（与契约 SUB-02 一致）：
 * - 活动订阅：ON_SALE(15)、STOCK_RETURN(0)、EVENT_CHANGE(必开)、EVENT_CANCEL(必开)、EVENT_REMIND(1440)、EVENT_REMIND(60)
 * - 主办方订阅：ORGANIZER_NEW_EVENT
 */
object RuleCatalog {
    const val RULE_ON_SALE = "ON_SALE"
    const val RULE_STOCK_RETURN = "STOCK_RETURN"
    const val RULE_EVENT_CHANGE = "EVENT_CHANGE"
    const val RULE_EVENT_CANCEL = "EVENT_CANCEL"
    const val RULE_EVENT_REMIND = "EVENT_REMIND"
    const val RULE_ORGANIZER_NEW_EVENT = "ORGANIZER_NEW_EVENT"

    val eventSpecs: List<RuleSpec> = listOf(
        RuleSpec(
            ruleCode = RULE_ON_SALE,
            offsetMinutes = 15,
            titleRes = R.string.rule_on_sale_title,
            descRes = R.string.rule_on_sale_desc,
            mandatory = false,
            defaultEnabled = true,
            iconRes = R.drawable.ic_campaign,
        ),
        RuleSpec(
            ruleCode = RULE_STOCK_RETURN,
            offsetMinutes = 0,
            titleRes = R.string.rule_stock_title,
            descRes = R.string.rule_stock_desc,
            mandatory = false,
            defaultEnabled = false,
            iconRes = R.drawable.ic_inventory_2_fill,
        ),
        RuleSpec(
            ruleCode = RULE_EVENT_CHANGE,
            offsetMinutes = 0,
            titleRes = R.string.rule_change_title,
            descRes = R.string.rule_change_desc,
            mandatory = true,
            defaultEnabled = true,
            iconRes = R.drawable.ic_edit,
        ),
        RuleSpec(
            ruleCode = RULE_EVENT_CANCEL,
            offsetMinutes = 0,
            titleRes = R.string.rule_cancel_title,
            descRes = R.string.rule_cancel_desc,
            mandatory = true,
            defaultEnabled = true,
            iconRes = R.drawable.ic_event_busy_fill,
        ),
        RuleSpec(
            ruleCode = RULE_EVENT_REMIND,
            offsetMinutes = 1440,
            titleRes = R.string.rule_remind_1d_title,
            descRes = R.string.rule_remind_1d_desc,
            mandatory = false,
            defaultEnabled = false,
            iconRes = R.drawable.ic_alarm,
        ),
        RuleSpec(
            ruleCode = RULE_EVENT_REMIND,
            offsetMinutes = 60,
            titleRes = R.string.rule_remind_1h_title,
            descRes = R.string.rule_remind_1h_desc,
            mandatory = false,
            defaultEnabled = true,
            iconRes = R.drawable.ic_alarm,
        ),
    )

    val organizerSpecs: List<RuleSpec> = listOf(
        RuleSpec(
            ruleCode = RULE_ORGANIZER_NEW_EVENT,
            offsetMinutes = 0,
            titleRes = R.string.rule_org_new_title,
            descRes = R.string.rule_org_new_desc,
            mandatory = false,
            defaultEnabled = true,
            iconRes = R.drawable.ic_campaign,
        ),
    )

    fun specsFor(targetType: String?): List<RuleSpec> =
        if (TargetType.fromApiValue(targetType) == TargetType.ORGANIZER) organizerSpecs else eventSpecs

    /**
     * 把服务端规则合并到完整规则目录：命中则使用服务端开关；缺失则用默认值；
     * 服务端标记 mandatory 或目录要求必开的规则一律锁定为开启。
     */
    fun buildEditorItems(targetType: String?, rules: List<ReminderRule>): List<RuleEditorItem> {
        val specs = specsFor(targetType)
        return specs.map { spec ->
            val matched = rules.firstOrNull { it.ruleCode == spec.ruleCode && it.offsetMinutes == spec.offsetMinutes }
                ?: rules.firstOrNull { it.ruleCode == spec.ruleCode && spec.ruleCode != RULE_EVENT_REMIND }
            val mandatory = spec.mandatory || matched?.mandatory == true
            val enabled = if (mandatory) true else (matched?.enabled ?: spec.defaultEnabled)
            RuleEditorItem(
                ruleCode = spec.ruleCode,
                offsetMinutes = spec.offsetMinutes,
                enabled = enabled,
                mandatory = mandatory,
                spec = spec,
            )
        }
    }

    /** 规则摘要文本的纯数据形式。 */
    fun summaryItems(rules: List<ReminderRule>): List<RuleSummaryItem> =
        rules.map { RuleSummaryItem(it.ruleCode, it.offsetMinutes, it.enabled) }
}
