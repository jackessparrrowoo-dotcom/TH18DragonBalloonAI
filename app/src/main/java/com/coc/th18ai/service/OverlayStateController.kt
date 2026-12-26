package com.coc.th18ai.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class HudRunState { IDLE, ANALYZING, PAUSED }
enum class HudTab(val label: String) { STRATEGY("Strategy"), ARMY("Army"), HEROES("Heroes"), SPELLS("Spells") }

data class FloatingHudSnapshot(
    val isOverlayRunning: Boolean = false,
    val runState: HudRunState = HudRunState.IDLE,
    val activeTab: HudTab = HudTab.STRATEGY,
    val isClashInForeground: Boolean = false,
    val strategySummary: String = "SW Entry · 14 Balloons + 8 Dragon Riders + Stone Slammer",
    val armySummary: String = "14 Loons · 8 Dragon Riders · 3 Dragons · 6 Minions",
    val heroSummary: String = "GW (Tome) · MP (Dark Orb) · DD (SOLO!) · RC (Spear)",
    val spellSummary: String = "0:18 Rage → 0:28 Totem + Tome → 0:38 Freeze → 0:55 Haste/Revive"
)

object OverlayStateController {
    private val _state = MutableStateFlow(FloatingHudSnapshot())
    val state: StateFlow<FloatingHudSnapshot> = _state.asStateFlow()

    fun setOverlayRunning(running: Boolean) {
        _state.value = _state.value.copy(
            isOverlayRunning = running,
            runState = if (running) _state.value.runState else HudRunState.IDLE
        )
    }

    fun setRunState(runState: HudRunState) {
        _state.value = _state.value.copy(runState = runState)
    }

    fun setTab(tab: HudTab) {
        _state.value = _state.value.copy(activeTab = tab)
    }

    fun setClashForeground(inForeground: Boolean) {
        _state.value = _state.value.copy(isClashInForeground = inForeground)
    }

    fun updateSummaries(
        strategySummary: String? = null,
        armySummary: String? = null,
        heroSummary: String? = null,
        spellSummary: String? = null
    ) {
        val cur = _state.value
        _state.value = cur.copy(
            strategySummary = strategySummary ?: cur.strategySummary,
            armySummary = armySummary ?: cur.armySummary,
            heroSummary = heroSummary ?: cur.heroSummary,
            spellSummary = spellSummary ?: cur.spellSummary
        )
    }
}
