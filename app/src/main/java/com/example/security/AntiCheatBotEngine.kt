package com.example.security

import android.os.Build
import android.os.Debug
import com.example.data.PlayerProfile

enum class AnomalyCode(val weight: Int) {
    HIGH_GEMS_ANOMALY(45),
    HIGH_GOLD_ANOMALY(40),
    STAR_SUM_MISMATCH(35),
    CARD_LEVEL_INFLATION(35),
    UNOWNED_SKIN_EXPLOIT(40),
    VAULT_SEAL_ANOMALY(25),
    BOT_FARMING_SPIKE(30),
    DEVICE_DEBUG_TAMPER(20)
}

data class AccountInspectionResult(
    val profile: PlayerProfile,
    val riskScore: Int,
    val findings: List<AnomalyCode>
) {
    val isSuspicious: Boolean get() = riskScore >= 35
}

/**
 * Dedicated deterministic Anti-Cheat & Hack Inspection Engine ("DZ Sentinel Bot").
 * Analyzes player progression mathematics, currency ratios, vault integrity seals,
 * skin ownership, and extreme automation spikes.
 */
object AntiCheatBotEngine {

    fun inspectAccount(
        profile: PlayerProfile,
        checkLocalDevice: Boolean = false
    ): AccountInspectionResult {
        val findings = mutableListOf<AnomalyCode>()

        // 1. Impossible Gems-to-Progression ceiling check
        val maxPlausibleGems = 900L +
            profile.totalWins * 95L +
            profile.dailyStreakDay * 80L +
            profile.level * 50L
        if (profile.gems > maxPlausibleGems || profile.gems < 0L) {
            findings.add(AnomalyCode.HIGH_GEMS_ANOMALY)
        }

        // 2. Impossible Gold-to-Progression ceiling check
        val maxPlausibleGold = 3500L +
            profile.totalWins * 700L +
            profile.totalKills * 8L +
            profile.level * 350L
        if (profile.gold > maxPlausibleGold || profile.gold < 0L) {
            findings.add(AnomalyCode.HIGH_GOLD_ANOMALY)
        }

        // 3. Star sum consistency across all 5 Algerian heritage maps
        val computedStars = profile.casbahStars +
            profile.constantineStars +
            profile.timgadStars +
            profile.tassiliStars +
            profile.djurdjuraStars
        if (computedStars != profile.totalStars || profile.totalStars > 15L || profile.totalStars < 0L) {
            findings.add(AnomalyCode.STAR_SUM_MISMATCH)
        }

        // 4. Card level inflation vs progression (upgrading requires real gold & wins)
        val totalUpgradeSteps = (profile.archerCardLevel - 1L).coerceAtLeast(0L) +
            (profile.cannonCardLevel - 1L).coerceAtLeast(0L) +
            (profile.frostCardLevel - 1L).coerceAtLeast(0L) +
            (profile.lightningCardLevel - 1L).coerceAtLeast(0L)
        if (totalUpgradeSteps >= 10L && profile.totalWins < 3L && profile.level < 3L) {
            findings.add(AnomalyCode.CARD_LEVEL_INFLATION)
        }

        // 5. Unowned skin exploit check
        if (profile.equippedSkin != "classic" && !profile.ownedSkins.contains(profile.equippedSkin)) {
            findings.add(AnomalyCode.UNOWNED_SKIN_EXPLOIT)
        }

        // 6. Vault Seal / Encryption integrity check
        val hasProgress = profile.totalWins > 0L || profile.gold != 250L || profile.gems != 120L
        if (hasProgress && (profile.vaultSeal.isBlank() || profile.encryptedVault.isBlank())) {
            findings.add(AnomalyCode.VAULT_SEAL_ANOMALY)
        } else if (checkLocalDevice && !SecureVault.verifyProfileSeal(profile)) {
            findings.add(AnomalyCode.VAULT_SEAL_ANOMALY)
        }

        // 7. Extreme daily bot-farming spike
        if (profile.dailyKills > 2500L || profile.dailyWins > 120L) {
            findings.add(AnomalyCode.BOT_FARMING_SPIKE)
        }

        // 8. Optional local runtime tamper indicators (non-blocking)
        if (checkLocalDevice) {
            val testKeys = Build.TAGS?.contains("test-keys") == true
            val debugger = Debug.isDebuggerConnected()
            if (testKeys || debugger) {
                findings.add(AnomalyCode.DEVICE_DEBUG_TAMPER)
            }
        }

        val score = findings.sumOf { it.weight }.coerceIn(0, 100)
        return AccountInspectionResult(
            profile = profile,
            riskScore = score,
            findings = findings
        )
    }

    fun formatReasonSummary(findings: List<AnomalyCode>): String {
        if (findings.isEmpty()) return ""
        return findings.joinToString(", ") { it.name }.take(200)
    }
}
