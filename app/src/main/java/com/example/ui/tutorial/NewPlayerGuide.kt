package com.example.ui.tutorial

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.model.GameState
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.ElixirMagenta
import com.example.ui.theme.HeritageGold

private data class GuideStep(
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun OptionalGuideWelcomeCard(
    onStartGuide: () -> Unit,
    onSkipGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("optional_guide_banner"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(HeritageGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = strings.newPlayerGuideBtn,
                        tint = Color(0xFF2A1B00),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.newToGameTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = strings.newToGameSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartGuide,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("start_optional_guide_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = CasbahCobalt)
                ) {
                    Text(strings.showGuideBtn)
                }
                OutlinedButton(
                    onClick = onSkipGuide,
                    modifier = Modifier.testTag("skip_optional_guide_button")
                ) {
                    Text(strings.skipBtn)
                }
            }
        }
    }
}

@Composable
fun NewPlayerGuideDialog(
    onDismiss: () -> Unit,
    onComplete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val steps = remember(strings.language) {
        listOf(
            GuideStep(strings.guideStep1Title, strings.guideStep1Body, Icons.Rounded.Shield, CasbahCobalt),
            GuideStep(strings.guideStep2Title, strings.guideStep2Body, Icons.Rounded.Bolt, ElixirMagenta),
            GuideStep(strings.guideStep3Title, strings.guideStep3Body, Icons.Rounded.AutoAwesome, HeritageGold),
            GuideStep(strings.guideStep4Title, strings.guideStep4Body, Icons.Rounded.Upgrade, AtlasEmerald)
        )
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    val current = steps[stepIndex]

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.testTag("new_player_guide_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.guideDialogHeader,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("dialog_skip_guide_button")
                    ) {
                        Text(strings.skipAllBtn)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(current.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = current.icon,
                        contentDescription = current.title,
                        tint = current.accent,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = current.title,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = current.body,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .size(if (idx == stepIndex) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == stepIndex) current.accent
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex-- },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.prevBtn)
                        }
                    }
                    Button(
                        onClick = {
                            if (stepIndex < steps.lastIndex) {
                                stepIndex++
                            } else {
                                onComplete()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guide_next_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = current.accent)
                    ) {
                        Text(if (stepIndex < steps.lastIndex) strings.nextBtn else strings.gotItStartBtn)
                    }
                }
            }
        }
    }
}

@Composable
fun InBattleOptionalCoachPill(
    placedDefenseCount: Int,
    upgradedDefenseCount: Int,
    ultimateUsedCount: Int,
    hasAirdrops: Boolean,
    ultimateReady: Boolean,
    doubleEnergyActive: Boolean,
    hasEnoughEnergyForTower: Boolean,
    onHideTips: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tipText = remember(
        strings.language,
        placedDefenseCount,
        upgradedDefenseCount,
        ultimateUsedCount,
        hasAirdrops,
        ultimateReady,
        doubleEnergyActive,
        hasEnoughEnergyForTower
    ) {
        when {
            hasAirdrops -> strings.tipAirdrop
            ultimateReady && ultimateUsedCount == 0 -> strings.tipUltimate
            placedDefenseCount == 0 -> strings.tipPlaceFirst
            placedDefenseCount == 1 && hasEnoughEnergyForTower -> strings.tipPlaceSecondOrUpgrade
            upgradedDefenseCount == 0 && hasEnoughEnergyForTower -> strings.tipUpgradeOrSell
            doubleEnergyActive -> strings.tipDoubleEnergy
            else -> null
        }
    } ?: return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("battle_optional_coach_pill"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xEE10273D),
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = strings.newPlayerGuideBtn,
                tint = Color(0xFFFFD86B),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = tipText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onHideTips,
                modifier = Modifier.testTag("hide_battle_tips_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.skipBtn,
                    tint = Color(0xFFB5C7D8),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
