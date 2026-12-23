package com.marcvales.noscreen.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marcvales.noscreen.domain.DeviceApps
import com.marcvales.noscreen.domain.InstalledApp
import com.marcvales.noscreen.domain.PauseRule
import com.marcvales.noscreen.domain.PauseRuleStore
import com.marcvales.noscreen.domain.UnlockLength
import com.marcvales.noscreen.domain.matching
import com.marcvales.noscreen.domain.parseAmount
import com.marcvales.noscreen.domain.pickable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppChoice(
    val app: InstalledApp,
    val isSelected: Boolean,
)

data class HomeState(
    val waitText: String,
    val opensAutomatically: Boolean,
    val isUnlockTimed: Boolean,
    val minutesText: String,
    val query: String,
    val apps: List<AppChoice>?,
) {
    val isWaitValid = parseAmount(waitText) != null
    val areMinutesValid = parseAmount(minutesText) != null
}

class HomeViewModel(
    private val rules: PauseRuleStore,
    private val deviceApps: DeviceApps,
) : ViewModel() {
    private data class Draft(
        val waitText: String? = null,
        val minutesText: String? = null,
        val query: String = "",
    )

    private val draft = MutableStateFlow(Draft())
    private val apps = MutableStateFlow<List<InstalledApp>?>(null)

    val state: StateFlow<HomeState?> =
        combine(rules.rule, draft, apps, ::stateOf)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_DELAY_MILLISECONDS), null)

    fun reloadApps() {
        viewModelScope.launch { apps.value = deviceApps.launchable().pickable(deviceApps.protectedApps()) }
    }

    fun search(query: String) = draft.update { it.copy(query = query) }

    fun setSelected(
        packageName: String,
        isSelected: Boolean,
    ) {
        viewModelScope.launch { if (isSelected) rules.select(packageName) else rules.deselect(packageName) }
    }

    fun setWait(text: String) {
        draft.update { it.copy(waitText = text) }
        parseAmount(text)?.let { seconds -> viewModelScope.launch { rules.setWaitSeconds(seconds) } }
    }

    fun setOpensAutomatically(enabled: Boolean) {
        viewModelScope.launch { rules.setOpensAutomatically(enabled) }
    }

    fun setUnlockTimed(isTimed: Boolean) {
        val shown = state.value
        if (shown?.isUnlockTimed == isTimed) return
        val minutes = shown?.minutesText?.let(::parseAmount) ?: DEFAULT_UNLOCK_MINUTES
        if (isTimed) draft.update { it.copy(minutesText = minutes.toString()) }
        save(if (isTimed) UnlockLength.Minutes(minutes) else UnlockLength.UntilLeaving)
    }

    fun setUnlockMinutes(text: String) {
        draft.update { it.copy(minutesText = text) }
        parseAmount(text)?.let { save(UnlockLength.Minutes(it)) }
    }

    private fun save(length: UnlockLength) {
        viewModelScope.launch { rules.setUnlockLength(length) }
    }

    private fun stateOf(
        rule: PauseRule,
        draft: Draft,
        apps: List<InstalledApp>?,
    ): HomeState {
        val length = rule.unlockLength
        val savedMinutes = (length as? UnlockLength.Minutes)?.count ?: DEFAULT_UNLOCK_MINUTES
        return HomeState(
            waitText = draft.waitText ?: rule.waitSeconds.toString(),
            opensAutomatically = rule.opensAutomatically,
            isUnlockTimed = length is UnlockLength.Minutes,
            minutesText = draft.minutesText ?: savedMinutes.toString(),
            query = draft.query,
            apps = apps?.matching(draft.query)?.map { AppChoice(it, it.packageName in rule.packageNames) },
        )
    }

    private companion object {
        const val DEFAULT_UNLOCK_MINUTES = 10L
        const val STOP_DELAY_MILLISECONDS = 5_000L
    }
}
