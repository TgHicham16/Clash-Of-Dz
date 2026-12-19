package com.example.ui.battle

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.BattleSfxType
import com.example.audio.BattleSoundEffects
import com.example.data.PlayerProfile
import com.example.game.model.BannerEvent
import com.example.game.model.BattlePhase
import com.example.game.model.DefenseType
import com.example.game.model.UltimateSkillType
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.ElixirMagenta
import com.example.ui.theme.EnemyCoralRed
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.LightningViolet
import com.example.ui.tutorial.InBattleOptionalCoachPill
import com.example.viewmodel.BattleViewModel
import com.example.viewmodel.SelectedDefenseHud

@Composable
fun BattleScreen(
    battleViewModel: BattleViewModel,
    profile: PlayerProfile,
    musicEnabled: Boolean,
    onToggleMusic: () -> Unit,
    battleSoundEffects: BattleSoundEffects,
    onBattleFinished: (won: Boolean, stars: Int, kills: Int, castleHpPercent: Int, gold: Int, gems: Int, waveReached: Int) -> Unit,
    onRescueCastleRequested: (onSuccess: () -> Unit) -> Unit,
    onReplayBattle: () -> Unit,
    onExitBattle: () -> Unit
) {
    val strings = LocalAppStrings.current
    val uiState by battleViewModel.uiState.collectAsStateWithLifecycle()
    // Held as State<GameState> without reading .value here so 60fps ticks NEVER recompose BattleScreen!
    val liveFrameState = battleViewModel.frameState.collectAsStateWithLifecycle()
    val hud = uiState.hud
    val lifecycleOwner = LocalLifecycleOwner.current

    // Lightweight battle SFX triggers driven by coarse HUD counters
    LaunchedEffect(hud.placedDefenseCount) {
        if (hud.placedDefenseCount > 0) battleSoundEffects.play(BattleSfxType.TOWER_PLACE)
    }
    LaunchedEffect(hud.upgradedDefenseCount) {
        if (hud.upgradedDefenseCount > 0) battleSoundEffects.play(BattleSfxType.TOWER_UPGRADE)
    }
    LaunchedEffect(hud.totalKills) {
        if (hud.totalKills > 0) battleSoundEffects.play(BattleSfxType.ENEMY_HIT)
    }
    LaunchedEffect(hud.ultimateUsedCount) {
        if (hud.ultimateUsedCount > 0) battleSoundEffects.play(BattleSfxType.ULTIMATE_CAST)
    }
    LaunchedEffect(hud.phase) {
        when (hud.phase) {
            BattlePhase.VICTORY -> battleSoundEffects.play(BattleSfxType.VICTORY)
            BattlePhase.DEFEAT -> battleSoundEffects.play(BattleSfxType.DEFEAT)
            else -> Unit
        }
    }

    // Automatically pause battle if the app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                battleViewModel.togglePause(true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val submitDefeatIfNeeded: () -> Unit = {
        if (hud.phase == BattlePhase.DEFEAT && !uiState.rewardsSubmitted) {
            battleViewModel.markRewardsSubmitted()
            onBattleFinished(
                false,
                0,
                hud.totalKills,
                0,
                uiState.earnedGold,
                if (hud.map.isEndless) uiState.earnedGems else 0,
                hud.waveNumber
            )
        }
    }

    LaunchedEffect(hud.phase, uiState.rewardsSubmitted) {
        if (hud.phase == BattlePhase.VICTORY && !uiState.rewardsSubmitted) {
            battleViewModel.markRewardsSubmitted()
            onBattleFinished(
                true,
                hud.calculatedStars,
                hud.totalKills,
                hud.castleHpPercent,
                uiState.earnedGold,
                uiState.earnedGems,
                hud.waveNumber
            )
        }
    }

    BackHandler {
        if (hud.phase == BattlePhase.RUNNING) {
            battleViewModel.togglePause(true)
        } else if (hud.phase == BattlePhase.PAUSED) {
            battleViewModel.togglePause(false)
        } else {
            submitDefeatIfNeeded()
            onExitBattle()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CasbahDeepNavy)
    ) {
        BattleTopHud(
            isEndless = hud.map.isEndless,
            waveNumber = hud.waveNumber,
            remainingSecInt = hud.remainingSecInt,
            doubleEnergy = hud.doubleEnergyActive,
            castleHp = hud.castleHp,
            maxCastleHp = hud.maxCastleHp,
            gold = profile.gold,
            gems = profile.gems,
            tipsVisible = uiState.showOptionalTips,
            musicEnabled = musicEnabled,
            onToggleMusic = onToggleMusic,
            onToggleTips = { battleViewModel.setOptionalTipsVisible(!uiState.showOptionalTips) },
            onPauseClick = { battleViewModel.togglePause(true) }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            BattleCanvas(
                map = hud.map,
                gameStateProvider = { liveFrameState.value },
                selectedCard = uiState.selectedCard,
                selectedSlotId = uiState.selectedSlotId,
                equippedSkin = profile.equippedSkin,
                pulseEmptySlots = uiState.showOptionalTips && hud.placedDefenseCount == 0,
                onTapPoint = { pt -> battleViewModel.onBattlefieldTap(pt) }
            )

            val bannerText = hud.bannerEvent?.let { bannerTextFor(it, strings) }
            androidx.compose.animation.AnimatedVisibility(
                visible = bannerText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (hud.doubleEnergyActive) Color(0xEED638B5) else Color(0xEE112B44),
                    border = BorderStroke(1.5.dp, HeritageGold)
                ) {
                    Text(
                        text = bannerText.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (uiState.showOptionalTips && hud.phase == BattlePhase.RUNNING) {
                InBattleOptionalCoachPill(
                    placedDefenseCount = hud.placedDefenseCount,
                    upgradedDefenseCount = hud.upgradedDefenseCount,
                    ultimateUsedCount = hud.ultimateUsedCount,
                    hasAirdrops = hud.hasAirdrops,
                    ultimateReady = hud.ultimateChargeInt >= 100,
                    doubleEnergyActive = hud.doubleEnergyActive,
                    hasEnoughEnergyForTower = hud.energy >= 3f,
                    onHideTips = { battleViewModel.setOptionalTipsVisible(false) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (uiState.selectedSlotId != null) 84.dp else 8.dp)
                )
            }

            val selectedDefense = hud.selectedDefense
            if (selectedDefense != null && hud.phase == BattlePhase.RUNNING) {
                DefenseActionPopupBar(
                    defense = selectedDefense,
                    currentEnergy = hud.energy,
                    onUpgrade = { battleViewModel.upgradeSelectedDefense() },
                    onSell = { battleViewModel.sellSelectedDefense() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        BattleBottomDeck(
            energy = hud.energy,
            maxEnergy = hud.maxEnergy,
            doubleEnergy = hud.doubleEnergyActive,
            selectedCard = uiState.selectedCard,
            ultimateChargeInt = hud.ultimateChargeInt,
            selectedUltimate = uiState.selectedUltimate,
            onSelectCard = { battleViewModel.selectCard(it) },
            onTriggerUltimate = { battleViewModel.triggerUltimate() },
            onSwitchUltimate = { battleViewModel.toggleUltimateType() }
        )
    }

    if (hud.phase == BattlePhase.PAUSED) {
        Dialog(onDismissRequest = { battleViewModel.togglePause(false) }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.testTag("pause_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.pauseTitle,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = strings.waveSubtitle(strings.mapName(hud.map.id), hud.waveNumber),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { battleViewModel.togglePause(false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resume_battle_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.resumeBattle)
                    }
                    OutlinedButton(
                        onClick = onReplayBattle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.replayStage)
                    }
                    OutlinedButton(
                        onClick = onExitBattle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exit_battle_button")
                    ) {
                        Text(strings.returnToMaps)
                    }
                }
            }
        }
    }

    if (hud.phase == BattlePhase.VICTORY || hud.phase == BattlePhase.DEFEAT) {
        val isVictory = hud.phase == BattlePhase.VICTORY
        Dialog(onDismissRequest = {}) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, if (isVictory) HeritageGold else EnemyCoralRed),
                modifier = Modifier.testTag("battle_result_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isVictory) strings.victoryTitle else strings.defeatTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (isVictory) AtlasEmerald else EnemyCoralRed
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.mapName(hud.map.id),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(14.dp))

                    if (hud.map.isEndless) {
                        val endlessWaveBanner = when (strings.language) {
                            AppLanguage.AR -> "صمدت حتى الموجة ${hud.waveNumber}!"
                            AppLanguage.FR -> "Vague ${hud.waveNumber} atteinte !"
                            AppLanguage.ES -> "¡Oleada ${hud.waveNumber} alcanzada!"
                            AppLanguage.EN -> "Reached Wave ${hud.waveNumber}!"
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HeritageGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, HeritageGold)
                        ) {
                            Text(
                                text = "∞ $endlessWaveBanner",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = HeritageGold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val earned = hud.calculatedStars
                            for (i in 1..3) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "${strings.statStars} $i",
                                    tint = if (i <= earned) HeritageGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ResultStatChip(strings.statKills, "${hud.totalKills}")
                        if (hud.map.isEndless) {
                            ResultStatChip(
                                when (strings.language) {
                                    AppLanguage.AR -> "الموجة"
                                    AppLanguage.FR -> "Vague"
                                    AppLanguage.ES -> "Oleada"
                                    AppLanguage.EN -> "Wave"
                                },
                                "${hud.waveNumber}"
                            )
                        } else {
                            ResultStatChip(strings.statCastleHp, "${hud.castleHpPercent}%")
                        }
                        if (uiState.earnedGold > 0) {
                            ResultStatChip(strings.statGold, "+${uiState.earnedGold}")
                        }
                        if ((isVictory || hud.map.isEndless) && uiState.earnedGems > 0) {
                            ResultStatChip(strings.statGems, "+${uiState.earnedGems}")
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    if (!isVictory && !hud.rescueUsed) {
                        Button(
                            onClick = {
                                onRescueCastleRequested {
                                    battleViewModel.rescueCastleAfterGemSpend()
                                }
                            },
                            enabled = profile.gems >= 20L,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("rescue_castle_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElixirMagenta)
                        ) {
                            Icon(Icons.Rounded.Diamond, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (profile.gems >= 20L) strings.rescueCastleBtn
                                else strings.needGemsForRescue
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                submitDefeatIfNeeded()
                                onExitBattle()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("result_exit_button")
                        ) {
                            Text(strings.mapsBtn)
                        }
                        Button(
                            onClick = {
                                submitDefeatIfNeeded()
                                onReplayBattle()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("result_replay_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = CasbahCobalt)
                        ) {
                            Text(if (isVictory) strings.playAgainBtn else strings.tryAgainBtn)
                        }
                    }
                }
            }
        }
    }
}

private fun bannerTextFor(event: BannerEvent, strings: AppStrings): String = when (event) {
    BannerEvent.DOUBLE_ENERGY -> strings.bannerDoubleEnergy
    BannerEvent.BOSS_SPAWNED -> strings.bannerBossSpawned
    BannerEvent.AIRDROP_ENERGY -> strings.bannerAirdropEnergy
    BannerEvent.AIRDROP_BOMB -> strings.bannerAirdropBomb
    BannerEvent.COLLECTED_ENERGY -> strings.bannerCollectedEnergy
    BannerEvent.BOMB_EXPLODED -> strings.bannerBombExploded
    BannerEvent.METEOR_SHOWER -> strings.bannerMeteorShower
    BannerEvent.ARENA_FROZEN -> strings.bannerArenaFrozen
    BannerEvent.CASTLE_RESCUED -> strings.bannerCastleRescued
    BannerEvent.NUMIDIAN_CHARGE -> when (strings.language) {
        AppLanguage.AR -> "⚔️ هجوم فرسان نوميديا! تراجع الأعداء وتعافي القلعة!"
        AppLanguage.FR -> "⚔️ Charge Numide ! Ennemis repoussés et Citadelle soignée !"
        AppLanguage.ES -> "⚔️ ¡Carga Númida! ¡Enemigos repelidos y Ciudadela curada!"
        AppLanguage.EN -> "⚔️ Numidian Cavalry Charge! Enemies pushed back & Castle healed!"
    }
}

@Composable
private fun ResultStatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BattleTopHud(
    isEndless: Boolean,
    waveNumber: Int,
    remainingSecInt: Int,
    doubleEnergy: Boolean,
    castleHp: Int,
    maxCastleHp: Int,
    gold: Long,
    gems: Long,
    tipsVisible: Boolean,
    musicEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onToggleTips: () -> Unit,
    onPauseClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val mins = remainingSecInt / 60
    val secs = remainingSecInt % 60
    val timeFormatted = if (isEndless) "∞ W$waveNumber" else "%d:%02d".format(mins, secs)

    Surface(
        color = CasbahDeepNavy,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = when {
                    isEndless -> Color(0xFF4A2574)
                    doubleEnergy -> EnemyCoralRed
                    else -> Color(0xFF1A3A57)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isEndless) Icons.Rounded.Whatshot else Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (isEndless) HeritageGold else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = timeFormatted,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                    if (doubleEnergy) {
                        Text(
                            text = "×2",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFE082)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1A3A57))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = strings.statCastleHp,
                    tint = EnemyCoralRed,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "$castleHp/$maxCastleHp",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.MonetizationOn,
                        contentDescription = strings.statGold,
                        tint = HeritageGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "$gold",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFFE082)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Diamond,
                        contentDescription = strings.statGems,
                        tint = FrostCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "$gems",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFB3F0FF)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleMusic,
                    modifier = Modifier.testTag("battle_music_toggle_button")
                ) {
                    Icon(
                        imageVector = if (musicEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = "Toggle game music",
                        tint = if (musicEnabled) Color(0xFF4AF2AF) else Color(0xFF8AA5BA),
                        modifier = Modifier.size(21.dp)
                    )
                }
                IconButton(
                    onClick = onToggleTips,
                    modifier = Modifier.testTag("toggle_battle_tips_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = strings.newPlayerGuideBtn,
                        tint = if (tipsVisible) HeritageGold else Color(0xFF8AA5BA),
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier.testTag("pause_battle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = strings.pauseTitle,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DefenseActionPopupBar(
    defense: SelectedDefenseHud,
    currentEnergy: Float,
    onUpgrade: () -> Unit,
    onSell: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val upgradeCost = defense.type.upgradeCostFor(defense.level)
    val canUpgrade = defense.level < 3 && currentEnergy >= upgradeCost
    val refund = (defense.totalInvestedEnergy * 0.5f).toInt().coerceAtLeast(1)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("defense_action_bar"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF2122A42),
        border = BorderStroke(1.5.dp, HeritageGold)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.defenseName(defense.type)} • ${strings.levelPrefix(defense.level)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = strings.defenseRole(defense.type),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB5C7D8)
                )
            }
            if (defense.level < 3) {
                Button(
                    onClick = onUpgrade,
                    enabled = canUpgrade,
                    modifier = Modifier.testTag("upgrade_defense_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald)
                ) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.upgradeBtn(upgradeCost))
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HeritageGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = strings.maxLevelBadge,
                        style = MaterialTheme.typography.labelMedium,
                        color = HeritageGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            OutlinedButton(
                onClick = onSell,
                modifier = Modifier.testTag("sell_defense_button"),
                border = BorderStroke(1.dp, EnemyCoralRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF9A91))
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("+$refund")
            }
        }
    }
}

@Composable
private fun BattleBottomDeck(
    energy: Float,
    maxEnergy: Float,
    doubleEnergy: Boolean,
    selectedCard: DefenseType,
    ultimateChargeInt: Int,
    selectedUltimate: UltimateSkillType,
    onSelectCard: (DefenseType) -> Unit,
    onTriggerUltimate: () -> Unit,
    onSwitchUltimate: () -> Unit
) {
    val strings = LocalAppStrings.current
    val animatedEnergyProgress by animateFloatAsState(
        targetValue = (energy / maxEnergy).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120),
        label = "elixir_bar_progress"
    )
    Surface(
        color = Color(0xFF0C1D2E),
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(ElixirMagenta, Color(0xFF8E24AA)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${energy.toInt()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    LinearProgressIndicator(
                        progress = { animatedEnergyProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = if (doubleEnergy) HeritageGold else ElixirMagenta,
                        trackColor = Color(0xFF1F3852)
                    )
                }
                if (doubleEnergy) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = HeritageGold
                    ) {
                        Text(
                            text = strings.energyX2Badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2B1C00),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DefenseType.entries.forEach { type ->
                    val affordable = energy >= type.buildCost
                    val isSelected = selectedCard == type
                    DefenseDeckCard(
                        type = type,
                        affordable = affordable,
                        selected = isSelected,
                        onClick = { onSelectCard(type) },
                        modifier = Modifier.weight(1f)
                    )
                }

                val ultReady = ultimateChargeInt >= 100
                val ultColor = when (selectedUltimate) {
                    UltimateSkillType.METEOR_SHOWER -> Color(0xFFE65100)
                    UltimateSkillType.FREEZE_SCREEN -> FrostCyan
                    UltimateSkillType.NUMIDIAN_CHARGE -> Color(0xFFC98A14)
                }
                val ultIcon = when (selectedUltimate) {
                    UltimateSkillType.METEOR_SHOWER -> Icons.Rounded.Whatshot
                    UltimateSkillType.FREEZE_SCREEN -> Icons.Rounded.AcUnit
                    UltimateSkillType.NUMIDIAN_CHARGE -> Icons.Rounded.MilitaryTech
                }
                val ultShortLabel = when (selectedUltimate) {
                    UltimateSkillType.METEOR_SHOWER -> strings.meteorShort
                    UltimateSkillType.FREEZE_SCREEN -> strings.freezeShort
                    UltimateSkillType.NUMIDIAN_CHARGE -> when (strings.language) {
                        AppLanguage.AR -> "البطل"
                        AppLanguage.FR -> "Héros"
                        AppLanguage.ES -> "Héroe"
                        AppLanguage.EN -> "Hero"
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(68.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (ultReady) ultColor else Color(0xFF1A3147))
                            .border(
                                width = if (ultReady) 2.5.dp else 1.dp,
                                color = if (ultReady) HeritageGold else Color(0xFF3E5A75),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable(enabled = ultReady, onClick = onTriggerUltimate)
                            .testTag("ultimate_skill_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = ultIcon,
                                contentDescription = strings.ultimateName(selectedUltimate),
                                tint = if (ultReady) Color.White else Color(0xFF8AA5BA),
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "$ultimateChargeInt%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ultReady) Color(0xFFFFF59D) else Color(0xFF9EB4C7),
                                fontSize = 10.sp
                            )
                        }
                    }
                    Surface(
                        onClick = onSwitchUltimate,
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF183148),
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .testTag("switch_ultimate_button")
                    ) {
                        Text(
                            text = ultShortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCDE6F7),
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DefenseDeckCard(
    type: DefenseType,
    affordable: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val (accent, icon) = when (type) {
        DefenseType.ARCHER -> CasbahCobalt to Icons.Rounded.Shield
        DefenseType.CANNON -> Color(0xFFC77D12) to Icons.Rounded.LocalFireDepartment
        DefenseType.FROST -> FrostCyan to Icons.Rounded.AcUnit
        DefenseType.LIGHTNING -> LightningViolet to Icons.Rounded.Bolt
    }
    val defName = strings.defenseName(type)

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(76.dp)
            .testTag("defense_card_${type.key}"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else Color(0xFF152D44),
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = when {
                selected -> HeritageGold
                affordable -> accent.copy(alpha = 0.7f)
                else -> Color(0xFF2F475E)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (affordable) ElixirMagenta else Color(0xFF3E4E5E)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${type.buildCost}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontSize = 10.sp
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = defName,
                    tint = if (affordable) Color.White else Color(0xFF7B93A8),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = defName,
                style = MaterialTheme.typography.labelSmall,
                color = if (affordable) Color.White else Color(0xFF8AA5BA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (type.canHitAir) strings.groundAndAir else strings.groundOnly,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color(0xFFFFF3C4) else Color(0xFF9EB4C7),
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}
