package com.example.game.model

import kotlin.math.hypot

data class Point2D(val x: Float, val y: Float) {
    fun distanceTo(other: Point2D): Float = hypot(x - other.x, y - other.y)
    fun lerp(other: Point2D, t: Float): Point2D = Point2D(
        x = x + (other.x - x) * t,
        y = y + (other.y - y) * t
    )
}

enum class DefenseType(
    val key: String,
    val nameAr: String,
    val shortRoleAr: String,
    val buildCost: Int,
    val baseDamage: Float,
    val fireIntervalSec: Float,
    val range: Float,
    val canHitAir: Boolean,
    val splashRadius: Float,
    val slowFactor: Float,
    val slowDurationSec: Float,
    val armorBonusMultiplier: Float
) {
    ARCHER(
        key = "archer",
        nameAr = "رامي السهام",
        shortRoleAr = "سريع • أرضي وجوي",
        buildCost = 3,
        baseDamage = 26f,
        fireIntervalSec = 0.58f,
        range = 0.25f,
        canHitAir = true,
        splashRadius = 0f,
        slowFactor = 1f,
        slowDurationSec = 0f,
        armorBonusMultiplier = 1f
    ),
    CANNON(
        key = "cannon",
        nameAr = "المدفع الثقيل",
        shortRoleAr = "انفجار • مشاة فقط",
        buildCost = 4,
        baseDamage = 68f,
        fireIntervalSec = 1.40f,
        range = 0.23f,
        canHitAir = false,
        splashRadius = 0.11f,
        slowFactor = 1f,
        slowDurationSec = 0f,
        armorBonusMultiplier = 1.15f
    ),
    FROST(
        key = "frost",
        nameAr = "سلاح الجليد",
        shortRoleAr = "تبطيء • أرضي وجوي",
        buildCost = 4,
        baseDamage = 20f,
        fireIntervalSec = 1.00f,
        range = 0.22f,
        canHitAir = true,
        splashRadius = 0.08f,
        slowFactor = 0.55f,
        slowDurationSec = 2.6f,
        armorBonusMultiplier = 1f
    ),
    LIGHTNING(
        key = "lightning",
        nameAr = "سلاح الصواعق",
        shortRoleAr = "قوي • مدرع وطائر",
        buildCost = 5,
        baseDamage = 56f,
        fireIntervalSec = 0.85f,
        range = 0.27f,
        canHitAir = true,
        splashRadius = 0f,
        slowFactor = 1f,
        slowDurationSec = 0f,
        armorBonusMultiplier = 1.55f
    );

    fun upgradeCostFor(currentLevel: Int): Int = when (currentLevel) {
        1 -> 3
        2 -> 5
        else -> 0
    }
}

enum class EnemyType(
    val nameAr: String,
    val baseHp: Float,
    val baseSpeed: Float,
    val castleDamage: Int,
    val armorReduction: Float,
    val flying: Boolean,
    val radius: Float,
    val ultimateCharge: Float,
    val isBossUnit: Boolean = false
) {
    INFANTRY(
        nameAr = "مشاة",
        baseHp = 90f,
        baseSpeed = 0.095f,
        castleDamage = 10,
        armorReduction = 0f,
        flying = false,
        radius = 0.025f,
        ultimateCharge = 7f
    ),
    ARMORED(
        nameAr = "مدرّع",
        baseHp = 235f,
        baseSpeed = 0.056f,
        castleDamage = 18,
        armorReduction = 0.35f,
        flying = false,
        radius = 0.030f,
        ultimateCharge = 12f
    ),
    FLYING(
        nameAr = "طائر",
        baseHp = 115f,
        baseSpeed = 0.112f,
        castleDamage = 14,
        armorReduction = 0f,
        flying = true,
        radius = 0.026f,
        ultimateCharge = 10f
    ),
    BOSS(
        nameAr = "الزعيم",
        baseHp = 650f,
        baseSpeed = 0.043f,
        castleDamage = 40,
        armorReduction = 0.25f,
        flying = false,
        radius = 0.040f,
        ultimateCharge = 28f,
        isBossUnit = true
    )
}

enum class UltimateSkillType(val nameAr: String, val descAr: String) {
    METEOR_SHOWER("مطر النيازك", "قصف ناري شامل يدمّر الأعداء في الساحة"),
    FREEZE_SCREEN("عاصفة التجميد", "تجميد جميع الأعداء لمدة 5 ثوانٍ لحماية القلعة"),
    NUMIDIAN_CHARGE("غارة الفرسان النوميديين", "هجوم البطل يوغرطة يدمّر الأعداء ويرمم القلعة")
}

enum class AirdropKind(val labelAr: String) {
    ENERGY_PACK("+3 طاقة"),
    BOMB_STRIKE("قنبلة دعم")
}

enum class EffectKind {
    CANNON_EXPLOSION,
    FROST_RING,
    LIGHTNING_STRIKE,
    METEOR_IMPACT,
    BUILD_SPARKLE,
    CASTLE_HIT,
    AIRDROP_BURST
}

enum class BattlePhase {
    RUNNING,
    PAUSED,
    VICTORY,
    DEFEAT
}

data class DefenseSlot(
    val id: Int,
    val position: Point2D
)

data class PlacedDefense(
    val slotId: Int,
    val type: DefenseType,
    val level: Int = 1,
    val position: Point2D,
    val cooldownSec: Float = 0f,
    val lastTargetPos: Point2D? = null,
    val muzzleFlashSec: Float = 0f,
    val totalInvestedEnergy: Int = type.buildCost
)

data class EnemyEntity(
    val id: Int,
    val type: EnemyType,
    val position: Point2D,
    val hp: Float,
    val maxHp: Float,
    val pathProgress: Float,
    val slowTimerSec: Float = 0f,
    val slowFactor: Float = 0.55f,
    val hitFlashSec: Float = 0f,
    val flying: Boolean = type.flying
)

data class ProjectileEntity(
    val id: Int,
    val type: DefenseType,
    val from: Point2D,
    val position: Point2D,
    val targetEnemyId: Int,
    val targetPos: Point2D,
    val damage: Float,
    val splashRadius: Float,
    val slowFactor: Float,
    val slowDurationSec: Float,
    val armorBonusMultiplier: Float,
    val progress: Float = 0f
)

data class VisualEffect(
    val id: Int,
    val kind: EffectKind,
    val position: Point2D,
    val endPosition: Point2D? = null,
    val radius: Float = 0.08f,
    val ttlSec: Float = 0.45f,
    val maxTtlSec: Float = 0.45f
)

data class AirdropCrate(
    val id: Int,
    val position: Point2D,
    val rewardKind: AirdropKind,
    val ttlSec: Float = 9f,
    val fallProgress: Float = 0f
)

data class MapLandmark(
    val position: Point2D,
    val kind: LandmarkKind,
    val scale: Float = 1f
)

enum class LandmarkKind {
    CASBAH_HOUSE,
    BLUE_ARCH_GATE,
    CANYON_ROCK,
    SUSPENSION_BRIDGE,
    ROMAN_COLUMN,
    PALM_TREE,
    SAND_DUNE,
    PINE_TREE,
    KABYLE_HOUSE
}

data class MapConfig(
    val id: String,
    val nameAr: String,
    val regionAr: String,
    val subtitleAr: String,
    val modifierBadgeAr: String,
    val durationSec: Float,
    val enemySpeedMultiplier: Float,
    val enemyHpMultiplier: Float,
    val groundWaypoints: List<Point2D>,
    val airWaypoints: List<Point2D>,
    val castlePosition: Point2D,
    val slots: List<DefenseSlot>,
    val landmarks: List<MapLandmark>,
    val unlockStarsRequired: Int,
    val baseRewardGold: Int,
    val baseRewardGems: Int,
    val isEndless: Boolean = false
)

/**
 * Pure command boundary designed for 1v1 Asymmetric PvP extensibility.
 * In solo play, WaveDirector invokes SpawnEnemy; in online 1v1, opponent actions invoke it.
 */
sealed interface GameCommand {
    data class PlaceDefense(val slotId: Int, val defenseType: DefenseType) : GameCommand
    data class UpgradeDefense(val slotId: Int) : GameCommand
    data class SellDefense(val slotId: Int) : GameCommand
    data class SpawnEnemy(val enemyType: EnemyType) : GameCommand
    data class TriggerUltimate(val skill: UltimateSkillType) : GameCommand
    data class CollectAirdrop(val airdropId: Int) : GameCommand
    data object RescueCastle : GameCommand
    data class TogglePause(val paused: Boolean) : GameCommand
}

enum class BannerEvent {
    DOUBLE_ENERGY,
    BOSS_SPAWNED,
    AIRDROP_ENERGY,
    AIRDROP_BOMB,
    COLLECTED_ENERGY,
    BOMB_EXPLODED,
    METEOR_SHOWER,
    ARENA_FROZEN,
    NUMIDIAN_CHARGE,
    CASTLE_RESCUED
}

data class GameState(
    val map: MapConfig,
    val phase: BattlePhase = BattlePhase.RUNNING,
    val elapsedSec: Float = 0f,
    val remainingSec: Float = map.durationSec,
    val castleHp: Int = 100,
    val maxCastleHp: Int = 100,
    val energy: Float = 6.5f,
    val maxEnergy: Float = 10f,
    val doubleEnergyActive: Boolean = false,
    val ultimateCharge: Float = 0f,
    val globalFreezeSec: Float = 0f,
    val waveNumber: Int = 1,
    val totalKills: Int = 0,
    val defenses: List<PlacedDefense> = emptyList(),
    val enemies: List<EnemyEntity> = emptyList(),
    val projectiles: List<ProjectileEntity> = emptyList(),
    val effects: List<VisualEffect> = emptyList(),
    val airdrops: List<AirdropCrate> = emptyList(),
    val rescueUsed: Boolean = false,
    val placedDefenseCount: Int = 0,
    val upgradedDefenseCount: Int = 0,
    val ultimateUsedCount: Int = 0,
    val bannerEvent: BannerEvent? = null,
    val bannerTtlSec: Float = 0f
) {
    val castleHpPercent: Int
        get() = ((castleHp.toFloat() / maxCastleHp.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)

    val calculatedStars: Int
        get() = when {
            phase != BattlePhase.VICTORY -> 0
            castleHp >= maxCastleHp && !rescueUsed -> 3
            castleHpPercent >= 55 -> 2
            else -> 1
        }
}
