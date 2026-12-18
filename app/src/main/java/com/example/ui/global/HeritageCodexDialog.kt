package com.example.ui.global

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.HeritageCodexCatalog
import com.example.data.HeritageCodexEntry
import com.example.data.PlayerProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.HeritageGold

/**
 * Algerian Heritage Codex modal: teaches global players the real history behind
 * Algeria's UNESCO landmarks (Casbah, Constantine, Timgad, Tassili, Djurdjura)
 * and awards +10 Gems per discovered story card.
 */
@Composable
fun HeritageCodexDialog(
    profile: PlayerProfile,
    onClaimCodex: (HeritageCodexEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language

    val title = when (lang) {
        AppLanguage.AR -> "موسوعة التراث الجزائري"
        AppLanguage.FR -> "Codex du Patrimoine"
        AppLanguage.ES -> "Códice del Patrimonio"
        AppLanguage.EN -> "Algerian Heritage Codex"
    }
    val subtitle = when (lang) {
        AppLanguage.AR -> "اكتشف تاريخ المعالم الجزائرية واحصل على +10 جواهر لكل بطاقة"
        AppLanguage.FR -> "Découvrez l'histoire de chaque site et gagnez +10 gemmes"
        AppLanguage.ES -> "Descubre la historia de cada sitio y gana +10 gemas"
        AppLanguage.EN -> "Discover Algeria's UNESCO landmarks & claim +10 Gems each"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp)
                .testTag("heritage_codex_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = HeritageGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_codex_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(HeritageCodexCatalog.entries, key = { it.id }) { entry ->
                        val unlocked = profile.totalStars >= entry.unlockStarsRequired.toLong()
                        val claimed = entry.id in profile.claimedCodexIds
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (unlocked) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                }
                            ),
                            border = BorderStroke(
                                1.2.dp,
                                when {
                                    claimed -> AtlasEmerald.copy(alpha = 0.6f)
                                    unlocked -> HeritageGold
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.title(lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = HeritageGold.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = entry.eraBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HeritageGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (unlocked) {
                                        entry.story(lang)
                                    } else {
                                        when (lang) {
                                            AppLanguage.AR -> "اجمع ${entry.unlockStarsRequired} نجمة في الحملة لفتح هذه القصة التراثية."
                                            AppLanguage.FR -> "Collectez ${entry.unlockStarsRequired} étoiles pour débloquer cette histoire."
                                            AppLanguage.ES -> "Reúne ${entry.unlockStarsRequired} estrellas para desbloquear esta historia."
                                            AppLanguage.EN -> "Earn ${entry.unlockStarsRequired} campaign stars to unlock this heritage chronicle."
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    when {
                                        claimed -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = AtlasEmerald,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = when (lang) {
                                                        AppLanguage.AR -> "تم الاستلام (+${entry.rewardGems} 💎)"
                                                        AppLanguage.FR -> "Récupéré (+${entry.rewardGems} 💎)"
                                                        AppLanguage.ES -> "Reclamado (+${entry.rewardGems} 💎)"
                                                        AppLanguage.EN -> "Claimed (+${entry.rewardGems} 💎)"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = AtlasEmerald,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        unlocked -> {
                                            Button(
                                                onClick = { onClaimCodex(entry) },
                                                modifier = Modifier.testTag("claim_codex_${entry.id}"),
                                                colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald)
                                            ) {
                                                Icon(Icons.Rounded.Diamond, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    when (lang) {
                                                        AppLanguage.AR -> "استلام +${entry.rewardGems} جوهرة"
                                                        AppLanguage.FR -> "Réclamer +${entry.rewardGems} 💎"
                                                        AppLanguage.ES -> "Reclamar +${entry.rewardGems} 💎"
                                                        AppLanguage.EN -> "Claim +${entry.rewardGems} Gems"
                                                    }
                                                )
                                            }
                                        }
                                        else -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "${entry.unlockStarsRequired} ★",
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
                }
            }
        }
    }
}
