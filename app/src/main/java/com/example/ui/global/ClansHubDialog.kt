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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ClanMemberEntry
import com.example.data.ClanSummary
import com.example.data.PlayerProfile
import com.example.data.WorldCountries
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.EnemyCoralRed
import com.example.ui.theme.HeritageGold

/**
 * Global Clans / Guilds Hub modal allowing players worldwide to create a Clan,
 * browse top Clans with country flags, join, inspect members, or leave cleanly.
 */
@Composable
fun ClansHubDialog(
    profile: PlayerProfile,
    clans: List<ClanSummary>,
    members: List<ClanMemberEntry>,
    onObserveClanMembers: (String) -> Unit,
    onCreateClan: (name: String, tag: String, motto: String, countryCode: String) -> Unit,
    onJoinClan: (ClanSummary) -> Unit,
    onLeaveClan: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    var showCreateForm by remember { mutableStateOf(false) }
    var clanName by remember { mutableStateOf("") }
    var clanTag by remember { mutableStateOf("") }
    var clanMotto by remember { mutableStateOf("") }

    LaunchedEffect(profile.clanId) {
        onObserveClanMembers(profile.clanId)
    }

    val title = when (lang) {
        AppLanguage.AR -> "القبائل والتحالفات العالمية"
        AppLanguage.FR -> "Clans & Alliances"
        AppLanguage.ES -> "Clanes y Alianzas"
        AppLanguage.EN -> "Global Clans Hub"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp)
                .testTag("clans_hub_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = CasbahCobalt,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_clans_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (profile.clanId.isNotBlank()) {
                    // Active Clan view
                    val myClan = clans.firstOrNull { it.id == profile.clanId }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CasbahCobalt.copy(alpha = 0.12f)),
                        border = BorderStroke(1.5.dp, CasbahCobalt),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${WorldCountries.flagFor(myClan?.countryCode ?: profile.countryCode)} [${myClan?.tag ?: "CLAN"}] ${profile.clanName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (!myClan?.motto.isNullOrBlank()) {
                                        Text(
                                            text = myClan?.motto.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onLeaveClan,
                                    border = BorderStroke(1.dp, EnemyCoralRed),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EnemyCoralRed),
                                    modifier = Modifier.testTag("leave_clan_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        when (lang) {
                                            AppLanguage.AR -> "مغادرة"
                                            AppLanguage.FR -> "Quitter"
                                            AppLanguage.ES -> "Salir"
                                            AppLanguage.EN -> "Leave"
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.AR -> "أعضاء القبيلة (${members.size}/30)"
                                    AppLanguage.FR -> "Membres (${members.size}/30)"
                                    AppLanguage.ES -> "Miembros (${members.size}/30)"
                                    AppLanguage.EN -> "Clan Members (${members.size}/30)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = CasbahCobalt
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(members, key = { it.userId.ifBlank { it.id } }) { member ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${WorldCountries.flagFor(member.countryCode)} ${member.displayName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${member.playerTag} • ${if (member.role == "leader") "👑 Leader" else "⚔️ Member"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = HeritageGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "${member.totalStars}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Toggle Create Clan form or Browse Clans
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.AR -> "انضم لقبيلة عالمية أو أنشئ قبيلتك"
                                AppLanguage.FR -> "Rejoignez un clan ou créez le vôtre"
                                AppLanguage.ES -> "Únete a un clan o crea el tuyo"
                                AppLanguage.EN -> "Join a global clan or found your own"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { showCreateForm = !showCreateForm },
                            modifier = Modifier.testTag("toggle_create_clan_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                when (lang) {
                                    AppLanguage.AR -> if (showCreateForm) "القائمة" else "إنشاء"
                                    AppLanguage.FR -> if (showCreateForm) "Liste" else "Créer"
                                    AppLanguage.ES -> if (showCreateForm) "Lista" else "Crear"
                                    AppLanguage.EN -> if (showCreateForm) "Browse" else "Create"
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (showCreateForm) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = clanName,
                                onValueChange = { if (it.length <= 28) clanName = it },
                                label = {
                                    Text(
                                        when (lang) {
                                            AppLanguage.AR -> "اسم القبيلة (3–28 حرفاً)"
                                            AppLanguage.FR -> "Nom du clan (3–28 car.)"
                                            AppLanguage.ES -> "Nombre del clan (3–28 car.)"
                                            AppLanguage.EN -> "Clan Name (3–28 chars)"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clan_name_input")
                            )
                            OutlinedTextField(
                                value = clanTag,
                                onValueChange = { raw ->
                                    clanTag = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(5)
                                },
                                label = {
                                    Text(
                                        when (lang) {
                                            AppLanguage.AR -> "الرمز المختصر (2–5 أحرف إنجليزية، مثل DZ)"
                                            AppLanguage.FR -> "Tag (2–5 lettres/chiffres, ex: DZFR)"
                                            AppLanguage.ES -> "Etiqueta (2–5 letras/números, ej: DZ)"
                                            AppLanguage.EN -> "Clan Tag (2–5 letters/digits, e.g. DZFR)"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clan_tag_input")
                            )
                            OutlinedTextField(
                                value = clanMotto,
                                onValueChange = { if (it.length <= 60) clanMotto = it },
                                label = {
                                    Text(
                                        when (lang) {
                                            AppLanguage.AR -> "شعار القبيلة (اختياري)"
                                            AppLanguage.FR -> "Devise du clan (optionnel)"
                                            AppLanguage.ES -> "Lema del clan (opcional)"
                                            AppLanguage.EN -> "Clan Motto (optional)"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onCreateClan(clanName, clanTag, clanMotto, profile.countryCode)
                                    showCreateForm = false
                                },
                                enabled = clanName.trim().length >= 3 && clanTag.length in 2..5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_create_clan_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = CasbahCobalt)
                            ) {
                                Text(
                                    when (lang) {
                                        AppLanguage.AR -> "تأسيس القبيلة الآن"
                                        AppLanguage.FR -> "Fonder le clan"
                                        AppLanguage.ES -> "Fundar clan"
                                        AppLanguage.EN -> "Create Clan Now"
                                    }
                                )
                            }
                        }
                    } else {
                        if (clans.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = when (lang) {
                                        AppLanguage.AR -> "لا توجد قبائل بعد — كن أول مؤسس!"
                                        AppLanguage.FR -> "Aucun clan encore — fondez le premier !"
                                        AppLanguage.ES -> "Aún no hay clanes — ¡funda el primero!"
                                        AppLanguage.EN -> "No clans yet — be the first founder!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(clans, key = { it.id }) { clan ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${WorldCountries.flagFor(clan.countryCode)} [${clan.tag}] ${clan.name}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                if (clan.motto.isNotBlank()) {
                                                    Text(
                                                        text = clan.motto,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                                Text(
                                                    text = "👥 ${clan.memberCount}/30 • ★ ${clan.totalStars}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = HeritageGold
                                                )
                                            }
                                            Button(
                                                onClick = { onJoinClan(clan) },
                                                enabled = clan.memberCount < 30L,
                                                modifier = Modifier.testTag("join_clan_${clan.id}"),
                                                colors = ButtonDefaults.buttonColors(containerColor = CasbahCobalt)
                                            ) {
                                                Text(
                                                    when (lang) {
                                                        AppLanguage.AR -> "انضمام"
                                                        AppLanguage.FR -> "Rejoindre"
                                                        AppLanguage.ES -> "Unirse"
                                                        AppLanguage.EN -> "Join"
                                                    }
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
