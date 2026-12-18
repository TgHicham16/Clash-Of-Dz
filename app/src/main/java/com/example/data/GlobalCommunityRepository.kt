package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID

/**
 * Modular repository handling Global & Country Leaderboards (/leaderboard/{uid})
 * and Global Clans (/clans/{clanId} + /clans/{clanId}/members/{uid}).
 *
 * Security notes:
 * - All user inputs (clan name, tag, motto, country code) are sanitized and length-capped client-side
 *   and strictly enforced server-side in firestore.rules.
 * - Leaderboard queries fetch top 100 ordered by score and filter by country client-side to avoid
 *   requiring manual Firestore composite index creation.
 */
class GlobalCommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Sign in with Google required." }
        return uid
    }

    fun computeLeaderboardScore(profile: PlayerProfile): Long {
        val raw = profile.totalStars.coerceIn(0L, 15L) * 100L +
            profile.bestEndlessWave.coerceIn(0L, 100L) * 30L +
            profile.totalWins.coerceIn(0L, 1_000_000L) * 15L +
            profile.level.coerceIn(1L, 100L) * 10L
        return raw.coerceIn(0L, 50_000_000L)
    }

    suspend fun syncLeaderboardEntryBestEffort(profile: PlayerProfile) {
        val uid = auth.currentUser?.uid ?: return
        val tag = profile.resolvedPlayerTag
        val country = WorldCountries.byCode(profile.countryCode).code
        val payload = mapOf(
            "userId" to uid,
            "playerTag" to tag,
            "displayName" to profile.displayName.trim().ifEmpty { "Commander DZ" }.take(30),
            "countryCode" to country,
            "avatarKey" to profile.avatarKey.trim().ifEmpty { "commander" }.take(32),
            "level" to profile.level.coerceIn(1L, 100L),
            "totalStars" to profile.totalStars.coerceIn(0L, 15L),
            "totalWins" to profile.totalWins.coerceIn(0L, 1_000_000L),
            "bestEndlessWave" to profile.bestEndlessWave.coerceIn(0L, 100L),
            "heroLevel" to profile.heroLevel.coerceIn(1L, 5L),
            "clanName" to profile.clanName.trim().take(30),
            "score" to computeLeaderboardScore(profile),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        runCatching {
            db.collection("leaderboard").document(uid).set(payload).await()
        }
    }

    suspend fun fetchLeaderboard(countryFilter: String? = null): Result<List<LeaderboardEntry>> {
        val path = "leaderboard"
        return try {
            requireUserId()
            val snap = db.collection("leaderboard")
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(100)
                .get()
                .await()
            val all = snap.toObjects(
                LeaderboardEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val filtered = if (countryFilter.isNullOrBlank() || countryFilter == "ALL") {
                all
            } else {
                all.filter { it.countryCode.equals(countryFilter, ignoreCase = true) }
            }
            Result.success(filtered.take(50))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeClans(): Flow<List<ClanSummary>> = flow {
        val path = "clans"
        emitAll(
            db.collection("clans")
                .orderBy("totalStars", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ClanSummary::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    (error as? Exception)?.let { handleFirestoreError(it, OperationType.LIST, path) }
                    emit(emptyList())
                }
        )
    }

    fun observeClanMembers(clanId: String): Flow<List<ClanMemberEntry>> = flow {
        if (clanId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "clans/$clanId/members"
        emitAll(
            db.collection("clans").document(clanId).collection("members")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ClanMemberEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { (if (it.role == "leader") 1_000_000L else 0L) + it.totalStars }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    (error as? Exception)?.let { handleFirestoreError(it, OperationType.LIST, path) }
                    emit(emptyList())
                }
        )
    }

    suspend fun createClan(
        profile: PlayerProfile,
        rawName: String,
        rawTag: String,
        rawMotto: String,
        countryCode: String
    ): Result<ClanSummary> {
        var docPath = "clans"
        return try {
            val uid = requireUserId()
            require(profile.clanId.isBlank()) { "LEAVE_CURRENT_CLAN_FIRST" }

            val cleanName = rawName.trim().take(28)
            require(cleanName.length >= 3) { "INVALID_CLAN_NAME" }

            val cleanTag = rawTag.trim().uppercase(Locale.US)
                .filter { it in 'A'..'Z' || it in '0'..'9' }
                .take(5)
            require(cleanTag.length in 2..5) { "INVALID_CLAN_TAG" }

            val cleanMotto = rawMotto.trim().take(60)
            val safeCountry = WorldCountries.byCode(countryCode).code
            val clanId = "clan_${UUID.randomUUID().toString().replace("-", "").take(12)}"

            val clanRef = db.collection("clans").document(clanId)
            docPath = clanRef.path
            clanRef.set(
                mapOf(
                    "name" to cleanName,
                    "tag" to cleanTag,
                    "motto" to cleanMotto,
                    "countryCode" to safeCountry,
                    "leaderUid" to uid,
                    "leaderName" to profile.displayName.trim().ifEmpty { "Commander DZ" }.take(30),
                    "memberCount" to 1L,
                    "totalStars" to profile.totalStars.coerceIn(0L, 15L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val memberRef = clanRef.collection("members").document(uid)
            docPath = memberRef.path
            memberRef.set(
                mapOf(
                    "userId" to uid,
                    "playerTag" to profile.resolvedPlayerTag,
                    "displayName" to profile.displayName.trim().ifEmpty { "Commander DZ" }.take(30),
                    "countryCode" to WorldCountries.byCode(profile.countryCode).code,
                    "avatarKey" to profile.avatarKey.ifBlank { "commander" }.take(32),
                    "role" to "leader",
                    "totalStars" to profile.totalStars.coerceIn(0L, 15L),
                    "bestEndlessWave" to profile.bestEndlessWave.coerceIn(0L, 100L),
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "clanId" to clanId,
                    "clanName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntryBestEffort(profile.copy(clanId = clanId, clanName = cleanName))
            Result.success(
                ClanSummary(
                    id = clanId,
                    name = cleanName,
                    tag = cleanTag,
                    motto = cleanMotto,
                    countryCode = safeCountry,
                    leaderUid = uid,
                    leaderName = profile.displayName,
                    memberCount = 1L,
                    totalStars = profile.totalStars
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinClan(profile: PlayerProfile, clan: ClanSummary): Result<Unit> {
        var docPath = "clans/${clan.id}"
        return try {
            val uid = requireUserId()
            require(clan.id.isNotBlank()) { "INVALID_CLAN" }
            require(profile.clanId != clan.id) { "ALREADY_IN_CLAN" }
            if (profile.clanId.isNotBlank()) {
                leaveClan(profile)
            }

            val clanRef = db.collection("clans").document(clan.id)
            val snap = clanRef.get().await()
            val freshClan = snap.toObject(ClanSummary::class.java)
                ?: throw IllegalStateException("CLAN_NOT_FOUND")
            require(freshClan.memberCount < 30L) { "CLAN_FULL" }

            val memberRef = clanRef.collection("members").document(uid)
            docPath = memberRef.path
            memberRef.set(
                mapOf(
                    "userId" to uid,
                    "playerTag" to profile.resolvedPlayerTag,
                    "displayName" to profile.displayName.trim().ifEmpty { "Commander DZ" }.take(30),
                    "countryCode" to WorldCountries.byCode(profile.countryCode).code,
                    "avatarKey" to profile.avatarKey.ifBlank { "commander" }.take(32),
                    "role" to "member",
                    "totalStars" to profile.totalStars.coerceIn(0L, 15L),
                    "bestEndlessWave" to profile.bestEndlessWave.coerceIn(0L, 100L),
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            docPath = clanRef.path
            clanRef.update(
                mapOf(
                    "memberCount" to (freshClan.memberCount + 1L).coerceIn(1L, 30L),
                    "totalStars" to (freshClan.totalStars + profile.totalStars.coerceIn(0L, 15L)).coerceAtMost(500L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "clanId" to clan.id,
                    "clanName" to freshClan.name.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntryBestEffort(profile.copy(clanId = clan.id, clanName = freshClan.name))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun leaveClan(profile: PlayerProfile): Result<Unit> {
        val clanId = profile.clanId
        if (clanId.isBlank()) return Result.success(Unit)
        var docPath = "clans/$clanId"
        return try {
            val uid = requireUserId()
            val clanRef = db.collection("clans").document(clanId)
            val snap = runCatching { clanRef.get().await() }.getOrNull()
            val currentClan = snap?.toObject(ClanSummary::class.java)

            runCatching {
                clanRef.collection("members").document(uid).delete().await()
            }

            if (currentClan != null) {
                if (currentClan.leaderUid == uid && currentClan.memberCount <= 1L) {
                    runCatching { clanRef.delete().await() }
                } else {
                    val nextCount = (currentClan.memberCount - 1L).coerceAtLeast(1L)
                    val nextStars = (currentClan.totalStars - profile.totalStars).coerceAtLeast(0L)
                    runCatching {
                        clanRef.update(
                            mapOf(
                                "memberCount" to nextCount,
                                "totalStars" to nextStars,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "clanId" to "",
                    "clanName" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncLeaderboardEntryBestEffort(profile.copy(clanId = "", clanName = ""))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
