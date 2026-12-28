package com.evenro.eventbooking.feature.subscriptions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.evenro.eventbooking.R
import com.evenro.eventbooking.core.common.UiText
import com.evenro.eventbooking.core.data.SubscriptionRepository
import com.evenro.eventbooking.core.model.ReminderRule
import com.evenro.eventbooking.core.model.RuleCatalog
import com.evenro.eventbooking.core.model.RuleEditorItem
import com.evenro.eventbooking.core.model.RuleUpdate
import com.evenro.eventbooking.core.model.Subscription
import com.evenro.eventbooking.core.model.TargetType
import com.evenro.eventbooking.core.network.ErrorMapper
import com.evenro.eventbooking.di.IoDispatcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SubscriptionTab(val targetType: TargetType, val labelRes: Int) {
    EVENTS(TargetType.EVENT, R.string.subs_tab_events),
    ORGANIZERS(TargetType.ORGANIZER, R.string.subs_tab_organizers),
}

data class RulesEditorState(
    val subscription: Subscription,
    val items: List<RuleEditorItem>,
    val isSaving: Boolean = false,
    val error: UiText? = null,
)

sealed interface SubscriptionsUiState {
    data object Loading : SubscriptionsUiState
    data class Error(val message: UiText) : SubscriptionsUiState
    data class Content(
        val tab: SubscriptionTab = SubscriptionTab.EVENTS,
        val events: List<Subscription> = emptyList(),
        val organizers: List<Subscription> = emptyList(),
        val rulesEditor: RulesEditorState? = null,
        val actionTargetId: String? = null,
    ) : SubscriptionsUiState
}

sealed interface SubscriptionsEvent {
    data class Message(val message: UiText) : SubscriptionsEvent
    data class Cancelled(val message: UiText, val undone: Subscription) : SubscriptionsEvent
    data class RulesSaved(val message: UiText) : SubscriptionsEvent
}

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    private val subscriptionRepository: SubscriptionRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SubscriptionsUiState>(SubscriptionsUiState.Loading)
    val uiState: StateFlow<SubscriptionsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SubscriptionsEvent>(extraBufferCapacity = 2)
    val events: SharedFlow<SubscriptionsEvent> = _events.asSharedFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() {
        load()
    }

    fun selectTab(tab: SubscriptionTab) {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        if (current.tab == tab) return
        _uiState.value = current.copy(tab = tab, actionTargetId = null)
    }

    fun openActionSheet(subscriptionId: String) {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        _uiState.value = current.copy(actionTargetId = subscriptionId)
    }

    fun closeActionSheet() {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        _uiState.value = current.copy(actionTargetId = null)
    }

    fun openRules(subscriptionId: String) {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        val subscription = (current.events + current.organizers).firstOrNull { it.id == subscriptionId } ?: return
        val items = RuleCatalog.buildEditorItems(subscription.targetType, subscription.rules)
        _uiState.value = current.copy(
            actionTargetId = null,
            rulesEditor = RulesEditorState(subscription = subscription, items = items),
        )
    }

    fun closeRules() {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        if (current.rulesEditor?.isSaving == true) return
        _uiState.value = current.copy(rulesEditor = null)
    }

    fun toggleRule(index: Int) {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        val editor = current.rulesEditor ?: return
        if (editor.isSaving) return
        val item = editor.items.getOrNull(index) ?: return
        if (item.mandatory) return
        val updatedItems = editor.items.mapIndexed { i, old ->
            if (i == index) old.copy(enabled = !old.enabled) else old
        }
        _uiState.value = current.copy(rulesEditor = editor.copy(items = updatedItems, error = null))
    }

    fun saveRules() {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        val editor = current.rulesEditor ?: return
        if (editor.isSaving) return
        val updates = editor.items.map { item ->
            RuleUpdate(
                ruleCode = item.ruleCode,
                offsetMinutes = item.offsetMinutes,
                enabled = if (item.mandatory) true else item.enabled,
            )
        }
        _uiState.value = current.copy(rulesEditor = editor.copy(isSaving = true, error = null))
        viewModelScope.launch(ioDispatcher) {
            val result = subscriptionRepository.updateRules(editor.subscription.id, updates)
            val latest = _uiState.value as? SubscriptionsUiState.Content ?: return@launch
            val latestEditor = latest.rulesEditor ?: return@launch
            val updated = result.getOrNull()
            if (updated != null) {
                val merged = updated.copy(
                    subscriptionStatus = updated.subscriptionStatus.ifBlank { editor.subscription.subscriptionStatus },
                    target = updated.target ?: editor.subscription.target,
                    rules = if (updated.rules.isNotEmpty()) updated.rules else mapUpdatedRules(editor, updates),
                    createTime = updated.createTime ?: editor.subscription.createTime,
                )
                _uiState.value = latest.copy(
                    events = replaceSubscription(latest.events, merged, editor.subscription),
                    organizers = replaceSubscription(latest.organizers, merged, editor.subscription),
                    rulesEditor = null,
                )
                _events.emit(SubscriptionsEvent.RulesSaved(UiText.Res(R.string.subs_rules_saved)))
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("save rules failed")
                _uiState.value = latest.copy(
                    rulesEditor = latestEditor.copy(isSaving = false, error = ErrorMapper.toUiText(error)),
                )
            }
        }
    }

    fun cancelSubscription(subscription: Subscription) {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        val targetType = subscription.targetTypeEnum ?: return
        _uiState.value = current.copy(actionTargetId = null)
        viewModelScope.launch(ioDispatcher) {
            val result = subscriptionRepository.unsubscribe(targetType, subscription.targetId)
            val latest = _uiState.value as? SubscriptionsUiState.Content ?: return@launch
            if (result.isSuccess) {
                _uiState.value = latest.copy(
                    events = latest.events.filterNot { it.id == subscription.id },
                    organizers = latest.organizers.filterNot { it.id == subscription.id },
                )
                val messageRes = if (targetType == TargetType.ORGANIZER) {
                    R.string.subs_cancelled_organizer
                } else {
                    R.string.subs_cancelled
                }
                _events.emit(SubscriptionsEvent.Cancelled(UiText.Res(messageRes), subscription))
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("cancel subscription failed")
                _events.emit(SubscriptionsEvent.Message(ErrorMapper.toUiText(error)))
            }
        }
    }

    /** 取消后“撤销”→ 重新订阅并恢复到列表。 */
    fun resubscribe(subscription: Subscription) {
        val current = _uiState.value as? SubscriptionsUiState.Content ?: return
        val targetType = subscription.targetTypeEnum ?: return
        viewModelScope.launch(ioDispatcher) {
            val result = subscriptionRepository.subscribe(targetType, subscription.targetId)
            val latest = _uiState.value as? SubscriptionsUiState.Content ?: return@launch
            val restored = result.getOrNull()
            if (restored != null) {
                val merged = restored.copy(
                    subscriptionStatus = restored.subscriptionStatus.ifBlank { "ACTIVE" },
                    target = restored.target ?: subscription.target,
                    rules = if (restored.rules.isNotEmpty()) restored.rules else subscription.rules,
                )
                _uiState.value = if (targetType == TargetType.ORGANIZER) {
                    latest.copy(organizers = listOf(merged) + latest.organizers.filterNot { it.id == merged.id })
                } else {
                    latest.copy(events = listOf(merged) + latest.events.filterNot { it.id == merged.id })
                }
                _events.emit(SubscriptionsEvent.Message(UiText.Res(R.string.subs_restored)))
            } else {
                val error = result.exceptionOrNull() ?: IllegalStateException("resubscribe failed")
                _events.emit(SubscriptionsEvent.Message(ErrorMapper.toUiText(error)))
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        val previousTab = (_uiState.value as? SubscriptionsUiState.Content)?.tab ?: SubscriptionTab.EVENTS
        _uiState.value = SubscriptionsUiState.Loading
        loadJob = viewModelScope.launch(ioDispatcher) {
            val eventsResult = subscriptionRepository.list(TargetType.EVENT)
            val organizersResult = subscriptionRepository.list(TargetType.ORGANIZER)
            val events = eventsResult.getOrNull()
            val organizers = organizersResult.getOrNull()
            if (events == null || organizers == null) {
                val error = eventsResult.exceptionOrNull()
                    ?: organizersResult.exceptionOrNull()
                    ?: IllegalStateException("load subscriptions failed")
                _uiState.value = SubscriptionsUiState.Error(ErrorMapper.toUiText(error))
                return@launch
            }
            _uiState.value = SubscriptionsUiState.Content(
                tab = previousTab,
                events = events.filter { it.isActive },
                organizers = organizers.filter { it.isActive },
            )
        }
    }

    private fun replaceSubscription(
        list: List<Subscription>,
        updated: Subscription,
        original: Subscription,
    ): List<Subscription> = list.map { item ->
        if (item.id == original.id || item.id == updated.id) updated else item
    }

    private fun mapUpdatedRules(editor: RulesEditorState, updates: List<RuleUpdate>): List<ReminderRule> {
        val existing = editor.subscription.rules
        return updates.map { update ->
            val matched = existing.firstOrNull {
                it.ruleCode == update.ruleCode && it.offsetMinutes == update.offsetMinutes
            }
            ReminderRule(
                id = matched?.id.orEmpty(),
                ruleCode = update.ruleCode,
                offsetMinutes = update.offsetMinutes,
                enabled = update.enabled,
                mandatory = matched?.mandatory ?: false,
            )
        }
    }
}
