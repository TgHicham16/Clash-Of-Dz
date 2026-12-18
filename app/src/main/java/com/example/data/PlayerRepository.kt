package com.example.data

import android.content.Context
import com.example.R
import com.example.billing.VerifiedGemPurchase
import com.example.security.MaskedWallet
import com.example.security.SecureVault
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun getFirestoreInstance(context: Context): FirebaseFirestore {
    val databaseId = context.applicationContext.getString(R.string.firestore_database_id).trim()
    return if (databaseId.isEmpty() || databaseId == "(default)") {
        FirebaseFirestore.getInstance()
    } else {
        try {
            FirebaseFirestore.getInstance(databaseId)
        } catch (_: Exception) {
            FirebaseFirestore.getInstance()
        }
    }
}

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    val globalCommunity: GlobalCommunityRepository = GlobalCommunityRepository(db, auth)

    constructor(context: Context) : this(
        getFirestoreInstance(context)
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Sign in with Google required." }
        return uid
    }

    fun todayKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = TimeZone.getDefault()
        return fmt.format(Date())
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentBattles(userId: String): Flow<List<BattleRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/battles"
        emitAll(
            db.collection("users").document(userId).collection("battles")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(15)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BattleRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFriends(userId: String): Flow<List<FriendEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/friends"
        emitAll(
            db.collection("users").document(userId).collection("friends")
                .orderBy("addedAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FriendEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(
        defaultName: String?,
        legalConsentVersion: String = "",
        legalAcceptedAtMs: Long = 0L
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userEmail = (auth.currentUser?.email ?: "").trim().lowercase().take(120)
            val playerTag = generateDeterministicPlayerTag(uid)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val existing: DocumentSnapshot? = try {
                docRef.get().await()
            } catch (e: Exception) {
                val isOffline = e.message?.contains("offline", ignoreCase = true) == true ||
                    (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE)
                if (isOffline) {
                    runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
                } else {
                    throw e
                }
            }

            if (existing != null && existing.exists()) {
                val existingStatus = existing.getString("accountStatus").orEmpty()
                if (existingStatus != "banned") {
                    val patch = mutableMapOf<String, Any>()
                    if (existing.getString("email").orEmpty().isBlank() && userEmail.isNotBlank()) {
                        patch["email"] = userEmail
                    }
                    if (existing.getString("playerTag").orEmpty().isBlank()) {
                        patch["playerTag"] = playerTag
                    }
                    if (legalConsentVersion.isNotBlank() && existing.getString("legalConsentVersion").orEmpty() != legalConsentVersion) {
                        patch["legalConsentVersion"] = legalConsentVersion.take(20)
                        patch["legalAcceptedAtMs"] = legalAcceptedAtMs.coerceAtLeast(1L)
                    }
                    if (patch.isNotEmpty()) {
                        patch["updatedAt"] = FieldValue.serverTimestamp()
                        try {
                            docRef.update(patch).await()
                        } catch (e: Exception) {
                            val isOffline = e.message?.contains("offline", ignoreCase = true) == true ||
                                (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE)
                            if (isOffline) {
                                docRef.update(patch)
                            } else {
                                throw e
                            }
                        }
                    }
                    val currentObj = existing.toObject(PlayerProfile::class.java)
                    if (currentObj != null) {
                        syncPublicProfileBestEffort(
                            currentObj.copy(
                                userId = uid,
                                playerTag = currentObj.playerTag.ifBlank { playerTag }
                            ),
                            0
                        )
                    }
                }
            } else {
                val safeName = (defaultName?.trim()?.takeIf { it.isNotEmpty() } ?: "Commander DZ")
                    .take(30)
                val detectedCountry = WorldCountries.detectFromDeviceLocale()
                val today = todayKey()
                val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                    userId = uid,
                    displayName = safeName,
                    gold = 250L,
                    gems = 120L,
                    totalStars = 0L,
                    archerLvl = 1L,
                    cannonLvl = 1L,
                    frostLvl = 1L,
                    lightningLvl = 1L,
                    equippedSkin = "classic",
                    countryCode = detectedCountry,
                    heroLevel = 1L,
                    bestEndlessWave = 0L
                )
                val payload = mapOf(
                    "userId" to uid,
                    "email" to userEmail,
                    "playerTag" to playerTag,
                    "displayName" to safeName,
                    "firstName" to "",
                    "lastName" to "",
                    "age" to 0L,
                    "gender" to "unspecified",
                    "bio" to "",
                    "avatarKey" to "commander",
                    "customAvatarBase64" to "",
                    "countryCode" to detectedCountry,
                    "heroLevel" to 1L,
                    "bestEndlessWave" to 0L,
                    "claimedCodexIds" to emptyList<String>(),
                    "clanId" to "",
                    "clanName" to "",
                    "pinnedAchievementIds" to emptyList<String>(),
                    "legalConsentVersion" to legalConsentVersion.take(20),
                    "legalAcceptedAtMs" to legalAcceptedAtMs.coerceAtLeast(0L),
                    "gems" to 120L,
                    "gold" to 250L,
                    "xp" to 0L,
                    "level" to 1L,
                    "totalWins" to 0L,
                    "totalKills" to 0L,
                    "totalStars" to 0L,
                    "casbahStars" to 0L,
                    "constantineStars" to 0L,
                    "timgadStars" to 0L,
                    "tassiliStars" to 0L,
                    "djurdjuraStars" to 0L,
                    "archerCardLevel" to 1L,
                    "cannonCardLevel" to 1L,
                    "frostCardLevel" to 1L,
                    "lightningCardLevel" to 1L,
                    "equippedSkin" to "classic",
                    "ownedSkins" to listOf("classic"),
                    "tutorialCompleted" to false,
                    "dailyStreakDay" to 0L,
                    "lastDailyClaimDayKey" to "",
                    "freeChestLastClaimMs" to 0L,
                    "dailyKills" to 0L,
                    "dailyWins" to 0L,
                    "dailyUpgrades" to 0L,
                    "dailyResetDayKey" to today,
                    "claimedMissionIds" to emptyList<String>(),
                    "dailyAdsWatched" to 0L,
                    "lastRewardedAdAtMs" to 0L,
                    "lastPurchaseOrderId" to "",
                    "totalPurchasedGems" to 0L,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "accountStatus" to "active",
                    "banReason" to "",
                    "riskScore" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                try {
                    docRef.set(payload).await()
                } catch (e: Exception) {
                    val isOffline = e.message?.contains("offline", ignoreCase = true) == true ||
                        (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE)
                    if (isOffline) {
                        docRef.set(payload)
                    } else {
                        throw e
                    }
                }
                val createdProfile = PlayerProfile(
                    id = uid,
                    userId = uid,
                    email = userEmail,
                    playerTag = playerTag,
                    displayName = safeName,
                    countryCode = detectedCountry
                )
                syncPublicProfileBestEffort(createdProfile, 0)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncPublicProfileBestEffort(profile: PlayerProfile, friendCount: Int) {
        val uid = auth.currentUser?.uid ?: return
        val tag = profile.playerTag.ifBlank { generateDeterministicPlayerTag(uid) }
        val unlocked = unlockedAchievementIdsFor(profile, friendCount).take(16)
        val pinned = profile.pinnedAchievementIds.filter { it in unlocked }.take(4)
        val safeAge = if (profile.age in 10L..99L) profile.age else 0L
        val safeGender = if (profile.gender in setOf("unspecified", "male", "female")) profile.gender else "unspecified"
        val safeCountry = WorldCountries.byCode(profile.countryCode).code
        val publicPayload = mapOf(
            "userId" to uid,
            "playerTag" to tag,
            "displayName" to profile.displayName.trim().ifEmpty { "Commander DZ" }.take(30),
            "firstName" to profile.firstName.trim().take(30),
            "lastName" to profile.lastName.trim().take(30),
            "age" to safeAge,
            "gender" to safeGender,
            "bio" to profile.bio.trim().take(80),
            "avatarKey" to profile.avatarKey.trim().ifEmpty { "commander" }.take(32),
            "customAvatarBase64" to profile.customAvatarBase64.take(45000),
            "countryCode" to safeCountry,
            "heroLevel" to profile.heroLevel.coerceIn(1L, 5L),
            "bestEndlessWave" to profile.bestEndlessWave.coerceIn(0L, 100L),
            "clanName" to profile.clanName.trim().take(30),
            "level" to profile.level.coerceIn(1L, 100L),
            "totalWins" to profile.totalWins.coerceIn(0L, 1_000_000L),
            "totalKills" to profile.totalKills.coerceIn(0L, 10_000_000L),
            "totalStars" to profile.totalStars.coerceIn(0L, 15L),
            "unlockedAchievements" to unlocked,
            "pinnedAchievements" to pinned,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        runCatching {
            db.collection("public_profiles").document(tag).set(publicPayload).await()
        }
        globalCommunity.syncLeaderboardEntryBestEffort(profile.copy(countryCode = safeCountry))
    }

    suspend fun updateProfileIdentity(
        profile: PlayerProfile,
        displayName: String,
        avatarKey: String
    ): Result<Unit> = updateFullProfile(
        profile = profile,
        displayName = displayName,
        firstName = profile.firstName,
        lastName = profile.lastName,
        age = profile.age,
        gender = profile.gender,
        bio = profile.bio,
        avatarKey = avatarKey,
        customAvatarBase64 = profile.customAvatarBase64,
        friendCount = 0
    )

    suspend fun updateFullProfile(
        profile: PlayerProfile,
        displayName: String,
        firstName: String,
        lastName: String,
        age: Long,
        gender: String,
        bio: String,
        avatarKey: String,
        customAvatarBase64: String,
        friendCount: Int,
        countryCode: String = profile.countryCode
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(30)
            require(cleanName.isNotEmpty()) { "Invalid name." }
            val cleanFirst = firstName.trim().take(30)
            val cleanLast = lastName.trim().take(30)
            val safeAge = if (age in 10L..99L) age else 0L
            val safeGender = if (gender in setOf("unspecified", "male", "female")) gender else "unspecified"
            val cleanBio = bio.trim().take(80)
            val safeAvatar = avatarKey.trim().take(32).ifEmpty { "commander" }
            val safePhoto = customAvatarBase64.take(45000)
            val safeCountry = WorldCountries.byCode(countryCode).code
            val tag = profile.playerTag.ifBlank { generateDeterministicPlayerTag(uid) }

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = cleanName,
                gold = profile.gold,
                gems = profile.gems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin,
                countryCode = safeCountry,
                heroLevel = profile.heroLevel,
                bestEndlessWave = profile.bestEndlessWave,
                clanId = profile.clanId
            )
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "playerTag" to tag,
                    "displayName" to cleanName,
                    "firstName" to cleanFirst,
                    "lastName" to cleanLast,
                    "age" to safeAge,
                    "gender" to safeGender,
                    "bio" to cleanBio,
                    "avatarKey" to safeAvatar,
                    "customAvatarBase64" to safePhoto,
                    "countryCode" to safeCountry,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncPublicProfileBestEffort(
                profile.copy(
                    playerTag = tag,
                    displayName = cleanName,
                    firstName = cleanFirst,
                    lastName = cleanLast,
                    age = safeAge,
                    gender = safeGender,
                    bio = cleanBio,
                    avatarKey = safeAvatar,
                    customAvatarBase64 = safePhoto,
                    countryCode = safeCountry
                ),
                friendCount
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePinnedAchievement(
        profile: PlayerProfile,
        achievementId: String,
        friendCount: Int
    ): Result<Boolean> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val unlocked = unlockedAchievementIdsFor(profile, friendCount)
            require(achievementId in unlocked) { "Achievement not yet unlocked." }

            val currentPinned = profile.pinnedAchievementIds.filter { it in unlocked }.toMutableList()
            val nowPinned: Boolean
            if (achievementId in currentPinned) {
                currentPinned.remove(achievementId)
                nowPinned = false
            } else {
                require(currentPinned.size < 4) { "Maximum 4 achievements can be pinned on your wall." }
                currentPinned.add(achievementId)
                nowPinned = true
            }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinnedAchievementIds" to currentPinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncPublicProfileBestEffort(profile.copy(pinnedAchievementIds = currentPinned), friendCount)
            Result.success(nowPinned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addFriendByTag(
        myProfile: PlayerProfile,
        rawFriendTag: String,
        currentFriendCount: Int
    ): Result<PublicPlayerCard> {
        var docPath = "public_profiles"
        return try {
            val uid = requireUserId()
            val cleaned = rawFriendTag.trim().uppercase(Locale.US).let { raw ->
                if (raw.startsWith("DZ-")) raw else if (raw.length == 6) "DZ-$raw" else raw
            }
            require(Regex("^DZ-[A-Z0-9]{6}$").matches(cleaned)) { "INVALID_TAG" }
            val myTag = myProfile.resolvedPlayerTag
            require(cleaned != myTag) { "SELF_ADD" }

            val targetRef = db.collection("public_profiles").document(cleaned)
            docPath = targetRef.path
            val snap = targetRef.get().await()
            val card = snap.toObject(
                PublicPlayerCard::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: throw IllegalStateException("PLAYER_NOT_FOUND")
            require(card.userId.isNotBlank() && card.userId != uid) { "SELF_ADD" }

            val friendRef = db.collection("users").document(uid)
                .collection("friends").document(cleaned)
            docPath = friendRef.path
            friendRef.set(
                mapOf(
                    "userId" to uid,
                    "friendTag" to cleaned,
                    "friendUserId" to card.userId,
                    "friendDisplayName" to card.displayName.ifBlank { cleaned }.take(30),
                    "friendAvatarKey" to card.avatarKey.ifBlank { "commander" }.take(32),
                    "addedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncPublicProfileBestEffort(myProfile, currentFriendCount + 1)
            Result.success(card)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(friendTag: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/friends/$friendTag"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("friends").document(friendTag)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchPublicPlayerCard(playerTag: String): Result<PublicPlayerCard?> {
        val docPath = "public_profiles/$playerTag"
        return try {
            requireUserId()
            val snap = db.collection("public_profiles").document(playerTag).get().await()
            val card = if (snap.exists()) {
                snap.toObject(
                    PublicPlayerCard::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(card)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnAccountData(playerTag: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            if (Regex("^DZ-[A-Z0-9]{6}$").matches(playerTag)) {
                runCatching {
                    db.collection("public_profiles").document(playerTag).delete().await()
                }
            }
            runCatching {
                db.collection("leaderboard").document(uid).delete().await()
            }
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setTutorialCompleted(completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "tutorialCompleted" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordBattleResult(
        profile: PlayerProfile,
        mapId: String,
        won: Boolean,
        stars: Int,
        kills: Int,
        castleHpPercent: Int,
        rewardGold: Int,
        rewardGems: Int,
        waveReached: Int = 0
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }

            val isEndless = mapId == "endless"
            val safeStars = if (isEndless) 0 else stars.coerceIn(0, 3)
            val safeKills = kills.coerceIn(0, 200)
            val safeHp = castleHpPercent.coerceIn(0, 100)
            val safeGold = rewardGold.coerceIn(0, 500)
            val safeGems = rewardGems.coerceIn(0, 60)
            val safeWave = waveReached.coerceIn(0, 100)
            val today = todayKey()
            val resetDaily = profile.dailyResetDayKey != today

            val newCasbah = if (mapId == "casbah") maxOf(profile.casbahStars, safeStars.toLong()) else profile.casbahStars
            val newConstantine = if (mapId == "constantine") maxOf(profile.constantineStars, safeStars.toLong()) else profile.constantineStars
            val newTimgad = if (mapId == "timgad") maxOf(profile.timgadStars, safeStars.toLong()) else profile.timgadStars
            val newTassili = if (mapId == "tassili") maxOf(profile.tassiliStars, safeStars.toLong()) else profile.tassiliStars
            val newDjurdjura = if (mapId == "djurdjura") maxOf(profile.djurdjuraStars, safeStars.toLong()) else profile.djurdjuraStars
            val newTotalStars = (newCasbah + newConstantine + newTimgad + newTassili + newDjurdjura).coerceIn(0L, 15L)
            val newBestEndless = if (isEndless) {
                maxOf(profile.bestEndlessWave, safeWave.toLong()).coerceIn(0L, 100L)
            } else {
                profile.bestEndlessWave
            }

            val xpGain = ((if (won) 60L + safeStars * 25L else if (isEndless) safeWave * 15L else 20L) + safeKills).coerceAtMost(400L)
            val newXp = (profile.xp + xpGain).coerceAtMost(10_000_000L)
            val newLevel = (1L + newXp / 200L).coerceIn(1L, 100L)
            val newGold = (wallet.gold + safeGold).coerceAtMost(10_000_000L)
            val newGems = (wallet.gems + safeGems).coerceAtMost(1_000_000L)

            val newDailyKills = ((if (resetDaily) 0L else profile.dailyKills) + safeKills).coerceAtMost(100_000L)
            val newDailyWins = ((if (resetDaily) 0L else profile.dailyWins) + if (won) 1L else 0L).coerceAtMost(1000L)
            val newClaimed = if (resetDaily) emptyList() else profile.claimedMissionIds.take(10)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = newGold,
                gems = newGems,
                totalStars = newTotalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin,
                countryCode = profile.countryCode,
                heroLevel = profile.heroLevel,
                bestEndlessWave = newBestEndless,
                clanId = profile.clanId
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "gems" to newGems,
                    "gold" to newGold,
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalWins" to (profile.totalWins + if (won) 1L else 0L).coerceAtMost(1_000_000L),
                    "totalKills" to (profile.totalKills + safeKills).coerceAtMost(10_000_000L),
                    "totalStars" to newTotalStars,
                    "bestEndlessWave" to newBestEndless,
                    "casbahStars" to newCasbah,
                    "constantineStars" to newConstantine,
                    "timgadStars" to newTimgad,
                    "tassiliStars" to newTassili,
                    "djurdjuraStars" to newDjurdjura,
                    "dailyKills" to newDailyKills,
                    "dailyWins" to newDailyWins,
                    "dailyResetDayKey" to today,
                    "claimedMissionIds" to newClaimed,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val battleRef = userRef.collection("battles").document()
            docPath = battleRef.path
            battleRef.set(
                mapOf(
                    "userId" to uid,
                    "mapId" to mapId,
                    "won" to won,
                    "stars" to safeStars.toLong(),
                    "kills" to safeKills.toLong(),
                    "castleHpPercent" to safeHp.toLong(),
                    "rewardGold" to safeGold.toLong(),
                    "rewardGems" to safeGems.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncPublicProfileBestEffort(
                profile.copy(
                    xp = newXp,
                    level = newLevel,
                    totalWins = (profile.totalWins + if (won) 1L else 0L).coerceAtMost(1_000_000L),
                    totalKills = (profile.totalKills + safeKills).coerceAtMost(10_000_000L),
                    totalStars = newTotalStars,
                    bestEndlessWave = newBestEndless,
                    casbahStars = newCasbah,
                    constantineStars = newConstantine,
                    timgadStars = newTimgad,
                    tassiliStars = newTassili,
                    djurdjuraStars = newDjurdjura
                ),
                0
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upgradeHero(profile: PlayerProfile): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            val currentLevel = profile.heroLevel.toInt().coerceIn(1, NumidianHeroConfig.MAX_LEVEL)
            require(currentLevel < NumidianHeroConfig.MAX_LEVEL) { "Hero already at max level." }
            val goldCost = NumidianHeroConfig.upgradeGoldCost(currentLevel).toLong()
            require(wallet.gold >= goldCost) { "Not enough gold." }

            val newGold = (wallet.gold - goldCost).coerceAtLeast(0L)
            val nextLevel = (currentLevel + 1).toLong()
            val today = todayKey()
            val resetDaily = profile.dailyResetDayKey != today
            val newDailyUpgrades = ((if (resetDaily) 0L else profile.dailyUpgrades) + 1L).coerceAtMost(1000L)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = newGold,
                gems = wallet.gems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin,
                countryCode = profile.countryCode,
                heroLevel = nextLevel,
                bestEndlessWave = profile.bestEndlessWave,
                clanId = profile.clanId
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val updates = mutableMapOf<String, Any>(
                "gold" to newGold,
                "heroLevel" to nextLevel,
                "dailyUpgrades" to newDailyUpgrades,
                "dailyResetDayKey" to today,
                "encryptedVault" to encryptedVault,
                "vaultSeal" to vaultSeal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resetDaily) {
                updates["claimedMissionIds"] = emptyList<String>()
            }
            userRef.update(updates).await()
            syncPublicProfileBestEffort(profile.copy(gold = newGold, heroLevel = nextLevel), 0)
            Result.success(nextLevel.toInt())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimCodexEntry(profile: PlayerProfile, entry: HeritageCodexEntry): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            require(profile.totalStars >= entry.unlockStarsRequired.toLong()) { "CODEX_LOCKED" }
            require(entry.id !in profile.claimedCodexIds) { "CODEX_ALREADY_CLAIMED" }

            val rewardGems = entry.rewardGems.coerceIn(1, 20)
            val newGems = (wallet.gems + rewardGems).coerceAtMost(1_000_000L)
            val updatedCodex = (profile.claimedCodexIds + entry.id).distinct().take(10)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = wallet.gold,
                gems = newGems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin,
                countryCode = profile.countryCode,
                heroLevel = profile.heroLevel,
                bestEndlessWave = profile.bestEndlessWave,
                clanId = profile.clanId
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "gems" to newGems,
                    "claimedCodexIds" to updatedCodex,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(rewardGems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun spendGemsForRescue(profile: PlayerProfile, cost: Long = 20L): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            require(wallet.gems >= cost) { "Not enough gems." }

            val newGems = (wallet.gems - cost).coerceAtLeast(0L)
            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = wallet.gold,
                gems = newGems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin
            )
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "gems" to newGems,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upgradeDefenseCard(profile: PlayerProfile, defenseKey: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            val currentLvl = profile.cardLevelFor(defenseKey)
            require(currentLvl < 5) { "Card already at max level." }
            val goldCost = currentLvl * 120L
            require(wallet.gold >= goldCost) { "Not enough gold." }

            val newGold = (wallet.gold - goldCost).coerceAtLeast(0L)
            val nextLvl = (currentLvl + 1).toLong()
            val fieldName = when (defenseKey) {
                "archer" -> "archerCardLevel"
                "cannon" -> "cannonCardLevel"
                "frost" -> "frostCardLevel"
                "lightning" -> "lightningCardLevel"
                else -> throw IllegalArgumentException("Unknown defense key.")
            }

            val today = todayKey()
            val resetDaily = profile.dailyResetDayKey != today
            val newDailyUpgrades = ((if (resetDaily) 0L else profile.dailyUpgrades) + 1L).coerceAtMost(1000L)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = newGold,
                gems = wallet.gems,
                totalStars = profile.totalStars,
                archerLvl = if (defenseKey == "archer") nextLvl else profile.archerCardLevel,
                cannonLvl = if (defenseKey == "cannon") nextLvl else profile.cannonCardLevel,
                frostLvl = if (defenseKey == "frost") nextLvl else profile.frostCardLevel,
                lightningLvl = if (defenseKey == "lightning") nextLvl else profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val updates = mutableMapOf<String, Any>(
                "gold" to newGold,
                fieldName to nextLvl,
                "dailyUpgrades" to newDailyUpgrades,
                "dailyResetDayKey" to today,
                "encryptedVault" to encryptedVault,
                "vaultSeal" to vaultSeal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resetDaily) {
                updates["claimedMissionIds"] = emptyList<String>()
            }
            userRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun buyOrEquipSkin(profile: PlayerProfile, skin: CastleSkinInfo): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val alreadyOwned = profile.ownedSkins.contains(skin.id)
            if (alreadyOwned) {
                val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                    userId = uid,
                    displayName = profile.displayName,
                    gold = wallet.gold,
                    gems = wallet.gems,
                    totalStars = profile.totalStars,
                    archerLvl = profile.archerCardLevel,
                    cannonLvl = profile.cannonCardLevel,
                    frostLvl = profile.frostCardLevel,
                    lightningLvl = profile.lightningCardLevel,
                    equippedSkin = skin.id
                )
                userRef.update(
                    mapOf(
                        "equippedSkin" to skin.id,
                        "encryptedVault" to encryptedVault,
                        "vaultSeal" to vaultSeal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                require(wallet.gems >= skin.gemPrice) { "Not enough gems." }
                val newGems = (wallet.gems - skin.gemPrice).coerceAtLeast(0L)
                val updatedSkins = (profile.ownedSkins + skin.id).distinct().take(10)
                val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                    userId = uid,
                    displayName = profile.displayName,
                    gold = wallet.gold,
                    gems = newGems,
                    totalStars = profile.totalStars,
                    archerLvl = profile.archerCardLevel,
                    cannonLvl = profile.cannonCardLevel,
                    frostLvl = profile.frostCardLevel,
                    lightningLvl = profile.lightningCardLevel,
                    equippedSkin = skin.id
                )
                userRef.update(
                    mapOf(
                        "gems" to newGems,
                        "equippedSkin" to skin.id,
                        "ownedSkins" to updatedSkins,
                        "encryptedVault" to encryptedVault,
                        "vaultSeal" to vaultSeal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyLoginReward(profile: PlayerProfile): Result<Pair<Int, Int>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            val today = todayKey()
            require(profile.lastDailyClaimDayKey != today) { "Already claimed today." }
            val nextDay = if (profile.dailyStreakDay >= 7L) 1L else profile.dailyStreakDay + 1L
            val goldReward = (nextDay * 60).toInt()
            val gemReward = if (nextDay == 7L) 50 else (nextDay * 5).toInt()
            val newGold = (wallet.gold + goldReward).coerceAtMost(10_000_000L)
            val newGems = (wallet.gems + gemReward).coerceAtMost(1_000_000L)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = newGold,
                gems = newGems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "gems" to newGems,
                    "gold" to newGold,
                    "dailyStreakDay" to nextDay,
                    "lastDailyClaimDayKey" to today,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(goldReward to gemReward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimFreeChest(profile: PlayerProfile): Result<Pair<Int, Int>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            val nowMs = System.currentTimeMillis()
            val sixHoursMs = 6L * 60L * 60L * 1000L
            require(nowMs - profile.freeChestLastClaimMs >= sixHoursMs) { "Chest cooling down." }
            val goldReward = 90 + ((nowMs / 1000) % 50).toInt()
            val gemReward = 10 + ((nowMs / 1000) % 8).toInt()
            val newGold = (wallet.gold + goldReward).coerceAtMost(10_000_000L)
            val newGems = (wallet.gems + gemReward).coerceAtMost(1_000_000L)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = newGold,
                gems = newGems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "gems" to newGems,
                    "gold" to newGold,
                    "freeChestLastClaimMs" to nowMs,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(goldReward to gemReward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun openRareChest(profile: PlayerProfile, gemCost: Long = 45L): Result<Pair<Int, Int>> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            require(wallet.gems >= gemCost) { "Not enough gems." }
            val seed = (System.currentTimeMillis() / 13L) % 100L
            val goldReward = 260 + (seed * 3).toInt()
            val bonusGems = if (seed > 75L) 35 else 15
            val newGold = (wallet.gold + goldReward).coerceAtMost(10_000_000L)
            val newGems = (wallet.gems - gemCost + bonusGems).coerceIn(0L, 1_000_000L)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = newGold,
                gems = newGems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "gems" to newGems,
                    "gold" to newGold,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(goldReward to bonusGems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyMission(profile: PlayerProfile, mission: DailyMissionItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }
            require(mission.completed && !mission.claimed) { "Mission not claimable." }
            val today = todayKey()
            val baseClaimed = if (profile.dailyResetDayKey == today) profile.claimedMissionIds else emptyList()
            val updatedClaimed = (baseClaimed + mission.id).distinct().take(10)
            val newGold = (wallet.gold + mission.rewardGold).coerceAtMost(10_000_000L)
            val newGems = (wallet.gems + mission.rewardGems).coerceAtMost(1_000_000L)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = newGold,
                gems = newGems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "gems" to newGems,
                    "gold" to newGold,
                    "dailyResetDayKey" to today,
                    "claimedMissionIds" to updatedClaimed,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimRewardedAdReward(
        profile: PlayerProfile,
        rewardGems: Long = 15L,
        maxDailyAds: Int = 5,
        cooldownMs: Long = 30_000L
    ): Result<Long> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }

            val today = todayKey()
            val sameDay = profile.dailyResetDayKey == today
            val watchedToday = if (sameDay) profile.dailyAdsWatched else 0L
            require(watchedToday < maxDailyAds.toLong()) { "Daily rewarded ad limit reached." }

            val nowMs = System.currentTimeMillis()
            val elapsedMs = nowMs - profile.lastRewardedAdAtMs
            require(profile.lastRewardedAdAtMs == 0L || elapsedMs >= cooldownMs) {
                "Please wait a moment before watching another ad."
            }

            val safeGems = rewardGems.coerceIn(1L, 30L)
            val newGems = (wallet.gems + safeGems).coerceAtMost(1_000_000L)
            val nextWatched = (watchedToday + 1L).coerceAtMost(maxDailyAds.toLong())

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = wallet.gold,
                gems = newGems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin
            )

            val updates = mutableMapOf<String, Any>(
                "gems" to newGems,
                "dailyAdsWatched" to nextWatched,
                "lastRewardedAdAtMs" to nowMs,
                "dailyResetDayKey" to today,
                "encryptedVault" to encryptedVault,
                "vaultSeal" to vaultSeal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!sameDay) {
                updates["dailyKills"] = 0L
                updates["dailyWins"] = 0L
                updates["dailyUpgrades"] = 0L
                updates["claimedMissionIds"] = emptyList<String>()
            }

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(updates).await()
            Result.success(safeGems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun creditGooglePlayGemPurchase(
        profile: PlayerProfile,
        purchase: VerifiedGemPurchase
    ): Result<Long> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }

            val validPacks = setOf(80L, 250L, 650L, 1500L)
            require(purchase.pack.gems in validPacks) { "Unsupported gem pack." }
            require(purchase.orderId.length in 4..80) { "Invalid Google Play order ID." }
            require(purchase.orderId != profile.lastPurchaseOrderId) { "Purchase already credited." }

            val newGems = (wallet.gems + purchase.pack.gems).coerceAtMost(1_000_000L)
            val newTotalPurchased = (profile.totalPurchasedGems + purchase.pack.gems).coerceAtMost(10_000_000L)

            val (encryptedVault, vaultSeal) = SecureVault.sealPlayerSnapshot(
                userId = uid,
                displayName = profile.displayName,
                gold = wallet.gold,
                gems = newGems,
                totalStars = profile.totalStars,
                archerLvl = profile.archerCardLevel,
                cannonLvl = profile.cannonCardLevel,
                frostLvl = profile.frostCardLevel,
                lightningLvl = profile.lightningCardLevel,
                equippedSkin = profile.equippedSkin
            )

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "gems" to newGems,
                    "lastPurchaseOrderId" to purchase.orderId,
                    "totalPurchasedGems" to newTotalPurchased,
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val receiptId = "gp_${purchase.purchaseTokenHash.take(28)}"
            val receiptRef = userRef.collection("purchases").document(receiptId)
            docPath = receiptRef.path
            receiptRef.set(
                mapOf(
                    "userId" to uid,
                    "orderId" to purchase.orderId,
                    "productId" to purchase.pack.productId,
                    "purchaseTokenHash" to purchase.purchaseTokenHash,
                    "gemsGranted" to purchase.pack.gems,
                    "provider" to "google_play",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(purchase.pack.gems)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
