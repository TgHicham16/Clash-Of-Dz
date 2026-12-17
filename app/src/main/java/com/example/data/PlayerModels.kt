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
    val displayName: String = "قائد القصبة",
    val avatarKey: String = "commander",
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
    val encryptedVault: String = "",
    val vaultSeal: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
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
