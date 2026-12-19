package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.RewardedAdManager
import com.example.billing.VerifiedGemPurchase
import com.example.data.BattleRecord
import com.example.data.CastleSkinInfo
import com.example.data.ClanMemberEntry
import com.example.data.ClanSummary
import com.example.data.DailyMissionItem
import com.example.data.FriendEntry
import com.example.data.HeritageCodexEntry
import com.example.data.LeaderboardEntry
import com.example.data.PlayerProfile
import com.example.data.PlayerRepository
import com.example.data.PublicPlayerCard
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import kotlin.time.Duration.Companion.seconds

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class PlayerViewModel(
    private val repository: PlayerRepository,
    currentUserId: String,
    initialDisplayName: String?,
    legalConsentVersion: String = "",
    legalAcceptedAtMs: Long = 0L
) : ViewModel() {

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _inspectedFriend = MutableStateFlow<PublicPlayerCard?>(null)
    val inspectedFriend: StateFlow<PublicPlayerCard?> = _inspectedFriend.asStateFlow()

    private val _loadingFriendWall = MutableStateFlow(false)
    val loadingFriendWall: StateFlow<Boolean> = _loadingFriendWall.asStateFlow()

    private val _leaderboardState = MutableStateFlow<UiState<List<LeaderboardEntry>>>(UiState.Loading)
    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = _leaderboardState.asStateFlow()

    private val _clanMembersState = MutableStateFlow<List<ClanMemberEntry>>(emptyList())
    val clanMembersState: StateFlow<List<ClanMemberEntry>> = _clanMembersState.asStateFlow()
    private var clanMembersJob: Job? = null

    val clansState: StateFlow<List<ClanSummary>> = repository.globalCommunity.observeClans()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing clans", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _profileInitError = MutableStateFlow<String?>(null)

    val profileState: StateFlow<UiState<PlayerProfile>> = combine(
        repository.observeProfile(currentUserId),
        _profileInitError
    ) { profile, initErr ->
        when {
            profile != null -> UiState.Success(profile)
            initErr != null -> UiState.Error(initErr)
            else -> UiState.Loading
        }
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

    val friendsState: StateFlow<List<FriendEntry>> = repository.observeFriends(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing friends", error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureProfileExists(
                defaultName = initialDisplayName,
                legalConsentVersion = legalConsentVersion,
                legalAcceptedAtMs = legalAcceptedAtMs
            )
            result.onFailure { err ->
                val rawMsg = err.localizedMessage ?: "Cloud profile initialization failed."
                val msg = if (rawMsg.contains("offline", ignoreCase = true) || rawMsg.contains("UNAVAILABLE", ignoreCase = true)) {
                    "تعذر الاتصال بالخادم (الجهاز غير متصل بالإنترنت). يرجى التأكد من تشغيل الإنترنت وإعادة المحاولة."
                } else {
                    rawMsg
                }
                _feedbackMessage.value = msg
                _profileInitError.value = msg
            }
        }
        viewModelScope.launch {
            delay(12.seconds)
            if (profileState.value is UiState.Loading && _profileInitError.value == null) {
                val timeoutMsg = "تعذر الاتصال بخادم اللعبة. يرجى التحقق من اتصال الإنترنت وإعادة المحاولة."
                _feedbackMessage.value = timeoutMsg
                _profileInitError.value = timeoutMsg
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun postFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun dismissInspectedFriend() {
        _inspectedFriend.value = null
    }

    fun adsWatchedToday(profile: PlayerProfile): Int {
        val today = repository.todayKey()
        return if (profile.dailyResetDayKey == today) {
            profile.dailyAdsWatched.toInt().coerceIn(0, RewardedAdManager.MAX_DAILY_ADS)
        } else {
            0
        }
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

    fun updateFullProfile(
        profile: PlayerProfile,
        displayName: String,
        firstName: String,
        lastName: String,
        age: Long,
        gender: String,
        bio: String,
        avatarKey: String,
        customAvatarBase64: String,
        strings: AppStrings,
        countryCode: String = profile.countryCode
    ) {
        viewModelScope.launch {
            repository.updateFullProfile(
                profile = profile,
                displayName = displayName,
                firstName = firstName,
                lastName = lastName,
                age = age,
                gender = gender,
                bio = bio,
                avatarKey = avatarKey,
                customAvatarBase64 = customAvatarBase64,
                friendCount = friendsState.value.size,
                countryCode = countryCode
            )
                .onSuccess { _feedbackMessage.value = strings.msgProfileUpdated }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun togglePinnedAchievement(
        profile: PlayerProfile,
        achievementId: String,
        strings: AppStrings
    ) {
        viewModelScope.launch {
            repository.togglePinnedAchievement(
                profile = profile,
                achievementId = achievementId,
                friendCount = friendsState.value.size
            ).onSuccess { pinned ->
                _feedbackMessage.value = when (strings.language) {
                    AppLanguage.AR -> if (pinned) "تم تعليق الإنجاز على حائط صفحتك!" else "تمت إزالة الإنجاز من الحائط."
                    AppLanguage.FR -> if (pinned) "Succès épinglé sur votre mur !" else "Succès retiré du mur."
                    AppLanguage.ES -> if (pinned) "¡Logro fijado en tu muro!" else "Logro quitado del muro."
                    AppLanguage.EN -> if (pinned) "Achievement pinned to your Profile Wall!" else "Achievement unpinned from your wall."
                }
            }.onFailure { err ->
                val raw = err.localizedMessage.orEmpty()
                _feedbackMessage.value = if (raw.contains("Maximum 4")) {
                    when (strings.language) {
                        AppLanguage.AR -> "يمكنك تعليق 4 إنجازات كحد أقصى على الحائط."
                        AppLanguage.FR -> "Maximum 4 succès épinglés sur votre mur."
                        AppLanguage.ES -> "Máximo 4 logros fijados en tu muro."
                        AppLanguage.EN -> "You can pin up to 4 achievements on your wall."
                    }
                } else {
                    raw.ifBlank { strings.cloudErrorTitle }
                }
            }
        }
    }

    fun addFriendByTag(
        profile: PlayerProfile,
        rawTag: String,
        strings: AppStrings
    ) {
        viewModelScope.launch {
            repository.addFriendByTag(
                myProfile = profile,
                rawFriendTag = rawTag,
                currentFriendCount = friendsState.value.size
            ).onSuccess { card ->
                _feedbackMessage.value = when (strings.language) {
                    AppLanguage.AR -> "تمت إضافة ${card.displayName} (${card.playerTag}) إلى أصدقائك!"
                    AppLanguage.FR -> "${card.displayName} (${card.playerTag}) ajouté à vos amis !"
                    AppLanguage.ES -> "¡${card.displayName} (${card.playerTag}) añadido a tus amigos!"
                    AppLanguage.EN -> "Added ${card.displayName} (${card.playerTag}) to your friends!"
                }
            }.onFailure { err ->
                _feedbackMessage.value = when (err.message) {
                    "INVALID_TAG" -> when (strings.language) {
                        AppLanguage.AR -> "صيغة المعرّف غير صحيحة (مثال: DZ-A7K9M2)."
                        AppLanguage.FR -> "Format d'ID invalide (ex : DZ-A7K9M2)."
                        AppLanguage.ES -> "Formato de ID inválido (ej: DZ-A7K9M2)."
                        AppLanguage.EN -> "Invalid Player ID format (example: DZ-A7K9M2)."
                    }
                    "SELF_ADD" -> when (strings.language) {
                        AppLanguage.AR -> "لا يمكنك إضافة نفسك كصديق."
                        AppLanguage.FR -> "Vous ne pouvez pas vous ajouter vous-même."
                        AppLanguage.ES -> "No puedes añadirte a ti mismo."
                        AppLanguage.EN -> "You cannot add yourself as a friend."
                    }
                    "PLAYER_NOT_FOUND" -> when (strings.language) {
                        AppLanguage.AR -> "لم يُعثر على لاعب بهذا المعرّف."
                        AppLanguage.FR -> "Aucun joueur trouvé avec cet ID."
                        AppLanguage.ES -> "No se encontró ningún jugador con ese ID."
                        AppLanguage.EN -> "No player found with that Player ID."
                    }
                    else -> err.localizedMessage ?: strings.cloudErrorTitle
                }
            }
        }
    }

    fun removeFriend(friendTag: String, strings: AppStrings) {
        viewModelScope.launch {
            repository.removeFriend(friendTag)
                .onSuccess {
                    _feedbackMessage.value = when (strings.language) {
                        AppLanguage.AR -> "تمت إزالة الصديق ($friendTag)."
                        AppLanguage.FR -> "Ami retiré ($friendTag)."
                        AppLanguage.ES -> "Amigo eliminado ($friendTag)."
                        AppLanguage.EN -> "Friend removed ($friendTag)."
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun inspectFriendWall(friendTag: String, strings: AppStrings) {
        viewModelScope.launch {
            _loadingFriendWall.value = true
            repository.fetchPublicPlayerCard(friendTag)
                .onSuccess { card ->
                    if (card != null) {
                        _inspectedFriend.value = card
                    } else {
                        _feedbackMessage.value = when (strings.language) {
                            AppLanguage.AR -> "تعذر تحميل صفحة هذا اللاعب."
                            AppLanguage.FR -> "Impossible de charger le profil de ce joueur."
                            AppLanguage.ES -> "No se pudo cargar el perfil de este jugador."
                            AppLanguage.EN -> "Could not load this player's public wall."
                        }
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
            _loadingFriendWall.value = false
        }
    }

    fun deleteAccountData(playerTag: String, strings: AppStrings, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteOwnAccountData(playerTag)
                .onSuccess {
                    _feedbackMessage.value = when (strings.language) {
                        AppLanguage.AR -> "تم حذف بيانات حسابك السحابية بنجاح."
                        AppLanguage.FR -> "Vos données de compte ont été supprimées."
                        AppLanguage.ES -> "Tus datos de cuenta fueron eliminados."
                        AppLanguage.EN -> "Your cloud account data has been deleted."
                    }
                    onDeleted()
                }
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
        rewardGems: Int,
        waveReached: Int = 0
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
                rewardGems = rewardGems,
                waveReached = waveReached
            ).onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Cloud save error"
            }
        }
    }

    fun refreshLeaderboard(countryFilter: String? = null) {
        viewModelScope.launch {
            _leaderboardState.value = UiState.Loading
            repository.globalCommunity.fetchLeaderboard(countryFilter)
                .onSuccess { _leaderboardState.value = UiState.Success(it) }
                .onFailure { _leaderboardState.value = UiState.Error(it.localizedMessage ?: "Unable to load leaderboard.") }
        }
    }

    fun observeMembersOfClan(clanId: String) {
        clanMembersJob?.cancel()
        if (clanId.isBlank()) {
            _clanMembersState.value = emptyList()
            return
        }
        clanMembersJob = viewModelScope.launch {
            repository.globalCommunity.observeClanMembers(clanId).collect { members ->
                _clanMembersState.value = members
            }
        }
    }

    fun upgradeHero(profile: PlayerProfile, strings: AppStrings) {
        viewModelScope.launch {
            repository.upgradeHero(profile)
                .onSuccess { newLevel ->
                    _feedbackMessage.value = when (strings.language) {
                        AppLanguage.AR -> "⚔️ تم تطوير البطل يوغرطة إلى المستوى $newLevel!"
                        AppLanguage.FR -> "⚔️ Héros Jugurtha amélioré au niveau $newLevel !"
                        AppLanguage.ES -> "⚔️ ¡Héroe Jugurtha mejorado al nivel $newLevel!"
                        AppLanguage.EN -> "⚔️ Hero Jugurtha upgraded to Level $newLevel!"
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun claimCodexEntry(profile: PlayerProfile, entry: HeritageCodexEntry, strings: AppStrings) {
        viewModelScope.launch {
            repository.claimCodexEntry(profile, entry)
                .onSuccess { gems ->
                    _feedbackMessage.value = when (strings.language) {
                        AppLanguage.AR -> "🏛️ تم استلام +$gems جوهرة من موسوعة التراث!"
                        AppLanguage.FR -> "🏛️ +$gems gemmes récupérées du Codex du Patrimoine !"
                        AppLanguage.ES -> "🏛️ ¡+$gems gemas reclamadas del Códice del Patrimonio!"
                        AppLanguage.EN -> "🏛️ Claimed +$gems Gems from the Heritage Codex!"
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun createClan(
        profile: PlayerProfile,
        name: String,
        tag: String,
        motto: String,
        countryCode: String,
        strings: AppStrings
    ) {
        viewModelScope.launch {
            repository.globalCommunity.createClan(profile, name, tag, motto, countryCode)
                .onSuccess { clan ->
                    _feedbackMessage.value = when (strings.language) {
                        AppLanguage.AR -> "🛡️ تم إنشاء قبيلة [${clan.tag}] ${clan.name} بنجاح!"
                        AppLanguage.FR -> "🛡️ Clan [${clan.tag}] ${clan.name} créé !"
                        AppLanguage.ES -> "🛡️ ¡Clan [${clan.tag}] ${clan.name} creado!"
                        AppLanguage.EN -> "🛡️ Clan [${clan.tag}] ${clan.name} created!"
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = when (err.message) {
                        "INVALID_CLAN_NAME" -> when (strings.language) {
                            AppLanguage.AR -> "اسم القبيلة يجب أن يحتوي على 3 أحرف على الأقل."
                            AppLanguage.FR -> "Le nom du clan doit contenir au moins 3 caractères."
                            AppLanguage.ES -> "El nombre del clan debe tener al menos 3 caracteres."
                            AppLanguage.EN -> "Clan name must be at least 3 characters."
                        }
                        "INVALID_CLAN_TAG" -> when (strings.language) {
                            AppLanguage.AR -> "رمز القبيلة يجب أن يكون من 2 إلى 5 أحرف أو أرقام إنجليزية."
                            AppLanguage.FR -> "Le tag du clan doit contenir 2 à 5 lettres/chiffres."
                            AppLanguage.ES -> "La etiqueta del clan debe tener 2 a 5 letras o números."
                            AppLanguage.EN -> "Clan tag must be 2–5 letters/numbers."
                        }
                        else -> err.localizedMessage ?: strings.cloudErrorTitle
                    }
                }
        }
    }

    fun joinClan(profile: PlayerProfile, clan: ClanSummary, strings: AppStrings) {
        viewModelScope.launch {
            repository.globalCommunity.joinClan(profile, clan)
                .onSuccess {
                    _feedbackMessage.value = when (strings.language) {
                        AppLanguage.AR -> "🛡️ انضممت إلى قبيلة [${clan.tag}] ${clan.name}!"
                        AppLanguage.FR -> "🛡️ Vous avez rejoint [${clan.tag}] ${clan.name} !"
                        AppLanguage.ES -> "🛡️ ¡Te uniste a [${clan.tag}] ${clan.name}!"
                        AppLanguage.EN -> "🛡️ Joined clan [${clan.tag}] ${clan.name}!"
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun leaveClan(profile: PlayerProfile, strings: AppStrings) {
        viewModelScope.launch {
            repository.globalCommunity.leaveClan(profile)
                .onSuccess {
                    _feedbackMessage.value = when (strings.language) {
                        AppLanguage.AR -> "تمت مغادرة القبيلة."
                        AppLanguage.FR -> "Vous avez quitté le clan."
                        AppLanguage.ES -> "Has salido del clan."
                        AppLanguage.EN -> "You have left the clan."
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun spendGemsForRescue(profile: PlayerProfile, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.spendGemsForRescue(profile, 20L)
                .onSuccess { onSuccess() }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Insufficient gems" }
        }
    }

    fun claimRewardedAdGems(profile: PlayerProfile, gemsAmount: Long, strings: AppStrings) {
        viewModelScope.launch {
            repository.claimRewardedAdReward(
                profile = profile,
                rewardGems = gemsAmount,
                maxDailyAds = RewardedAdManager.MAX_DAILY_ADS,
                cooldownMs = RewardedAdManager.AD_COOLDOWN_MS
            ).onSuccess { awarded ->
                _feedbackMessage.value = when (strings.language) {
                    AppLanguage.AR -> "مبروك! حصلت على +$awarded جوهرة من مشاهدة الإعلان 💎"
                    AppLanguage.EN -> "Reward earned! +$awarded Gems added to your vault 💎"
                    AppLanguage.FR -> "Récompense reçue ! +$awarded gemmes ajoutées 💎"
                    AppLanguage.ES -> "¡Recompensa recibida! +$awarded gemas añadidas 💎"
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: strings.cloudErrorTitle
            }
        }
    }

    fun creditGooglePlayPurchase(
        profile: PlayerProfile,
        purchase: VerifiedGemPurchase,
        strings: AppStrings
    ) {
        viewModelScope.launch {
            repository.creditGooglePlayGemPurchase(profile, purchase)
                .onSuccess { addedGems ->
                    _feedbackMessage.value = when (strings.language) {
                        AppLanguage.AR -> "تم الشحن بنجاح! أُضيفت +$addedGems جوهرة إلى خزينتك 💎"
                        AppLanguage.EN -> "Recharge successful! +$addedGems Gems added to your vault 💎"
                        AppLanguage.FR -> "Recharge réussie ! +$addedGems gemmes ajoutées à votre coffre 💎"
                        AppLanguage.ES -> "¡Recarga exitosa! +$addedGems gemas añadidas a tu bóveda 💎"
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: strings.cloudErrorTitle
                }
        }
    }

    private companion object {
        const val TAG = "PlayerVM"
    }
}
