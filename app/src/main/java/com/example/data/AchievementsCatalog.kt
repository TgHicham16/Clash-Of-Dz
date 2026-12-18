package com.example.data

import com.example.i18n.AppLanguage
import java.security.MessageDigest

enum class AchievementTier {
    BRONZE,
    SILVER,
    GOLD,
    EMERALD
}

data class AchievementDef(
    val id: String,
    val tier: AchievementTier,
    val target: Int,
    val progressOf: (PlayerProfile, Int) -> Int
) {
    fun title(lang: AppLanguage): String = when (id) {
        "first_victory" -> when (lang) {
            AppLanguage.AR -> "أول انتصار"
            AppLanguage.FR -> "Première victoire"
            AppLanguage.ES -> "Primera victoria"
            AppLanguage.EN -> "First Victory"
        }
        "casbah_guardian" -> when (lang) {
            AppLanguage.AR -> "حارس القصبة"
            AppLanguage.FR -> "Gardien de la Casbah"
            AppLanguage.ES -> "Guardián de la Casba"
            AppLanguage.EN -> "Casbah Guardian"
        }
        "star_collector" -> when (lang) {
            AppLanguage.AR -> "جامع النجوم"
            AppLanguage.FR -> "Chasseur d'étoiles"
            AppLanguage.ES -> "Cazador de estrellas"
            AppLanguage.EN -> "Star Collector"
        }
        "heritage_legend" -> when (lang) {
            AppLanguage.AR -> "أسطورة التراث"
            AppLanguage.FR -> "Légende du Patrimoine"
            AppLanguage.ES -> "Leyenda del Patrimonio"
            AppLanguage.EN -> "Heritage Legend"
        }
        "slayer_50" -> when (lang) {
            AppLanguage.AR -> "درع الأسوار"
            AppLanguage.FR -> "Bouclier des remparts"
            AppLanguage.ES -> "Escudo de murallas"
            AppLanguage.EN -> "Gate Defender"
        }
        "slayer_250" -> when (lang) {
            AppLanguage.AR -> "قاهر الغزاة"
            AppLanguage.FR -> "Fléau des envahisseurs"
            AppLanguage.ES -> "Azote de invasores"
            AppLanguage.EN -> "Invader Nemesis"
        }
        "forge_master" -> when (lang) {
            AppLanguage.AR -> "حدّاد القلعة"
            AppLanguage.FR -> "Maître forgeron"
            AppLanguage.ES -> "Maestro herrero"
            AppLanguage.EN -> "Forge Master"
        }
        else -> when (lang) {
            AppLanguage.AR -> "أخوّة الأبطال"
            AppLanguage.FR -> "Fraternité DZ"
            AppLanguage.ES -> "Hermandad DZ"
            AppLanguage.EN -> "Brotherhood of DZ"
        }
    }

    fun description(lang: AppLanguage): String = when (id) {
        "first_victory" -> when (lang) {
            AppLanguage.AR -> "حقق انتصارك الأول في أي ساحة"
            AppLanguage.FR -> "Remportez votre première bataille"
            AppLanguage.ES -> "Consigue tu primera victoria"
            AppLanguage.EN -> "Win your very first battle"
        }
        "casbah_guardian" -> when (lang) {
            AppLanguage.AR -> "احصل على 3 نجوم في أزقة القصبة"
            AppLanguage.FR -> "Obtenez 3 étoiles dans la Casbah"
            AppLanguage.ES -> "Obtén 3 estrellas en la Casba"
            AppLanguage.EN -> "Earn 3 stars on Casbah Alleys"
        }
        "star_collector" -> when (lang) {
            AppLanguage.AR -> "اجمع 6 نجوم عبر الخرائط"
            AppLanguage.FR -> "Cumulez 6 étoiles sur les cartes"
            AppLanguage.ES -> "Reúne 6 estrellas en los mapas"
            AppLanguage.EN -> "Collect 6 total stars across arenas"
        }
        "heritage_legend" -> when (lang) {
            AppLanguage.AR -> "أكمل كل الخرائط الخمس بـ 15 نجمة"
            AppLanguage.FR -> "Complétez les 5 cartes avec 15 étoiles"
            AppLanguage.ES -> "Completa los 5 mapas con 15 estrellas"
            AppLanguage.EN -> "Master all 5 arenas with 15 stars"
        }
        "slayer_50" -> when (lang) {
            AppLanguage.AR -> "اهزم 50 عدواً في المعارك"
            AppLanguage.FR -> "Éliminez 50 ennemis au combat"
            AppLanguage.ES -> "Derrota a 50 enemigos en batalla"
            AppLanguage.EN -> "Defeat 50 enemies in battle"
        }
        "slayer_250" -> when (lang) {
            AppLanguage.AR -> "اهزم 250 عدواً في المعارك"
            AppLanguage.FR -> "Éliminez 250 ennemis au combat"
            AppLanguage.ES -> "Derrota a 250 enemigos en batalla"
            AppLanguage.EN -> "Defeat 250 enemies in battle"
        }
        "forge_master" -> when (lang) {
            AppLanguage.AR -> "رقِّ أي بطاقة دفاع إلى المستوى 3"
            AppLanguage.FR -> "Améliorez une carte au niveau 3"
            AppLanguage.ES -> "Mejora una carta de defensa a nivel 3"
            AppLanguage.EN -> "Upgrade any defense card to Level 3"
        }
        else -> when (lang) {
            AppLanguage.AR -> "أضف أول صديق عبر رمز اللاعب"
            AppLanguage.FR -> "Ajoutez votre premier ami via ID"
            AppLanguage.ES -> "Añade tu primer amigo con su ID"
            AppLanguage.EN -> "Add your first friend using a Player ID"
        }
    }
}

val ALL_ACHIEVEMENTS: List<AchievementDef> = listOf(
    AchievementDef("first_victory", AchievementTier.BRONZE, 1) { p, _ -> p.totalWins.toInt() },
    AchievementDef("casbah_guardian", AchievementTier.BRONZE, 3) { p, _ -> p.casbahStars.toInt() },
    AchievementDef("slayer_50", AchievementTier.SILVER, 50) { p, _ -> p.totalKills.toInt() },
    AchievementDef("star_collector", AchievementTier.SILVER, 6) { p, _ -> p.totalStars.toInt() },
    AchievementDef("forge_master", AchievementTier.SILVER, 3) { p, _ ->
        maxOf(p.archerCardLevel, p.cannonCardLevel, p.frostCardLevel, p.lightningCardLevel).toInt()
    },
    AchievementDef("social_commander", AchievementTier.GOLD, 1) { _, friends -> friends },
    AchievementDef("slayer_250", AchievementTier.GOLD, 250) { p, _ -> p.totalKills.toInt() },
    AchievementDef("heritage_legend", AchievementTier.EMERALD, 15) { p, _ -> p.totalStars.toInt() }
)

fun unlockedAchievementIdsFor(profile: PlayerProfile, friendCount: Int): List<String> =
    ALL_ACHIEVEMENTS.filter { it.progressOf(profile, friendCount) >= it.target }.map { it.id }

fun achievementById(id: String): AchievementDef? =
    ALL_ACHIEVEMENTS.firstOrNull { it.id == id }

/**
 * Generates a unique, human-friendly Player ID (e.g. "DZ-A7K9M2") deterministically from Firebase UID.
 */
fun generateDeterministicPlayerTag(uid: String): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val hash = MessageDigest.getInstance("SHA-256").digest("clashofdz:$uid".toByteArray(Charsets.UTF_8))
    val chars = CharArray(6) { idx ->
        val byteVal = hash[idx].toInt() and 0xFF
        alphabet[byteVal % alphabet.length]
    }
    return "DZ-${String(chars)}"
}

val AVATAR_PRESET_KEYS: List<String> = listOf(
    "commander",
    "casbah_guard",
    "atlas_eagle",
    "sahara_knight",
    "constantine_sage",
    "djurdjura_wolf"
)
