package com.example.data

import android.content.Context
import com.example.R
import com.example.security.AntiCheatBotEngine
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
import java.util.UUID

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val OWNER_EMAIL = "hichambarkat04@gmail.com"
        private const val BOT_CONFIG_DOC_ID = "sentinel"
        private val EMAIL_REGEX = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")
    }

    fun currentVerifiedEmail(): String {
        val user = auth.currentUser
        if (user == null || !user.isEmailVerified) return ""
        return user.email?.trim()?.lowercase().orEmpty()
    }

    fun isPrimaryOwner(email: String?): Boolean =
        email?.trim()?.lowercase() == OWNER_EMAIL

    fun observeAdminRole(email: String?): Flow<AdminRole> = flow {
        val normalized = email?.trim()?.lowercase().orEmpty()
        if (normalized.isBlank()) {
            emit(AdminRole.NONE)
            return@flow
        }
        if (normalized == OWNER_EMAIL) {
            emit(AdminRole.OWNER)
            return@flow
        }
        val path = "admins/$normalized"
        emitAll(
            db.collection("admins").document(normalized)
                .snapshots()
                .map { snap -> if (snap.exists()) AdminRole.ADMIN else AdminRole.NONE }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(AdminRole.NONE)
                }
        )
    }

    fun observeAllPlayers(): Flow<List<PlayerProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PlayerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null) handleFirestoreError(ex, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAdmins(): Flow<List<AdminEntry>> = flow {
        val path = "admins"
        emitAll(
            db.collection("admins")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null) handleFirestoreError(ex, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBotConfig(): Flow<AntiCheatBotConfig> = flow {
        val path = "bot_config/$BOT_CONFIG_DOC_ID"
        emitAll(
            db.collection("bot_config").document(BOT_CONFIG_DOC_ID)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            AntiCheatBotConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: AntiCheatBotConfig()
                    } else {
                        AntiCheatBotConfig()
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null) handleFirestoreError(ex, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeSecurityScans(): Flow<List<SecurityScanReport>> = flow {
        val path = "security_scans"
        emitAll(
            db.collection("security_scans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SecurityScanReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null) handleFirestoreError(ex, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addAdmin(rawEmail: String, displayName: String): Result<Unit> {
        var docPath = "admins"
        return try {
            val callerEmail = currentVerifiedEmail()
            require(callerEmail == OWNER_EMAIL) { "Owner privileges required." }
            val normalizedEmail = rawEmail.trim().lowercase()
            require(normalizedEmail.length in 5..120 && EMAIL_REGEX.matches(normalizedEmail)) {
                "Invalid email address."
            }
            require(normalizedEmail != OWNER_EMAIL) { "Owner already has full privileges." }
            val cleanLabel = displayName.trim().ifEmpty { normalizedEmail.substringBefore("@") }.take(40)

            val docRef = db.collection("admins").document(normalizedEmail)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "email" to normalizedEmail,
                    "displayName" to cleanLabel,
                    "role" to "admin",
                    "addedByEmail" to callerEmail,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeAdmin(rawEmail: String): Result<Unit> {
        var docPath = "admins"
        return try {
            val callerEmail = currentVerifiedEmail()
            require(callerEmail == OWNER_EMAIL) { "Owner privileges required." }
            val normalizedEmail = rawEmail.trim().lowercase()
            val docRef = db.collection("admins").document(normalizedEmail)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerModeration(
        userId: String,
        status: String,
        reason: String,
        riskScore: Long
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            require(currentVerifiedEmail().isNotBlank()) { "Admin sign-in required." }
            require(status in setOf("active", "flagged", "banned")) { "Invalid status." }
            val safeReason = reason.trim().take(200)
            val safeRisk = riskScore.coerceIn(0L, 100L)
            val docRef = db.collection("users").document(userId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "accountStatus" to status,
                    "banReason" to safeReason,
                    "riskScore" to safeRisk,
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

    suspend fun saveBotConfig(config: AntiCheatBotConfig): Result<Unit> {
        val docRef = db.collection("bot_config").document(BOT_CONFIG_DOC_ID)
        return try {
            require(currentVerifiedEmail().isNotBlank()) { "Admin sign-in required." }
            docRef.set(
                mapOf(
                    "enabled" to config.enabled,
                    "intervalMinutes" to config.intervalMinutes.coerceIn(1L, 1440L),
                    "autoFlagThreshold" to config.autoFlagThreshold.coerceIn(20L, 100L),
                    "autoBanThreshold" to config.autoBanThreshold.coerceIn(50L, 100L),
                    "autoBanEnabled" to config.autoBanEnabled,
                    "lastScanAtMs" to config.lastScanAtMs.coerceAtLeast(0L),
                    "lastScanBy" to config.lastScanBy.take(120),
                    "totalScansRun" to config.totalScansRun.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Executes a full sweep of all player accounts using [AntiCheatBotEngine],
     * updates suspicious accounts' risk scores / statuses according to [AntiCheatBotConfig],
     * and writes an immutable audit log entry to /security_scans.
     */
    suspend fun runFullAntiCheatScan(triggerType: String): Result<SecurityScanReport> {
        var docPath = "security_scans"
        return try {
            val callerEmail = currentVerifiedEmail()
            require(callerEmail.isNotBlank()) { "Admin sign-in required." }
            val safeTrigger = if (triggerType in setOf("periodic_auto", "manual_admin", "background_job")) {
                triggerType
            } else {
                "manual_admin"
            }

            // 1. Read current bot config
            val configRef = db.collection("bot_config").document(BOT_CONFIG_DOC_ID)
            val configSnap = configRef.get().await()
            val config = if (configSnap.exists()) {
                configSnap.toObject(AntiCheatBotConfig::class.java) ?: AntiCheatBotConfig()
            } else {
                AntiCheatBotConfig()
            }

            // 2. Fetch player accounts
            docPath = "users"
            val usersSnap = db.collection("users").limit(200).get().await()
            val players = usersSnap.toObjects(
                PlayerProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val flaggedIds = mutableListOf<String>()
            var suspiciousCount = 0
            var autoFlaggedCount = 0

            // 3. Inspect every player account
            for (player in players) {
                val targetUid = player.userId.ifBlank { player.id }
                if (targetUid.isBlank()) continue
                val isSelf = targetUid == auth.currentUser?.uid
                val inspection = AntiCheatBotEngine.inspectAccount(player, checkLocalDevice = isSelf)
                val score = inspection.riskScore.toLong()
                val isOwnerProfile = player.email.equals(OWNER_EMAIL, ignoreCase = true)

                if (inspection.isSuspicious) {
                    suspiciousCount++
                    if (flaggedIds.size < 50) flaggedIds.add(targetUid)
                }

                // Determine whether moderation update is warranted (never auto-ban the primary owner!)
                val desiredStatus = when {
                    isOwnerProfile -> player.accountStatus.ifBlank { "active" }
                    config.autoBanEnabled && score >= config.autoBanThreshold -> "banned"
                    score >= config.autoFlagThreshold && player.accountStatus != "banned" -> "flagged"
                    else -> player.accountStatus.ifBlank { "active" }
                }

                val reason = if (inspection.findings.isNotEmpty() && desiredStatus != "active") {
                    "Sentinel Bot: ${AntiCheatBotEngine.formatReasonSummary(inspection.findings)}"
                } else {
                    player.banReason
                }

                val statusChanged = desiredStatus != player.accountStatus
                val riskChanged = score != player.riskScore
                if (statusChanged || riskChanged) {
                    if (statusChanged && desiredStatus != "active") autoFlaggedCount++
                    db.collection("users").document(targetUid).update(
                        mapOf(
                            "accountStatus" to desiredStatus,
                            "banReason" to reason.take(200),
                            "riskScore" to score,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // 4. Write immutable scan audit report
            val scanId = "scan_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val scanRef = db.collection("security_scans").document(scanId)
            docPath = scanRef.path
            val summaryText = "Scanned ${players.size} accounts • Suspicious: $suspiciousCount • Actioned: $autoFlaggedCount"
                .take(500)

            scanRef.set(
                mapOf(
                    "triggeredByEmail" to callerEmail,
                    "triggerType" to safeTrigger,
                    "accountsScanned" to players.size.toLong(),
                    "suspiciousFound" to suspiciousCount.toLong(),
                    "autoFlaggedCount" to autoFlaggedCount.toLong(),
                    "summary" to summaryText,
                    "flaggedUserIds" to flaggedIds,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 5. Update bot_config metadata
            val nowMs = System.currentTimeMillis()
            configRef.set(
                mapOf(
                    "enabled" to config.enabled,
                    "intervalMinutes" to config.intervalMinutes.coerceIn(1L, 1440L),
                    "autoFlagThreshold" to config.autoFlagThreshold.coerceIn(20L, 100L),
                    "autoBanThreshold" to config.autoBanThreshold.coerceIn(50L, 100L),
                    "autoBanEnabled" to config.autoBanEnabled,
                    "lastScanAtMs" to nowMs,
                    "lastScanBy" to callerEmail,
                    "totalScansRun" to (config.totalScansRun + 1L).coerceAtMost(10_000_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                SecurityScanReport(
                    id = scanId,
                    triggeredByEmail = callerEmail,
                    triggerType = safeTrigger,
                    accountsScanned = players.size.toLong(),
                    suspiciousFound = suspiciousCount.toLong(),
                    autoFlaggedCount = autoFlaggedCount.toLong(),
                    summary = summaryText,
                    flaggedUserIds = flaggedIds
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
