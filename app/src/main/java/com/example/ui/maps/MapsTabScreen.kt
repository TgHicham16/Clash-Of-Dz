package com.example.ui.maps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HeritageCodexCatalog
import com.example.data.PlayerProfile
import com.example.data.WorldCountries
import com.example.game.maps.AlgerianMaps
import com.example.game.model.MapConfig
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.LightningViolet
import com.example.ui.tutorial.OptionalGuideWelcomeCard

@Composable
fun MapsTabScreen(
    profile: PlayerProfile,
    musicEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onPlayMap: (MapConfig) -> Unit,
    onOpenGuide: () -> Unit,
    onSkipGuide: () -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onOpenCodex: () -> Unit = {},
    onOpenHero: () -> Unit = {},
    onOpenClans: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    val claimableCodexCount = HeritageCodexCatalog.entries.count { entry ->
        profile.totalStars >= entry.unlockStarsRequired.toLong() && entry.id !in profile.claimedCodexIds
    }
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(175.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_casbah_1797541492064),
                            contentDescription = "Clash of DZ Hero",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x440E2338), Color(0xDD0E2338))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CurrencyPill(
                                        icon = Icons.Rounded.MonetizationOn,
                                        tint = HeritageGold,
                                        value = "${profile.gold}"
                                    )
                                    CurrencyPill(
                                        icon = Icons.Rounded.Diamond,
                                        tint = FrostCyan,
                                        value = "${profile.gems}"
                                    )
                                    CurrencyPill(
                                        icon = Icons.Rounded.Star,
                                        tint = HeritageGold,
                                        value = "${profile.totalStars}/15"
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = onToggleMusic,
                                        modifier = Modifier.testTag("home_music_toggle_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xAA0E2338)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (musicEnabled) {
                                                    Icons.AutoMirrored.Rounded.VolumeUp
                                                } else {
                                                    Icons.AutoMirrored.Rounded.VolumeOff
                                                },
                                                contentDescription = "Toggle game music",
                                                tint = if (musicEnabled) Color(0xFF4AF2AF) else Color(0xFFA0B5C7),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = onOpenGuide,
                                        modifier = Modifier.testTag("home_open_guide_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xAA0E2338)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.HelpOutline,
                                                contentDescription = strings.newPlayerGuideBtn,
                                                tint = HeritageGold,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column {
                                Text(
                                    text = "${WorldCountries.flagFor(profile.countryCode)} ${strings.welcomeCommander(profile.displayName)}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.levelAndChooseMap(profile.level),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFFFE59E)
                                )
                            }
                        }
                    }
                }
            }

            if (!profile.tutorialCompleted) {
                item {
                    OptionalGuideWelcomeCard(
                        onStartGuide = onOpenGuide,
                        onSkipGuide = onSkipGuide
                    )
                }
            }

            // Global Command Strip: Leaderboard, Heritage Codex, Numidian Hero, Clans
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlobalFeatureTile(
                        icon = Icons.Rounded.EmojiEvents,
                        tint = HeritageGold,
                        label = when (lang) {
                            AppLanguage.AR -> "الترتيب"
                            AppLanguage.FR -> "Rang"
                            AppLanguage.ES -> "Ranking"
                            AppLanguage.EN -> "Rankings"
                        },
                        badge = WorldCountries.flagFor(profile.countryCode),
                        onClick = onOpenLeaderboard,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_leaderboard_tile")
                    )
                    GlobalFeatureTile(
                        icon = Icons.Rounded.AutoStories,
                        tint = AtlasEmerald,
                        label = when (lang) {
                            AppLanguage.AR -> "التراث"
                            AppLanguage.FR -> "Codex"
                            AppLanguage.ES -> "Códice"
                            AppLanguage.EN -> "Codex"
                        },
                        badge = if (claimableCodexCount > 0) "+${claimableCodexCount * 10}💎" else "${profile.claimedCodexIds.size}/5",
                        onClick = onOpenCodex,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_codex_tile")
                    )
                    GlobalFeatureTile(
                        icon = Icons.Rounded.MilitaryTech,
                        tint = Color(0xFFD98E04),
                        label = when (lang) {
                            AppLanguage.AR -> "البطل"
                            AppLanguage.FR -> "Héros"
                            AppLanguage.ES -> "Héroe"
                            AppLanguage.EN -> "Hero"
                        },
                        badge = "Lv.${profile.heroLevel}",
                        onClick = onOpenHero,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_hero_tile")
                    )
                    GlobalFeatureTile(
                        icon = Icons.Rounded.Shield,
                        tint = CasbahCobalt,
                        label = when (lang) {
                            AppLanguage.AR -> "القبائل"
                            AppLanguage.FR -> "Clans"
                            AppLanguage.ES -> "Clanes"
                            AppLanguage.EN -> "Clans"
                        },
                        badge = if (profile.clanName.isNotBlank()) "✓" else "+",
                        onClick = onOpenClans,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_clans_tile")
                    )
                }
            }

            // Endless Survival Citadel Mode Card
            item {
                EndlessSurvivalBannerCard(
                    bestWave = profile.bestEndlessWave,
                    lang = lang,
                    onPlayEndless = { onPlayMap(AlgerianMaps.endlessCitadel) }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.heritageMapsTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = strings.fiveArenasBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            items(AlgerianMaps.all, key = { it.id }) { map ->
                val earnedStars = profile.starsForMap(map.id)
                val unlocked = profile.totalStars >= map.unlockStarsRequired
                AlgerianMapCard(
                    map = map,
                    earnedStars = earnedStars,
                    unlocked = unlocked,
                    onPlay = { onPlayMap(map) }
                )
            }
        }
    }
}

@Composable
private fun CurrencyPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xBB0E2338)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun AlgerianMapCard(
    map: MapConfig,
    earnedStars: Int,
    unlocked: Boolean,
    onPlay: () -> Unit
) {
    val strings = LocalAppStrings.current
    val accentColor = when (map.id) {
        "casbah" -> CasbahCobalt
        "constantine" -> Color(0xFF7D5A3C)
        "timgad" -> Color(0xFFB58024)
        "tassili" -> Color(0xFFD16D27)
        else -> Color(0xFF237A5B)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.5.dp,
            if (unlocked) accentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_card_${map.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = strings.mapRegion(map.id),
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.mapName(map.id),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "${strings.statStars} $i",
                            tint = if (i <= earnedStars) HeritageGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.mapSubtitle(map.id),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = strings.mapModifier(map.id),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = strings.rewardPreview(map.baseRewardGold, map.baseRewardGems),
                        style = MaterialTheme.typography.labelSmall,
                        color = AtlasEmerald
                    )
                }

                if (unlocked) {
                    Button(
                        onClick = onPlay,
                        modifier = Modifier.testTag("play_map_${map.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.startBattle)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CasbahDeepNavy.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = strings.needsStars(map.unlockStarsRequired),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.needsStars(map.unlockStarsRequired),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalFeatureTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    badge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = tint.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = tint,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun EndlessSurvivalBannerCard(
    bestWave: Long,
    lang: AppLanguage,
    onPlayEndless: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1636)),
        border = BorderStroke(1.5.dp, HeritageGold.copy(alpha = 0.8f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("endless_survival_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF28194A), Color(0xFF142B44))
                    )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Whatshot,
                        contentDescription = null,
                        tint = HeritageGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when (lang) {
                            AppLanguage.AR -> "وضع البقاء اللانهائي"
                            AppLanguage.FR -> "Mode Survie Infinie"
                            AppLanguage.ES -> "Supervivencia Infinita"
                            AppLanguage.EN -> "Endless Survival Mode"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.AR -> "موجات لا تنتهي وزعيم كل 3 موجات • أفضل رقم: الموجة $bestWave"
                        AppLanguage.FR -> "Vagues infinies & Boss chaque 3 vagues • Record : Vague $bestWave"
                        AppLanguage.ES -> "Oleadas infinitas y Jefes cada 3 • Récord: Oleada $bestWave"
                        AppLanguage.EN -> "Infinite waves & Boss every 3 waves • Best: Wave $bestWave"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD7E2F0)
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onPlayEndless,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LightningViolet),
                modifier = Modifier.testTag("play_endless_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(3.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.AR -> "انطلق"
                        AppLanguage.FR -> "Jouer"
                        AppLanguage.ES -> "Jugar"
                        AppLanguage.EN -> "Play"
                    },
                    color = Color.White
                )
            }
        }
    }
}

