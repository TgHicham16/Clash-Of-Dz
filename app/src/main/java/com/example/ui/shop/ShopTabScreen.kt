package com.example.ui.shop

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Castle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.RewardedAdLoadState
import com.example.billing.GemPack
import com.example.billing.PlayBillingStatus
import com.example.data.ALL_CASTLE_SKINS
import com.example.data.CastleSkinInfo
import com.example.data.PlayerProfile
import com.example.game.model.DefenseType
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.LightningViolet

@Composable
fun ShopTabScreen(
    profile: PlayerProfile,
    adLoadState: RewardedAdLoadState,
    adsWatchedToday: Int,
    billingStatus: PlayBillingStatus,
    gemPackPrices: Map<String, String>,
    storeProductsReady: Boolean,
    onWatchRewardedAd: () -> Unit,
    onRetryLoadAd: () -> Unit,
    onBuyGemPack: (GemPack) -> Unit,
    onUpgradeCard: (DefenseType) -> Unit,
    onBuyOrEquipSkin: (CastleSkinInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.shopScreenTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, null, tint = HeritageGold, modifier = Modifier.size(16.dp))
                                Text("${profile.gold}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Diamond, null, tint = FrostCyan, modifier = Modifier.size(16.dp))
                                Text("${profile.gems}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            item {
                RewardedAdShopCard(
                    adLoadState = adLoadState,
                    adsWatchedToday = adsWatchedToday,
                    onWatchAd = onWatchRewardedAd,
                    onRetryLoadAd = onRetryLoadAd
                )
            }

            item {
                GemRechargeShopSection(
                    billingStatus = billingStatus,
                    gemPackPrices = gemPackPrices,
                    storeProductsReady = storeProductsReady,
                    onBuyGemPack = onBuyGemPack
                )
            }

            item {
                Text(
                    text = strings.upgradeCardsHeader,
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(DefenseType.entries, key = { it.key }) { def ->
                val lvl = profile.cardLevelFor(def.key)
                val cost = lvl * 120L
                val maxed = lvl >= 5
                val accent = when (def) {
                    DefenseType.ARCHER -> CasbahCobalt
                    DefenseType.CANNON -> Color(0xFFC77D12)
                    DefenseType.FROST -> FrostCyan
                    DefenseType.LIGHTNING -> LightningViolet
                }
                val icon = when (def) {
                    DefenseType.ARCHER -> Icons.Rounded.Shield
                    DefenseType.CANNON -> Icons.Rounded.LocalFireDepartment
                    DefenseType.FROST -> Icons.Rounded.AcUnit
                    DefenseType.LIGHTNING -> Icons.Rounded.Bolt
                }
                val defName = strings.defenseName(def)

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = defName, tint = accent, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$defName • ${strings.levelOfFive(lvl)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.defenseRole(def)} • ${strings.powerBonus((lvl - 1) * 10)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (maxed) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AtlasEmerald.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = strings.maxLevelBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AtlasEmerald,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = { onUpgradeCard(def) },
                                enabled = profile.gold >= cost,
                                modifier = Modifier.testTag("shop_upgrade_${def.key}"),
                                colors = ButtonDefaults.buttonColors(containerColor = accent)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$cost")
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.castleSkinsHeader,
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(ALL_CASTLE_SKINS, key = { it.id }) { skin ->
                val owned = profile.ownedSkins.contains(skin.id)
                val equipped = profile.equippedSkin == skin.id
                val swatch = when (skin.id) {
                    "royal_gold" -> HeritageGold
                    "emerald_crescent" -> AtlasEmerald
                    "sahara_sunset" -> Color(0xFFD64B2F)
                    else -> CasbahCobalt
                }
                val sName = strings.skinName(skin.id)

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = if (equipped) BorderStroke(2.dp, HeritageGold) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(swatch),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Castle, contentDescription = sName, tint = Color.White, modifier = Modifier.size(28.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.skinSubtitle(skin.id),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        when {
                            equipped -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AtlasEmerald.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, null, tint = AtlasEmerald, modifier = Modifier.size(16.dp))
                                        Text(strings.equippedBadge, style = MaterialTheme.typography.labelMedium, color = AtlasEmerald)
                                    }
                                }
                            }
                            owned -> {
                                OutlinedButton(
                                    onClick = { onBuyOrEquipSkin(skin) },
                                    modifier = Modifier.testTag("equip_skin_${skin.id}")
                                ) {
                                    Text(strings.equipBtn)
                                }
                            }
                            else -> {
                                Button(
                                    onClick = { onBuyOrEquipSkin(skin) },
                                    enabled = profile.gems >= skin.gemPrice,
                                    modifier = Modifier.testTag("buy_skin_${skin.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CasbahCobalt)
                                ) {
                                    Icon(Icons.Rounded.Diamond, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${skin.gemPrice}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
