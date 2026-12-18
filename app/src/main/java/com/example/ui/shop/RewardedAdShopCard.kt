package com.example.ui.shop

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
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ads.RewardedAdLoadState
import com.example.ads.RewardedAdManager
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HeritageGold

@Composable
fun RewardedAdShopCard(
    adLoadState: RewardedAdLoadState,
    adsWatchedToday: Int,
    onWatchAd: () -> Unit,
    onRetryLoadAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppStrings.current.language
    val maxAds = RewardedAdManager.MAX_DAILY_ADS
    val rewardGems = RewardedAdManager.REWARD_GEMS_PER_AD
    val clampedWatched = adsWatchedToday.coerceIn(0, maxAds)
    val limitReached = clampedWatched >= maxAds

    val badgeLabel = when (lang) {
        AppLanguage.AR -> "إعلانات Google بمكافأة"
        AppLanguage.EN -> "Google Rewarded Ads"
        AppLanguage.FR -> "Pubs Google récompensées"
        AppLanguage.ES -> "Anuncios Google con recompensa"
    }
    val title = when (lang) {
        AppLanguage.AR -> "جواهر مجانية مقابل إعلان قصير"
        AppLanguage.EN -> "Free Gems for a Short Ad"
        AppLanguage.FR -> "Gemmes gratuites via courte pub"
        AppLanguage.ES -> "Gemas gratis por anuncio corto"
    }
    val subtitle = when (lang) {
        AppLanguage.AR -> "شاهد إعلان فيديو قصير بالكامل واحصل فوراً على +$rewardGems جوهرة في خزينتك."
        AppLanguage.EN -> "Watch a short video ad completely to receive +$rewardGems Gems directly in your vault."
        AppLanguage.FR -> "Regardez une courte vidéo en entier pour recevoir +$rewardGems gemmes immédiatement."
        AppLanguage.ES -> "Mira un anuncio corto completo para recibir +$rewardGems gemas al instante."
    }
    val dailyCounterLabel = when (lang) {
        AppLanguage.AR -> "الإعلانات اليومية: $clampedWatched / $maxAds"
        AppLanguage.EN -> "Daily Ads: $clampedWatched / $maxAds"
        AppLanguage.FR -> "Pubs du jour : $clampedWatched / $maxAds"
        AppLanguage.ES -> "Anuncios diarios: $clampedWatched / $maxAds"
    }
    val watchBtnLabel = when (lang) {
        AppLanguage.AR -> "شاهد إعلان (+$rewardGems جوهرة)"
        AppLanguage.EN -> "Watch Ad (+$rewardGems Gems)"
        AppLanguage.FR -> "Voir la pub (+$rewardGems gemmes)"
        AppLanguage.ES -> "Ver anuncio (+$rewardGems gemas)"
    }
    val loadingLabel = when (lang) {
        AppLanguage.AR -> "جاري تجهيز الإعلان..."
        AppLanguage.EN -> "Preparing short ad..."
        AppLanguage.FR -> "Chargement de la pub..."
        AppLanguage.ES -> "Cargando anuncio..."
    }
    val retryLabel = when (lang) {
        AppLanguage.AR -> "إعادة تحميل الإعلان"
        AppLanguage.EN -> "Load Short Ad"
        AppLanguage.FR -> "Charger une pub"
        AppLanguage.ES -> "Cargar anuncio"
    }
    val limitReachedLabel = when (lang) {
        AppLanguage.AR -> "اكتمل الحد اليومي ($maxAds/$maxAds) • عد غداً!"
        AppLanguage.EN -> "Daily limit reached ($maxAds/$maxAds) • Come back tomorrow!"
        AppLanguage.FR -> "Limite du jour atteinte ($maxAds/$maxAds) • Revenez demain !"
        AppLanguage.ES -> "Límite diario alcanzado ($maxAds/$maxAds) • ¡Vuelve mañana!"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rewarded_ad_shop_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CasbahDeepNavy),
        border = BorderStroke(1.5.dp, HeritageGold)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(CasbahDeepNavy, Color(0xFF15324D))
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = HeritageGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, HeritageGold.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OndemandVideo,
                            contentDescription = badgeLabel,
                            tint = HeritageGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = HeritageGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FrostCyan.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, FrostCyan.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Diamond,
                            contentDescription = null,
                            tint = FrostCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "+$rewardGems",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(FrostCyan.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Diamond,
                        contentDescription = title,
                        tint = FrostCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCDE1F2)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dailyCounterLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD6E7F5)
                    )
                    Text(
                        text = "${((maxAds - clampedWatched) * rewardGems)} 💎",
                        style = MaterialTheme.typography.labelMedium,
                        color = HeritageGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { clampedWatched.toFloat() / maxAds.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = HeritageGold,
                    trackColor = Color(0xFF23415C)
                )
            }

            when {
                limitReached -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rewarded_ad_limit_reached_button")
                    ) {
                        Text(limitReachedLabel)
                    }
                }
                adLoadState == RewardedAdLoadState.LOADING || adLoadState == RewardedAdLoadState.SHOWING -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = Color(0xFF24435E),
                            disabledContentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rewarded_ad_loading_button")
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = HeritageGold
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(loadingLabel)
                    }
                }
                adLoadState == RewardedAdLoadState.READY -> {
                    Button(
                        onClick = onWatchAd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AtlasEmerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watch_rewarded_ad_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = watchBtnLabel,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = watchBtnLabel,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {
                    OutlinedButton(
                        onClick = onRetryLoadAd,
                        border = BorderStroke(1.2.dp, HeritageGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HeritageGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reload_rewarded_ad_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = retryLabel,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(retryLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
