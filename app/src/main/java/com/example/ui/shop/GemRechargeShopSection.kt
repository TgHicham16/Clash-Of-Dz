package com.example.ui.shop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.billing.GEM_PACK_CATALOG
import com.example.billing.GemPack
import com.example.billing.PlayBillingStatus
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HeritageGold

@Composable
fun GemRechargeShopSection(
    billingStatus: PlayBillingStatus,
    gemPackPrices: Map<String, String>,
    storeProductsReady: Boolean,
    onBuyGemPack: (GemPack) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppStrings.current.language

    val sectionTitle = when (lang) {
        AppLanguage.AR -> "شحن الجواهر"
        AppLanguage.EN -> "Gem Recharge"
        AppLanguage.FR -> "Recharger des gemmes"
        AppLanguage.ES -> "Recargar gemas"
    }
    val paymentMethodsBadge = when (lang) {
        AppLanguage.AR -> "Google Play • Visa / Mastercard"
        AppLanguage.EN -> "Google Play • Visa / Mastercard"
        AppLanguage.FR -> "Google Play • Visa / Mastercard"
        AppLanguage.ES -> "Google Play • Visa / Mastercard"
    }
    val sectionSubtitle = when (lang) {
        AppLanguage.AR -> "ادفع بأمان ببطاقة Visa أو Mastercard أو رصيد Google Play عبر بوابة الشراء الرسمية."
        AppLanguage.EN -> "Pay securely with Visa, Mastercard, or Google Play balance via official Play Checkout."
        AppLanguage.FR -> "Payez en toute sécurité avec Visa, Mastercard ou solde Google Play via le paiement officiel."
        AppLanguage.ES -> "Paga de forma segura con Visa, Mastercard o saldo de Google Play mediante pago oficial."
    }
    val connectingLabel = when (lang) {
        AppLanguage.AR -> "جاري الاتصال بمتجر Google Play..."
        AppLanguage.EN -> "Connecting to Google Play Store..."
        AppLanguage.FR -> "Connexion au Google Play Store..."
        AppLanguage.ES -> "Conectando con Google Play Store..."
    }
    val storePendingNote = when (lang) {
        AppLanguage.AR -> "الأسعار مرجعية بالدولار؛ يُفعَّل الدفع المباشر تلقائياً عند نشر الحزم في Google Play Console."
        AppLanguage.EN -> "Reference USD prices; live checkout activates automatically once SKUs are published in Google Play Console."
        AppLanguage.FR -> "Prix USD indicatifs ; le paiement s'active dès la publication des packs dans Google Play Console."
        AppLanguage.ES -> "Precios USD de referencia; el pago real se activa al publicar los paquetes en Google Play Console."
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gem_recharge_shop_section"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AtlasEmerald.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = sectionTitle,
                            tint = AtlasEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CasbahDeepNavy,
                    border = BorderStroke(1.dp, HeritageGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreditCard,
                            contentDescription = paymentMethodsBadge,
                            tint = HeritageGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Visa • Play",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = AtlasEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = sectionSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (billingStatus == PlayBillingStatus.CONNECTING) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = CasbahCobalt
                    )
                    Text(
                        text = connectingLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!storeProductsReady) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = storePendingNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            val rows = GEM_PACK_CATALOG.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { pack ->
                            GemPackCard(
                                pack = pack,
                                displayPrice = gemPackPrices[pack.productId] ?: pack.fallbackPriceUsd,
                                isPurchasing = billingStatus == PlayBillingStatus.PURCHASING,
                                lang = lang,
                                onClick = { onBuyGemPack(pack) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GemPackCard(
    pack: GemPack,
    displayPrice: String,
    isPurchasing: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHighlighted = pack.badgeTag.isNotEmpty()
    val badgeText = when (pack.badgeTag) {
        "popular" -> when (lang) {
            AppLanguage.AR -> "الأكثر طلباً"
            AppLanguage.EN -> "POPULAR"
            AppLanguage.FR -> "POPULAIRE"
            AppLanguage.ES -> "POPULAR"
        }
        "best_value" -> when (lang) {
            AppLanguage.AR -> "أفضل قيمة"
            AppLanguage.EN -> "BEST VALUE"
            AppLanguage.FR -> "MEILLEURE OFFRE"
            AppLanguage.ES -> "MEJOR VALOR"
        }
        else -> ""
    }
    val packTitle = when (pack.productId) {
        "clashofdz_gems_80" -> when (lang) {
            AppLanguage.AR -> "حزمة البداية"
            AppLanguage.EN -> "Starter Pouch"
            AppLanguage.FR -> "Bourse départ"
            AppLanguage.ES -> "Bolsa inicial"
        }
        "clashofdz_gems_250" -> when (lang) {
            AppLanguage.AR -> "حزمة المحارب"
            AppLanguage.EN -> "Warrior Sack"
            AppLanguage.FR -> "Sac du guerrier"
            AppLanguage.ES -> "Saco guerrero"
        }
        "clashofdz_gems_650" -> when (lang) {
            AppLanguage.AR -> "صندوق القائد"
            AppLanguage.EN -> "Commander Chest"
            AppLanguage.FR -> "Coffre commandant"
            AppLanguage.ES -> "Cofre comandante"
        }
        else -> when (lang) {
            AppLanguage.AR -> "خزينة السلطان"
            AppLanguage.EN -> "Sultan Vault"
            AppLanguage.FR -> "Trésor du Sultan"
            AppLanguage.ES -> "Bóveda del Sultán"
        }
    }
    val gemUnit = when (lang) {
        AppLanguage.AR -> "جوهرة"
        AppLanguage.EN -> "Gems"
        AppLanguage.FR -> "gemmes"
        AppLanguage.ES -> "gemas"
    }

    val accentColor = when (pack.badgeTag) {
        "best_value" -> HeritageGold
        "popular" -> AtlasEmerald
        else -> CasbahCobalt
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.background.copy(alpha = 0.65f)
            }
        ),
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) accentColor.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (badgeText.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pack.badgeTag == "best_value") Color(0xFFB57B11) else AtlasEmerald,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                Spacer(Modifier.height(22.dp))
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(FrostCyan.copy(alpha = 0.30f), CasbahCobalt.copy(alpha = 0.10f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = "${pack.gems} $gemUnit",
                    tint = FrostCyan,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${pack.gems}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = packTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onClick,
                enabled = !isPurchasing,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (pack.badgeTag == "best_value") CasbahDeepNavy else accentColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("buy_gem_pack_${pack.productId}")
            ) {
                if (isPurchasing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = displayPrice,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
