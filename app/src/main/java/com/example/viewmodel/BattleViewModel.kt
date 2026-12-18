package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.engine.GameEngine
import com.example.game.model.BannerEvent
import com.example.game.model.BattlePhase
import com.example.game.model.DefenseType
import com.example.game.model.GameCommand
import com.example.game.model.GameState
import com.example.game.model.MapConfig
import com.example.game.model.Point2D
import com.example.game.model.UltimateSkillType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil

/**
 * Lightweight, value-equal projection of selected tower stats so per-frame cooldown/muzzle updates
 * never force the defense action popup bar to recompose.
 */
data class SelectedDefenseHud(
    val slotId: Int,
    val type: DefenseType,
    val level: Int,
    val totalInvestedEnergy: Int
)

/**
 * Coarse HUD snapshot decoupled from 60fps entity movement.
 * Emits only when a visible HUD counter, energy tenth, banner, or phase actually changes,
 * cutting Compose recompositions during battle by ~90%.
 */
data class BattleHudSnapshot(
    val map: MapConfig,
    val phase: BattlePhase,
    val remainingSecInt: Int,
    val castleHp: Int,
    val maxCastleHp: Int,
    val castleHpPercent: Int,
    val calculatedStars: Int,
    val energyTenths: Int,
    val maxEnergy: Float,
    val doubleEnergyActive: Boolean,
    val ultimateChargeInt: Int,
    val waveNumber: Int,
    val totalKills: Int,
    val rescueUsed: Boolean,
    val placedDefenseCount: Int,
    val upgradedDefenseCount: Int,
    val ultimateUsedCount: Int,
    val hasAirdrops: Boolean,
    val bannerEvent: BannerEvent?,
    val selectedDefense: SelectedDefenseHud?
) {
    val energy: Float get() = energyTenths / 10f
}

private fun GameState.toHudSnapshot(selectedSlotId: Int?): BattleHudSnapshot {
    val sel = if (selectedSlotId != null) {
        defenses.firstOrNull { it.slotId == selectedSlotId }?.let {
            SelectedDefenseHud(
                slotId = it.slotId,
                type = it.type,
                level = it.level,
                totalInvestedEnergy = it.totalInvestedEnergy
            )
        }
    } else {
        null
    }
    return BattleHudSnapshot(
        map = map,
        phase = phase,
        remainingSecInt = ceil(remainingSec.toDouble()).toInt().coerceAtLeast(0),
        castleHp = castleHp,
        maxCastleHp = maxCastleHp,
        castleHpPercent = castleHpPercent,
        calculatedStars = calculatedStars,
        energyTenths = (energy * 10f).toInt(),
        maxEnergy = maxEnergy,
        doubleEnergyActive = doubleEnergyActive,
        ultimateChargeInt = ultimateCharge.toInt().coerceIn(0, 100),
        waveNumber = waveNumber,
        totalKills = totalKills,
        rescueUsed = rescueUsed,
        placedDefenseCount = placedDefenseCount,
        upgradedDefenseCount = upgradedDefenseCount,
        ultimateUsedCount = ultimateUsedCount,
        hasAirdrops = airdrops.isNotEmpty(),
        bannerEvent = bannerEvent,
        selectedDefense = sel
    )
}

data class BattleUiState(
    val hud: BattleHudSnapshot,
    val selectedCard: DefenseType = DefenseType.ARCHER,
    val selectedSlotId: Int? = null,
    val selectedUltimate: UltimateSkillType = UltimateSkillType.METEOR_SHOWER,
    val showOptionalTips: Boolean = true,
    val rewardsSubmitted: Boolean = false,
    val earnedGold: Int = 0,
    val earnedGems: Int = 0
)

class BattleViewModel(
    private val map: MapConfig,
    cardLevels: Map<DefenseType, Int>,
    initialShowTips: Boolean,
    heroLevel: Int = 1
) : ViewModel() {

    private val engine = GameEngine(map = map, cardLevels = cardLevels, heroLevel = heroLevel)

    // Hot 60fps simulation stream consumed exclusively inside BattleCanvas draw phase
    private val _frameState = MutableStateFlow(engine.state)
    val frameState: StateFlow<GameState> = _frameState.asStateFlow()

    // Coarse HUD & dialog state that only emits when visible HUD values change
    private val _uiState = MutableStateFlow(
        BattleUiState(
            hud = engine.state.toHudSnapshot(selectedSlotId = null),
            showOptionalTips = initialShowTips
        )
    )
    val uiState: StateFlow<BattleUiState> = _uiState.asStateFlow()

    private var loopJob: Job? = null

    init {
        startLoop()
    }

    private fun syncState(
        selectedSlotIdOverride: Int? = _uiState.value.selectedSlotId,
        clearSelectedSlot: Boolean = false,
        rewardsSubmittedOverride: Boolean? = null
    ) {
        val current = engine.state
        _frameState.value = current
        val nextSlotId = if (clearSelectedSlot) null else selectedSlotIdOverride
        val nextHud = current.toHudSnapshot(nextSlotId)
        val prev = _uiState.value
        val nextRewardsSubmitted = rewardsSubmittedOverride ?: prev.rewardsSubmitted
        if (nextHud != prev.hud || nextSlotId != prev.selectedSlotId || nextRewardsSubmitted != prev.rewardsSubmitted) {
            _uiState.value = prev.copy(
                hud = nextHud,
                selectedSlotId = nextSlotId,
                rewardsSubmitted = nextRewardsSubmitted
            )
        }
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                if (engine.state.phase != BattlePhase.RUNNING) {
                    delay(100L)
                    lastTimeNs = System.nanoTime()
                    continue
                }
                delay(16L) // ~60 FPS simulation tick
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastTimeNs = nowNs

                val prevPhase = engine.state.phase
                engine.tick(dt)
                val current = engine.state
                _frameState.value = current

                if (prevPhase == BattlePhase.RUNNING &&
                    (current.phase == BattlePhase.VICTORY || current.phase == BattlePhase.DEFEAT)
                ) {
                    val (gold, gems) = engine.calculateRewards()
                    _uiState.value = _uiState.value.copy(
                        hud = current.toHudSnapshot(selectedSlotId = null),
                        selectedSlotId = null,
                        earnedGold = gold,
                        earnedGems = gems
                    )
                } else {
                    val prev = _uiState.value
                    val nextHud = current.toHudSnapshot(prev.selectedSlotId)
                    if (nextHud != prev.hud) {
                        _uiState.value = prev.copy(hud = nextHud)
                    }
                }
            }
        }
    }

    fun selectCard(type: DefenseType) {
        val prev = _uiState.value
        val nextHud = engine.state.toHudSnapshot(selectedSlotId = null)
        _uiState.value = prev.copy(
            hud = nextHud,
            selectedCard = type,
            selectedSlotId = null
        )
    }

    fun toggleUltimateType() {
        val next = when (_uiState.value.selectedUltimate) {
            UltimateSkillType.METEOR_SHOWER -> UltimateSkillType.FREEZE_SCREEN
            UltimateSkillType.FREEZE_SCREEN -> UltimateSkillType.NUMIDIAN_CHARGE
            UltimateSkillType.NUMIDIAN_CHARGE -> UltimateSkillType.METEOR_SHOWER
        }
        _uiState.value = _uiState.value.copy(selectedUltimate = next)
    }

    fun setOptionalTipsVisible(visible: Boolean) {
        _uiState.value = _uiState.value.copy(showOptionalTips = visible)
    }

    fun togglePause(paused: Boolean) {
        engine.dispatch(GameCommand.TogglePause(paused))
        syncState()
    }

    fun dismissSlotSelection() {
        syncState(clearSelectedSlot = true)
    }

    fun onBattlefieldTap(normalizedPoint: Point2D) {
        val current = engine.state
        if (current.phase != BattlePhase.RUNNING) return

        // 1. Check tactical airdrop tap first
        val tappedCrate = current.airdrops.firstOrNull { crate ->
            crate.position.distanceTo(normalizedPoint) <= 0.085f
        }
        if (tappedCrate != null) {
            engine.dispatch(GameCommand.CollectAirdrop(tappedCrate.id))
            syncState()
            return
        }

        // 2. Check defense slot tap
        val tappedSlot = current.map.slots.minByOrNull { it.position.distanceTo(normalizedPoint) }
        if (tappedSlot != null && tappedSlot.position.distanceTo(normalizedPoint) <= 0.085f) {
            val existingDefense = current.defenses.firstOrNull { it.slotId == tappedSlot.id }
            if (existingDefense == null) {
                engine.dispatch(GameCommand.PlaceDefense(tappedSlot.id, _uiState.value.selectedCard))
                syncState(clearSelectedSlot = true)
            } else {
                val nextSelected = if (_uiState.value.selectedSlotId == tappedSlot.id) null else tappedSlot.id
                syncState(selectedSlotIdOverride = nextSelected)
            }
        } else {
            syncState(clearSelectedSlot = true)
        }
    }

    fun upgradeSelectedDefense() {
        val slotId = _uiState.value.selectedSlotId ?: return
        if (engine.dispatch(GameCommand.UpgradeDefense(slotId))) {
            syncState(clearSelectedSlot = true)
        }
    }

    fun sellSelectedDefense() {
        val slotId = _uiState.value.selectedSlotId ?: return
        if (engine.dispatch(GameCommand.SellDefense(slotId))) {
            syncState(clearSelectedSlot = true)
        }
    }

    fun triggerUltimate() {
        if (engine.dispatch(GameCommand.TriggerUltimate(_uiState.value.selectedUltimate))) {
            syncState()
        }
    }

    fun rescueCastleAfterGemSpend() {
        if (engine.dispatch(GameCommand.RescueCastle)) {
            syncState(rewardsSubmittedOverride = false)
        }
    }

    fun markRewardsSubmitted() {
        _uiState.value = _uiState.value.copy(rewardsSubmitted = true)
    }

    override fun onCleared() {
        super.onCleared()
        loopJob?.cancel()
    }
}
