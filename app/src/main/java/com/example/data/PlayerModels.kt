package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String = "",
    val playerTag: String = "",
    val displayName: String = "Commander DZ",
    val firstName: String = "",
    val lastName: String = "",
    val age: Long = 0L,
    val gender: String = "unspecified", // "unspecified", "male", "female"
    val bio: String = "",
    val avatarKey: String = "commander",
    val customAvatarBase64: String = "",
    val countryCode: String = "GL",
    val heroLevel: Long = 1L,
    val bestEndlessWave: Long = 0L,
    val claimedCodexIds: List<String> = emptyList(),
    val clanId: String = "",
    val clanName: String = "",
    val pinnedAchievementIds: List<String> = emptyList(),
    val legalConsentVersion: String = "",
    val legalAcceptedAtMs: Long = 0L,
    val gems: Long = 120L,
    val gold: Long = 250L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val totalWins: Long = 0L,
    val totalKills: Long = 0L,
    val totalStars: Long = 0L,
    val casbahStars: Long = 0L,
    val constantineStars: Long = 0L,
    val timgadStars: Long = 0L,
    val tassiliStars: Long = 0L,
    val djurdjuraStars: Long = 0L,
    val archerCardLevel: Long = 1L,
    val cannonCardLevel: Long = 1L,
    val frostCardLevel: Long = 1L,
    val lightningCardLevel: Long = 1L,
    val equippedSkin: String = "classic",
    val ownedSkins: List<String> = listOf("classic"),
    val tutorialCompleted: Boolean = false,
    val dailyStreakDay: Long = 0L,
    val lastDailyClaimDayKey: String = "",
    val freeChestLastClaimMs: Long = 0L,
    val dailyKills: Long = 0L,
    val dailyWins: Long = 0L,
    val dailyUpgrades: Long = 0L,
    val dailyResetDayKey: String = "",
    val claimedMissionIds: List<String> = emptyList(),
    val dailyAdsWatched: Long = 0L,
    val lastRewardedAdAtMs: Long = 0L,
    val lastPurchaseOrderId: String = "",
    val totalPurchasedGems: Long = 0L,
    val encryptedVault: String = "",
    val vaultSeal: String = "",
    val accountStatus: String = "active",
    val banReason: String = "",
    val riskScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedPlayerTag: String
        get() = playerTag.ifBlank {
            if (userId.isNotBlank()) generateDeterministicPlayerTag(userId) else "DZ-000000"
        }

    fun starsForMap(mapId: String): Int = when (mapId) {
        "casbah" -> casbahStars.toInt()
        "constantine" -> constantineStars.toInt()
        "timgad" -> timgadStars.toInt()
        "tassili" -> tassiliStars.toInt()
        "djurdjura" -> djurdjuraStars.toInt()
        else -> 0
    }

    fun cardLevelFor(defenseKey: String): Int = when (defenseKey) {
        "archer" -> archerCardLevel.toInt().coerceIn(1, 5)
        "cannon" -> cannonCardLevel.toInt().coerceIn(1, 5)
        "frost" -> frostCardLevel.toInt().coerceIn(1, 5)
        "lightning" -> lightningCardLevel.toInt().coerceIn(1, 5)
        else -> 1
    }
}

/**
 * Public showcase card stored at /public_profiles/{playerTag} so friends can search by ID
 * and view a player's avatar, stats, and Pinned Achievements Wall without exposing private data.
 */
@Keep
@IgnoreExtraProperties
data class PublicPlayerCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerTag: String = "",
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val age: Long = 0L,
    val gender: String = "unspecified",
    val bio: String = "",
    val avatarKey: String = "commander",
    val customAvatarBase64: String = "",
    val countryCode: String = "GL",
    val heroLevel: Long = 1L,
    val bestEndlessWave: Long = 0L,
    val clanName: String = "",
    val level: Long = 1L,
    val totalWins: Long = 0L,
    val totalKills: Long = 0L,
    val totalStars: Long = 0L,
    val unlockedAchievements: List<String> = emptyList(),
    val pinnedAchievements: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Global / Country leaderboard record stored at /leaderboard/{userId}.
 */
@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerTag: String = "",
    val displayName: String = "",
    val countryCode: String = "GL",
    val avatarKey: String = "commander",
    val level: Long = 1L,
    val totalStars: Long = 0L,
    val totalWins: Long = 0L,
    val bestEndlessWave: Long = 0L,
    val heroLevel: Long = 1L,
    val clanName: String = "",
    val score: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Global Clan / Guild stored at /clans/{clanId}.
 */
@Keep
@IgnoreExtraProperties
data class ClanSummary(
    @DocumentId val id: String = "",
    val name: String = "",
    val tag: String = "",
    val motto: String = "",
    val countryCode: String = "DZ",
    val leaderUid: String = "",
    val leaderName: String = "",
    val memberCount: Long = 1L,
    val totalStars: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Member entry stored at /clans/{clanId}/members/{userId}.
 */
@Keep
@IgnoreExtraProperties
data class ClanMemberEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerTag: String = "",
    val displayName: String = "",
    val countryCode: String = "GL",
    val avatarKey: String = "commander",
    val role: String = "member", // "leader" or "member"
    val totalStars: Long = 0L,
    val bestEndlessWave: Long = 0L,
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val friendTag: String = "",
    val friendUserId: String = "",
    val friendDisplayName: String = "",
    val friendAvatarKey: String = "commander",
    @ServerTimestamp val addedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BattleRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mapId: String = "casbah",
    val won: Boolean = false,
    val stars: Long = 0L,
    val kills: Long = 0L,
    val castleHpPercent: Long = 0L,
    val rewardGold: Long = 0L,
    val rewardGems: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class AdminRole {
    NONE,
    ADMIN,
    OWNER
}

@Keep
@IgnoreExtraProperties
data class AdminEntry(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "admin",
    val addedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AntiCheatBotConfig(
    @DocumentId val id: String = "sentinel",
    val enabled: Boolean = true,
    val intervalMinutes: Long = 15L,
    val autoFlagThreshold: Long = 50L,
    val autoBanThreshold: Long = 85L,
    val autoBanEnabled: Boolean = false,
    val lastScanAtMs: Long = 0L,
    val lastScanBy: String = "",
    val totalScansRun: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SecurityScanReport(
    @DocumentId val id: String = "",
    val triggeredByEmail: String = "",
    val triggerType: String = "periodic_auto",
    val accountsScanned: Long = 0L,
    val suspiciousFound: Long = 0L,
    val autoFlaggedCount: Long = 0L,
    val summary: String = "",
    val flaggedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DailyMissionItem(
    val id: String,
    val titleAr: String,
    val descriptionAr: String,
    val current: Int,
    val target: Int,
    val rewardGold: Int,
    val rewardGems: Int,
    val claimed: Boolean
) {
    val completed: Boolean get() = current >= target
}

data class CastleSkinInfo(
    val id: String,
    val nameAr: String,
    val subtitleAr: String,
    val gemPrice: Int
)

val ALL_CASTLE_SKINS = listOf(
    CastleSkinInfo("classic", "قلعة الداي الكلاسيكية", "حجر القصبة الذهبي والأبواب الزرقاء", 0),
    CastleSkinInfo("royal_gold", "حصن الذهب الملكي", "قباب مذهّبة ورايات ملكية متألقة", 80),
    CastleSkinInfo("emerald_crescent", "قلعة الهلال الزمردي", "تصميم زمردي مستوحى من التراث الجزائري", 120),
    CastleSkinInfo("sahara_sunset", "قصر غروب الطاسيلي", "ألوان الكثبان الدافئة والنحاس الصحراوي", 150)
)
