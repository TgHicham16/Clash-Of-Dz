package com.example.ui.global

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.NumidianHeroConfig
import com.example.data.PlayerProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.HeritageGold

/**
 * Upgradeable Algerian Heritage Hero modal ("Jugurtha • Numidian Knight").
 * Upgrading boosts Passive Tower Aura (+4%/level) and the Numidian Cavalry Charge Ultimate!
 */
@Composable
fun HeroUpgradeDialog(
    profile: PlayerProfile,
    onUpgradeHero: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    val currentLevel = profile.heroLevel.toInt().coerceIn(1, NumidianHeroConfig.MAX_LEVEL)
    val isMax = currentLevel >= NumidianHeroConfig.MAX_LEVEL
    val cost = NumidianHeroConfig.upgradeGoldCost(currentLevel)
    val canAfford = profile.gold >= cost

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hero_upgrade_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(2.dp, HeritageGold)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(HeritageGold, Color(0xFFB36B00)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MilitaryTech,
                                contentDescription = null,
                                tint = CasbahDeepNavy,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column {
                            Text(
                                text = NumidianHeroConfig.title(lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Lv.$currentLevel / ${NumidianHeroConfig.MAX_LEVEL}",
                                style = MaterialTheme.typography.labelLarge,
                                color = HeritageGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_hero_dialog_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                Spacer(Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { currentLevel.toFloat() / NumidianHeroConfig.MAX_LEVEL.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = HeritageGold,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroStatRow(
                            label = when (lang) {
                                AppLanguage.AR -> "هالة تقوية الأبراج (تلقائية)"
                                AppLanguage.FR -> "Aura des Tours (Passive)"
                                AppLanguage.ES -> "Aura de Torres (Pasiva)"
                                AppLanguage.EN -> "Passive Tower Aura"
                            },
                            value = "+${NumidianHeroConfig.passiveTowerBonusPercent(currentLevel)}%"
                        )
                        HeroStatRow(
                            label = when (lang) {
                                AppLanguage.AR -> "ضرر غارة فرسان نوميديا"
                                AppLanguage.FR -> "Dégâts Charge Numide"
                                AppLanguage.ES -> "Daño Carga Númida"
                                AppLanguage.EN -> "Cavalry Charge Damage"
                            },
                            value = "${NumidianHeroConfig.chargeDamage(currentLevel).toInt()} DMG"
                        )
                        HeroStatRow(
                            label = when (lang) {
                                AppLanguage.AR -> "ترميم القلعة عند الهجوم"
                                AppLanguage.FR -> "Soin de la Citadelle"
                                AppLanguage.ES -> "Curación de Fortaleza"
                                AppLanguage.EN -> "Castle Heal on Cast"
                            },
                            value = "+${NumidianHeroConfig.castleHealPercent(currentLevel)}% HP"
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.AR -> "تلميح: داخل المعركة اضغط على زر تبديل المهارة القصوى لاختيار «البطل» وإطلاق غارة فرسان نوميديا!"
                        AppLanguage.FR -> "Astuce : en combat, changez votre compétence ultime vers « Héros » pour lancer la Charge Numide !"
                        AppLanguage.ES -> "Consejo: en batalla, cambia la habilidad definitiva a «Héroe» para desatar la Carga Númida."
                        AppLanguage.EN -> "Tip: In battle, tap the Ultimate switch pill to select 'Hero' and unleash the Numidian Cavalry Charge!"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(16.dp))

                if (isMax) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HeritageGold.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.AR -> "🏆 البطل في أقصى مستوى أسطوري!"
                                AppLanguage.FR -> "🏆 Héros au niveau maximum légendaire !"
                                AppLanguage.ES -> "🏆 ¡Héroe al nivel máximo legendario!"
                                AppLanguage.EN -> "🏆 Hero at Maximum Legendary Level!"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = HeritageGold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onUpgradeHero,
                        enabled = canAfford,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upgrade_hero_confirm_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = HeritageGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.AR -> "تطوير إلى المستوى ${currentLevel + 1} ($cost ذهب)"
                                AppLanguage.FR -> "Améliorer Niv.${currentLevel + 1} ($cost Or)"
                                AppLanguage.ES -> "Mejorar Nv.${currentLevel + 1} ($cost Oro)"
                                AppLanguage.EN -> "Upgrade to Lv.${currentLevel + 1} ($cost Gold)"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = AtlasEmerald
        )
    }
}
