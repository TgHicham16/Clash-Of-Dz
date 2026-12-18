package com.example.data

import android.content.Context
import com.example.R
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

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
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

    suspend fun ensureProfileExists(defaultName: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userEmail = (auth.currentUser?.email ?: "").trim().lowercase().take(120)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = (defaultName?.trim()?.takeIf { it.isNotEmpty() } ?: "Commander DZ")
                    .take(30)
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
                    equippedSkin = "classic"
                )
                val payload = mapOf(
                    "userId" to uid,
                    "email" to userEmail,
                    "displayName" to safeName,
                    "avatarKey" to "commander",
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
                    "encryptedVault" to encryptedVault,
                    "vaultSeal" to vaultSeal,
                    "accountStatus" to "active",
                    "banReason" to "",
                    "riskScore" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val existingEmail = existing.getString("email").orEmpty()
                val existingStatus = existing.getString("accountStatus").orEmpty()
                if (existingEmail.isBlank() && userEmail.isNotBlank() && existingStatus != "banned") {
                    docRef.update(
                        mapOf(
                            "email" to userEmail,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileIdentity(
        profile: PlayerProfile,
        displayName: String,
        avatarKey: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(30)
            require(cleanName.isNotEmpty()) { "Invalid name." }
            val safeAvatar = avatarKey.trim().take(32).ifEmpty { "commander" }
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
                equippedSkin = profile.equippedSkin
            )
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "avatarKey" to safeAvatar,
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
        rewardGems: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val wallet = MaskedWallet.of(profile.gold, profile.gems)
            check(wallet.isIntact) { "Currency integrity check failed." }

            val safeStars = stars.coerceIn(0, 3)
            val safeKills = kills.coerceIn(0, 200)
            val safeHp = castleHpPercent.coerceIn(0, 100)
            val safeGold = rewardGold.coerceIn(0, 500)
            val safeGems = rewardGems.coerceIn(0, 60)
            val today = todayKey()
            val resetDaily = profile.dailyResetDayKey != today

            val newCasbah = if (mapId == "casbah") maxOf(profile.casbahStars, safeStars.toLong()) else profile.casbahStars
            val newConstantine = if (mapId == "constantine") maxOf(profile.constantineStars, safeStars.toLong()) else profile.constantineStars
            val newTimgad = if (mapId == "timgad") maxOf(profile.timgadStars, safeStars.toLong()) else profile.timgadStars
            val newTassili = if (mapId == "tassili") maxOf(profile.tassiliStars, safeStars.toLong()) else profile.tassiliStars
            val newDjurdjura = if (mapId == "djurdjura") maxOf(profile.djurdjuraStars, safeStars.toLong()) else profile.djurdjuraStars
            val newTotalStars = (newCasbah + newConstantine + newTimgad + newTassili + newDjurdjura).coerceIn(0L, 15L)

            val xpGain = ((if (won) 60L + safeStars * 25L else 20L) + safeKills).coerceAtMost(400L)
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
                equippedSkin = profile.equippedSkin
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

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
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
}
