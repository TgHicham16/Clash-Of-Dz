package com.example.ui.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BattleRecord
import com.example.data.FriendEntry
import com.example.data.PlayerProfile
import com.example.data.PublicPlayerCard
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.security.SecureVault
import com.example.ui.legal.LegalTermsReviewDialog
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.EnemyCoralRed
import com.example.ui.theme.HeritageGold

@Composable
fun ProfileTabScreen(
    profile: PlayerProfile,
    recentBattles: List<BattleRecord>,
    friends: List<FriendEntry>,
    inspectedFriend: PublicPlayerCard?,
    loadingFriendWall: Boolean,
    selectedLanguage: AppLanguage,
    musicEnabled: Boolean,
    musicVolume: Float,
    sfxEnabled: Boolean,
    sfxVolume: Float,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onToggleSfx: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onPreviewSfx: () -> Unit,
    onUpdateFullProfile: (
        displayName: String,
        firstName: String,
        lastName: String,
        age: Long,
        gender: String,
        bio: String,
        avatarKey: String,
        customAvatarBase64: String
    ) -> Unit,
    onTogglePinAchievement: (String) -> Unit,
    onAddFriendByTag: (String) -> Unit,
    onInspectFriend: (String) -> Unit,
    onDismissInspectedFriend: () -> Unit,
    onRemoveFriend: (String) -> Unit,
    onPostFeedback: (String) -> Unit,
    onOpenGuide: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    val context = LocalContext.current

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val sealVerified = remember(profile.vaultSeal, profile.gold, profile.gems) {
        SecureVault.verifyProfileSeal(profile)
    }
    val playerTag = profile.resolvedPlayerTag

    val fullName = listOf(profile.firstName, profile.lastName).filter { it.isNotBlank() }.joinToString(" ")
    val genderDisplay = when (profile.gender) {
        "male" -> when (lang) {
            AppLanguage.AR -> "ذكر"
            AppLanguage.FR -> "Homme"
            AppLanguage.ES -> "Hombre"
            AppLanguage.EN -> "Male"
        }
        "female" -> when (lang) {
            AppLanguage.AR -> "أنثى"
            AppLanguage.FR -> "Femme"
            AppLanguage.ES -> "Mujer"
            AppLanguage.EN -> "Female"
        }
        else -> ""
    }
    val identityMeta = buildList {
        if (fullName.isNotBlank()) add(fullName)
        if (profile.age in 10L..99L) {
            add(
                when (lang) {
                    AppLanguage.AR -> "${profile.age} سنة"
                    AppLanguage.FR -> "${profile.age} ans"
                    AppLanguage.ES -> "${profile.age} años"
                    AppLanguage.EN -> "${profile.age} yrs"
                }
            )
        }
        if (genderDisplay.isNotBlank()) add(genderDisplay)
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
            // 1. Commander Identity Card (Photo, Full Name, Age/Gender, Unique Player ID + Copy/Share)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PlayerAvatarView(
                                avatarKey = profile.avatarKey,
                                customAvatarBase64 = profile.customAvatarBase64,
                                contentDescription = profile.displayName,
                                size = 74.dp,
                                borderColor = HeritageGold,
                                borderWidth = 3.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    IconButton(
                                        onClick = { showEditProfileDialog = true },
                                        modifier = Modifier.testTag("edit_display_name_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.editNameTitle,
                                            tint = CasbahCobalt,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (identityMeta.isNotEmpty()) {
                                    Text(
                                        text = identityMeta.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${strings.levelPrefix(profile.level.toInt())} • ${profile.xp} XP",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                val xpInLevel = (profile.xp % 200L).toFloat() / 200f
                                LinearProgressIndicator(
                                    progress = { xpInLevel.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = HeritageGold
                                )
                            }
                        }

                        if (profile.bio.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = "« ${profile.bio} »",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Unique Player ID Bar + Copy & Share
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CasbahCobalt.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, CasbahCobalt.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    val idLabel = when (lang) {
                                        AppLanguage.AR -> "معرّف اللاعب الخاص بك (ID)"
                                        AppLanguage.FR -> "Votre ID de joueur"
                                        AppLanguage.ES -> "Tu ID de jugador"
                                        AppLanguage.EN -> "Your Unique Player ID"
                                    }
                                    Text(
                                        text = idLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = playerTag,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CasbahCobalt,
                                        modifier = Modifier.testTag("player_unique_id_text")
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(ClipData.newPlainText("Clash of DZ ID", playerTag))
                                            val copiedMsg = when (lang) {
                                                AppLanguage.AR -> "تم نسخ معرّفك: $playerTag"
                                                AppLanguage.FR -> "ID copié : $playerTag"
                                                AppLanguage.ES -> "ID copiado: $playerTag"
                                                AppLanguage.EN -> "Player ID copied: $playerTag"
                                            }
                                            onPostFeedback(copiedMsg)
                                        },
                                        modifier = Modifier.testTag("copy_player_id_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy ID",
                                            tint = CasbahCobalt
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val shareText = when (lang) {
                                                AppLanguage.AR -> "أضفني كصديق في لعبة Clash of DZ! معرّفي: $playerTag"
                                                AppLanguage.FR -> "Ajoute-moi sur Clash of DZ ! Mon ID : $playerTag"
                                                AppLanguage.ES -> "¡Añádeme en Clash of DZ! Mi ID: $playerTag"
                                                AppLanguage.EN -> "Add me as a friend in Clash of DZ! My Player ID: $playerTag"
                                            }
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(intent, playerTag))
                                        },
                                        modifier = Modifier.testTag("share_player_id_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share ID",
                                            tint = AtlasEmerald
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatBox(strings.statWins, "${profile.totalWins}")
                            StatBox(strings.statKills, "${profile.totalKills}")
                            StatBox(strings.statStars, "${profile.totalStars}/15")
                            StatBox(strings.statGems, "${profile.gems}")
                        }
                    }
                }
            }

            // 2. Audio & Chaabi Music Mixer (Independent Music + Battle SFX volume sliders)
            item {
                AudioMixerCard(
                    musicEnabled = musicEnabled,
                    musicVolume = musicVolume,
                    sfxEnabled = sfxEnabled,
                    sfxVolume = sfxVolume,
                    onToggleMusic = onToggleMusic,
                    onMusicVolumeChange = onMusicVolumeChange,
                    onToggleSfx = onToggleSfx,
                    onSfxVolumeChange = onSfxVolumeChange,
                    onPreviewSfx = onPreviewSfx
                )
            }

            // 3. Achievements Trophy Wall (Pin up to 4 badges visible to friends!)
            item {
                AchievementsWallSection(
                    profile = profile,
                    friendCount = friends.size,
                    onTogglePin = onTogglePinAchievement
                )
            }

            // 4. Friends Social Section (Add by ID + Inspect Friends' Trophy Walls)
            item {
                FriendsSocialSection(
                    friends = friends,
                    loadingFriendWall = loadingFriendWall,
                    onAddFriendByTag = onAddFriendByTag,
                    onInspectFriend = onInspectFriend,
                    onRemoveFriend = onRemoveFriend
                )
            }

            // 5. 4-Language Switcher Card (EN / FR / AR / ES)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = strings.languageLabel,
                                tint = CasbahCobalt
                            )
                            Text(
                                text = strings.languageLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppLanguage.entries.forEach { langOption ->
                                val active = langOption == selectedLanguage
                                Surface(
                                    onClick = { onSelectLanguage(langOption) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) CasbahCobalt else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) CasbahCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_lang_${langOption.code}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = langOption.nativeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. AES-256-GCM & HMAC Anti-Tamper Security Shield Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (sealVerified) AtlasEmerald.copy(alpha = 0.12f) else EnemyCoralRed.copy(alpha = 0.12f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (sealVerified) AtlasEmerald.copy(alpha = 0.5f) else EnemyCoralRed.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.testTag("security_shield_card")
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
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (sealVerified) AtlasEmerald else EnemyCoralRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = strings.securityShieldTitle,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.securityShieldTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (sealVerified) AtlasEmerald else EnemyCoralRed
                            )
                            Text(
                                text = strings.securityShieldDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 7. Guide, Legal Terms, Sign Out & GDPR Account Deletion Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenGuide,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_replay_guide_button")
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.newPlayerGuideBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showLegalDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_legal_terms_button")
                        ) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            val legalBtn = when (lang) {
                                AppLanguage.AR -> "الشروط والخصوصية"
                                AppLanguage.FR -> "Conditions & RGPD"
                                AppLanguage.ES -> "Legal y Privacidad"
                                AppLanguage.EN -> "Legal & Privacy"
                            }
                            Text(legalBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.signOutBtn)
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirmDialog = true },
                            border = BorderStroke(1.dp, EnemyCoralRed.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EnemyCoralRed),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("delete_account_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            val delBtn = when (lang) {
                                AppLanguage.AR -> "حذف الحساب"
                                AppLanguage.FR -> "Supprimer compte"
                                AppLanguage.ES -> "Eliminar cuenta"
                                AppLanguage.EN -> "Delete Account"
                            }
                            Text(delBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // 8. Recent Battles Log
            item {
                Text(
                    text = strings.recentBattlesTitle,
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (recentBattles.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = strings.noBattlesYet,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(recentBattles, key = { it.id.ifEmpty { "${it.mapId}_${it.kills}_${it.createdAt}" } }) { rec ->
                    val mapName = strings.mapName(rec.mapId)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mapName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.battleRecordMeta(rec.kills, rec.castleHpPercent),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (rec.won) AtlasEmerald.copy(alpha = 0.16f) else EnemyCoralRed.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = if (rec.won) strings.victoryBadge else strings.defeatBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (rec.won) AtlasEmerald else EnemyCoralRed,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row {
                                    for (i in 1..3) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = if (i <= rec.stars) HeritageGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                            modifier = Modifier.size(16.dp)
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

    if (showEditProfileDialog) {
        ProfileCustomizationDialog(
            profile = profile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { displayName, firstName, lastName, age, gender, bio, avatarKey, customPhoto ->
                onUpdateFullProfile(displayName, firstName, lastName, age, gender, bio, avatarKey, customPhoto)
                showEditProfileDialog = false
            }
        )
    }

    if (showLegalDialog) {
        LegalTermsReviewDialog(
            language = lang,
            onDismiss = { showLegalDialog = false }
        )
    }

    if (inspectedFriend != null) {
        FriendProfileWallDialog(
            card = inspectedFriend,
            onDismiss = onDismissInspectedFriend
        )
    }

    if (showDeleteConfirmDialog) {
        val delTitle = when (lang) {
            AppLanguage.AR -> "تأكيد حذف الحساب والبيانات"
            AppLanguage.FR -> "Supprimer définitivement le compte ?"
            AppLanguage.ES -> "¿Eliminar cuenta definitivamente?"
            AppLanguage.EN -> "Delete Account & Cloud Data?"
        }
        val delBody = when (lang) {
            AppLanguage.AR -> "سيتم حذف ملفك الشخصي وبطاقتك العامة وتقدمك نهائياً وفق حقوق الخصوصية (GDPR) ولن يمكن استرجاعها."
            AppLanguage.FR -> "Votre profil, carte publique et progression seront supprimés définitivement (conformité RGPD)."
            AppLanguage.ES -> "Tu perfil, tarjeta pública y progreso se eliminarán permanentemente (cumplimiento GDPR)."
            AppLanguage.EN -> "Your profile, public player card, and game progress will be permanently deleted (GDPR/Play Policy right to erasure)."
        }
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(delTitle, fontWeight = FontWeight.Bold, color = EnemyCoralRed) },
            text = { Text(delBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EnemyCoralRed)
                ) {
                    Text(
                        when (lang) {
                            AppLanguage.AR -> "نعم، احذف نهائياً"
                            AppLanguage.FR -> "Oui, supprimer"
                            AppLanguage.ES -> "Sí, eliminar"
                            AppLanguage.EN -> "Yes, Delete Forever"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}

@Composable
private fun StatBox(label: String, value: String) {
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
