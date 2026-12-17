package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BattleRecord
import com.example.data.CastleSkinInfo
import com.example.data.DailyMissionItem
import com.example.data.PlayerProfile
import com.example.data.PlayerRepository
import com.example.i18n.AppStrings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class PlayerViewModel(
    private val repository: PlayerRepository,
    private val currentUserId: String,
    initialDisplayName: String?
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val profileState: StateFlow<UiState<PlayerProfile>> = repository.observeProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val recentBattlesState: StateFlow<UiState<List<BattleRecord>>> = repository.observeRecentBattles(currentUserId)
        .map<List<BattleRecord>, UiState<List<BattleRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing battles", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load battle history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureProfileExists(initialDisplayName)
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Cloud profile initialization failed."
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun buildDailyMissions(profile: PlayerProfile, strings: AppStrings): List<DailyMissionItem> {
        val today = repository.todayKey()
        val isSameDay = profile.dailyResetDayKey == today
        val kills = if (isSameDay) profile.dailyKills.toInt() else 0
        val wins = if (isSameDay) profile.dailyWins.toInt() else 0
        val upgrades = if (isSameDay) profile.dailyUpgrades.toInt() else 0
        val claimed = if (isSameDay) profile.claimedMissionIds.toSet() else emptySet()

        return listOf(
            DailyMissionItem(
                id = "daily_kills_15",
                titleAr = strings.mission1Title,
                descriptionAr = strings.mission1Desc,
                current = kills.coerceAtMost(15),
                target = 15,
                rewardGold = 110,
                rewardGems = 12,
                claimed = "daily_kills_15" in claimed
            ),
            DailyMissionItem(
                id = "daily_wins_1",
                titleAr = strings.mission2Title,
                descriptionAr = strings.mission2Desc,
                current = wins.coerceAtMost(1),
                target = 1,
                rewardGold = 140,
                rewardGems = 15,
                claimed = "daily_wins_1" in claimed
            ),
            DailyMissionItem(
                id = "daily_upgrades_1",
                titleAr = strings.mission3Title,
                descriptionAr = strings.mission3Desc,
                current = upgrades.coerceAtMost(1),
                target = 1,
                rewardGold = 100,
                rewardGems = 10,
                claimed = "daily_upgrades_1" in claimed
            ),
            DailyMissionItem(
                id = "daily_kills_40",
                titleAr = strings.mission4Title,
                descriptionAr = strings.mission4Desc,
                current = kills.coerceAtMost(40),
                target = 40,
                rewardGold = 200,
                rewardGems = 25,
                claimed = "daily_kills_40" in claimed
            )
        )
    }

    fun canClaimDailyLogin(profile: PlayerProfile): Boolean =
        profile.lastDailyClaimDayKey != repository.todayKey()

    fun remainingFreeChestSeconds(profile: PlayerProfile): Long {
        val sixHoursMs = 6L * 60L * 60L * 1000L
        val elapsed = System.currentTimeMillis() - profile.freeChestLastClaimMs
        return ((sixHoursMs - elapsed) / 1000L).coerceAtLeast(0L)
    }

    fun setTutorialCompleted(completed: Boolean) {
        viewModelScope.launch {
            repository.setTutorialCompleted(completed).onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Error"
            }
        }
    }

    fun updateProfileIdentity(
        profile: PlayerProfile,
        name: String,
        avatarKey: String,
        strings: AppStrings
    ) {
        viewModelScope.launch {
            repository.updateProfileIdentity(profile, name, avatarKey)
                .onSuccess { _feedbackMessage.value = strings.msgProfileUpdated }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun upgradeDefenseCard(profile: PlayerProfile, defenseKey: String, strings: AppStrings) {
        viewModelScope.launch {
            repository.upgradeDefenseCard(profile, defenseKey)
                .onSuccess { _feedbackMessage.value = strings.msgCardUpgraded }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun buyOrEquipSkin(profile: PlayerProfile, skin: CastleSkinInfo, strings: AppStrings) {
        viewModelScope.launch {
            repository.buyOrEquipSkin(profile, skin)
                .onSuccess { _feedbackMessage.value = strings.msgSkinEquipped(strings.skinName(skin.id)) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun claimDailyLogin(profile: PlayerProfile, strings: AppStrings) {
        viewModelScope.launch {
            repository.claimDailyLoginReward(profile)
                .onSuccess { (gold, gems) ->
                    _feedbackMessage.value = strings.msgDailyReward(gold, gems)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun claimFreeChest(profile: PlayerProfile, strings: AppStrings) {
        viewModelScope.launch {
            repository.claimFreeChest(profile)
                .onSuccess { (gold, gems) ->
                    _feedbackMessage.value = strings.msgFreeChest(gold, gems)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun openRareChest(profile: PlayerProfile, strings: AppStrings) {
        viewModelScope.launch {
            repository.openRareChest(profile)
                .onSuccess { (gold, gems) ->
                    _feedbackMessage.value = strings.msgRareChest(gold, gems)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun claimMission(profile: PlayerProfile, mission: DailyMissionItem, strings: AppStrings) {
        viewModelScope.launch {
            repository.claimDailyMission(profile, mission)
                .onSuccess {
                    _feedbackMessage.value = strings.msgMissionClaimed(mission.titleAr)
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun recordBattleResult(
        profile: PlayerProfile,
        mapId: String,
        won: Boolean,
        stars: Int,
        kills: Int,
        castleHpPercent: Int,
        rewardGold: Int,
        rewardGems: Int
    ) {
        viewModelScope.launch {
            repository.recordBattleResult(
                profile = profile,
                mapId = mapId,
                won = won,
                stars = stars,
                kills = kills,
                castleHpPercent = castleHpPercent,
                rewardGold = rewardGold,
                rewardGems = rewardGems
            ).onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Cloud save error"
            }
        }
    }

    fun spendGemsForRescue(profile: PlayerProfile, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.spendGemsForRescue(profile, 20L)
                .onSuccess { onSuccess() }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Insufficient gems" }
        }
    }

    private companion object {
        const val TAG = "PlayerVM"
    }
}
