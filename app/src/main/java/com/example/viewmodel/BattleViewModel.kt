package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.engine.GameEngine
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

data class BattleUiState(
    val gameState: GameState,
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
    initialShowTips: Boolean
) : ViewModel() {

    private val engine = GameEngine(map = map, cardLevels = cardLevels)
    private val _uiState = MutableStateFlow(
        BattleUiState(
            gameState = engine.state,
            showOptionalTips = initialShowTips
        )
    )
    val uiState: StateFlow<BattleUiState> = _uiState.asStateFlow()

    private var loopJob: Job? = null

    init {
        startLoop()
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                delay(16L) // ~60 FPS simulation tick
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastTimeNs = nowNs

                val prevPhase = engine.state.phase
                engine.tick(dt)
                val current = engine.state
                if (prevPhase == BattlePhase.RUNNING &&
                    (current.phase == BattlePhase.VICTORY || current.phase == BattlePhase.DEFEAT)
                ) {
                    val (gold, gems) = engine.calculateRewards()
                    _uiState.value = _uiState.value.copy(
                        gameState = current,
                        selectedSlotId = null,
                        earnedGold = gold,
                        earnedGems = gems
                    )
                } else {
                    _uiState.value = _uiState.value.copy(gameState = current)
                }
            }
        }
    }

    fun selectCard(type: DefenseType) {
        _uiState.value = _uiState.value.copy(selectedCard = type, selectedSlotId = null)
    }

    fun toggleUltimateType() {
        val next = if (_uiState.value.selectedUltimate == UltimateSkillType.METEOR_SHOWER) {
            UltimateSkillType.FREEZE_SCREEN
        } else {
            UltimateSkillType.METEOR_SHOWER
        }
        _uiState.value = _uiState.value.copy(selectedUltimate = next)
    }

    fun setOptionalTipsVisible(visible: Boolean) {
        _uiState.value = _uiState.value.copy(showOptionalTips = visible)
    }

    fun togglePause(paused: Boolean) {
        engine.dispatch(GameCommand.TogglePause(paused))
        _uiState.value = _uiState.value.copy(gameState = engine.state)
    }

    fun dismissSlotSelection() {
        _uiState.value = _uiState.value.copy(selectedSlotId = null)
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
            _uiState.value = _uiState.value.copy(gameState = engine.state)
            return
        }

        // 2. Check defense slot tap
        val tappedSlot = current.map.slots.minByOrNull { it.position.distanceTo(normalizedPoint) }
        if (tappedSlot != null && tappedSlot.position.distanceTo(normalizedPoint) <= 0.085f) {
            val existingDefense = current.defenses.firstOrNull { it.slotId == tappedSlot.id }
            if (existingDefense == null) {
                // Place selected defense directly!
                engine.dispatch(GameCommand.PlaceDefense(tappedSlot.id, _uiState.value.selectedCard))
                _uiState.value = _uiState.value.copy(
                    gameState = engine.state,
                    selectedSlotId = null
                )
            } else {
                // Open upgrade / sell action bar for this defense
                val nextSelected = if (_uiState.value.selectedSlotId == tappedSlot.id) null else tappedSlot.id
                _uiState.value = _uiState.value.copy(selectedSlotId = nextSelected)
            }
        } else {
            _uiState.value = _uiState.value.copy(selectedSlotId = null)
        }
    }

    fun upgradeSelectedDefense() {
        val slotId = _uiState.value.selectedSlotId ?: return
        if (engine.dispatch(GameCommand.UpgradeDefense(slotId))) {
            _uiState.value = _uiState.value.copy(
                gameState = engine.state,
                selectedSlotId = null
            )
        }
    }

    fun sellSelectedDefense() {
        val slotId = _uiState.value.selectedSlotId ?: return
        if (engine.dispatch(GameCommand.SellDefense(slotId))) {
            _uiState.value = _uiState.value.copy(
                gameState = engine.state,
                selectedSlotId = null
            )
        }
    }

    fun triggerUltimate() {
        if (engine.dispatch(GameCommand.TriggerUltimate(_uiState.value.selectedUltimate))) {
            _uiState.value = _uiState.value.copy(gameState = engine.state)
        }
    }

    fun rescueCastleAfterGemSpend() {
        if (engine.dispatch(GameCommand.RescueCastle)) {
            _uiState.value = _uiState.value.copy(
                gameState = engine.state,
                rewardsSubmitted = false
            )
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
