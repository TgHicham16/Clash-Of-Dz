package com.example.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ALL_ACHIEVEMENTS
import com.example.data.AchievementTier
import com.example.data.FriendEntry
import com.example.data.PlayerProfile
import com.example.data.PublicPlayerCard
import com.example.data.achievementById
import com.example.data.unlockedAchievementIdsFor
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.EnemyCoralRed
import com.example.ui.theme.HeritageGold
import kotlin.math.roundToInt

@Composable
fun AudioMixerCard(
    musicEnabled: Boolean,
    musicVolume: Float,
    sfxEnabled: Boolean,
    sfxVolume: Float,
    onToggleMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onToggleSfx: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onPreviewSfx: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppStrings.current.language
    val title = when (lang) {
        AppLanguage.AR -> "إعدادات الصوت والموسيقى"
        AppLanguage.FR -> "Audio & Musique Chaâbi"
        AppLanguage.ES -> "Audio y Música Chaabi"
        AppLanguage.EN -> "Audio & Chaabi Music"
    }
    val musicLabel = when (lang) {
        AppLanguage.AR -> "الموسيقى التراثية الشعبية"
        AppLanguage.FR -> "Musique Chaâbi algérienne"
        AppLanguage.ES -> "Música tradicional Chaabi"
        AppLanguage.EN -> "Algerian Chaabi Music"
    }
    val sfxLabel = when (lang) {
        AppLanguage.AR -> "أصوات القتال والمؤثرات"
        AppLanguage.FR -> "Effets de combat (SFX)"
        AppLanguage.ES -> "Efectos de batalla (SFX)"
        AppLanguage.EN -> "Battle Sound Effects"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = title, tint = AtlasEmerald)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Music Slider Row
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleMusic,
                            modifier = Modifier.testTag("profile_toggle_music_button")
                        ) {
                            Icon(
                                imageVector = if (musicEnabled && musicVolume > 0.01f) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                contentDescription = musicLabel,
                                tint = if (musicEnabled) AtlasEmerald else MaterialTheme.colorScheme.outline
                            )
                        }
                        Text(
                            text = musicLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (musicEnabled) "${(musicVolume * 100f).roundToInt()}%" else "0%",
                        style = MaterialTheme.typography.labelLarge,
                        color = AtlasEmerald,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = if (musicEnabled) musicVolume else 0f,
                    onValueChange = onMusicVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = AtlasEmerald,
                        activeTrackColor = AtlasEmerald
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_music_volume_slider")
                )
            }

            // Battle SFX Slider Row
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleSfx,
                            modifier = Modifier.testTag("profile_toggle_sfx_button")
                        ) {
                            Icon(
                                imageVector = if (sfxEnabled && sfxVolume > 0.01f) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = sfxLabel,
                                tint = if (sfxEnabled) CasbahCobalt else MaterialTheme.colorScheme.outline
                            )
                        }
                        Text(
                            text = sfxLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (sfxEnabled) "${(sfxVolume * 100f).roundToInt()}%" else "0%",
                        style = MaterialTheme.typography.labelLarge,
                        color = CasbahCobalt,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = if (sfxEnabled) sfxVolume else 0f,
                    onValueChange = onSfxVolumeChange,
                    onValueChangeFinished = onPreviewSfx,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = CasbahCobalt,
                        activeTrackColor = CasbahCobalt
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_sfx_volume_slider")
                )
            }
        }
    }
}

@Composable
fun AchievementsWallSection(
    profile: PlayerProfile,
    friendCount: Int,
    onTogglePin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppStrings.current.language
    val unlockedIds = remember(profile, friendCount) {
        unlockedAchievementIdsFor(profile, friendCount).toSet()
    }
    val pinnedIds = remember(profile.pinnedAchievementIds, unlockedIds) {
        profile.pinnedAchievementIds.filter { it in unlockedIds }
    }

    val headerTitle = when (lang) {
        AppLanguage.AR -> "حائط الإنجازات (${unlockedIds.size}/${ALL_ACHIEVEMENTS.size})"
        AppLanguage.FR -> "Mur des Succès (${unlockedIds.size}/${ALL_ACHIEVEMENTS.size})"
        AppLanguage.ES -> "Muro de Logros (${unlockedIds.size}/${ALL_ACHIEVEMENTS.size})"
        AppLanguage.EN -> "Achievements Wall (${unlockedIds.size}/${ALL_ACHIEVEMENTS.size})"
    }
    val wallHint = when (lang) {
        AppLanguage.AR -> "علّق حتى 4 إنجازات مفتوحة لتظهر لأصدقائك على حائط صفحتك الشخصية."
        AppLanguage.FR -> "Épinglez jusqu'à 4 succès débloqués pour les exposer à vos amis."
        AppLanguage.ES -> "Fija hasta 4 logros desbloqueados para mostrarlos a tus amigos."
        AppLanguage.EN -> "Pin up to 4 unlocked achievements so friends see them on your Profile Wall."
    }
    val pinnedBanner = when (lang) {
        AppLanguage.AR -> "المعلّقة على حائطك (${pinnedIds.size}/4)"
        AppLanguage.FR -> "Épinglés sur votre mur (${pinnedIds.size}/4)"
        AppLanguage.ES -> "Fijados en tu muro (${pinnedIds.size}/4)"
        AppLanguage.EN -> "Pinned on Your Wall (${pinnedIds.size}/4)"
    }
    val pinActionText = when (lang) {
        AppLanguage.AR -> "تعليق"
        AppLanguage.FR -> "Épingler"
        AppLanguage.ES -> "Fijar"
        AppLanguage.EN -> "Pin"
    }
    val pinnedActionText = when (lang) {
        AppLanguage.AR -> "معلّق ✓"
        AppLanguage.FR -> "Épinglé ✓"
        AppLanguage.ES -> "Fijado ✓"
        AppLanguage.EN -> "Pinned ✓"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("achievements_wall_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = headerTitle, tint = HeritageGold)
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = wallHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Pinned Showcase Shelf
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CasbahDeepNavy,
                border = BorderStroke(1.dp, HeritageGold.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = pinnedBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = HeritageGold,
                        fontWeight = FontWeight.Bold
                    )
                    if (pinnedIds.isEmpty()) {
                        val emptyWall = when (lang) {
                            AppLanguage.AR -> "لم تعلّق أي إنجاز بعد — افتح إنجازاً ثم اضغط «تعليق»."
                            AppLanguage.FR -> "Aucun succès épinglé — débloquez-en un et appuyez sur Épingler."
                            AppLanguage.ES -> "Aún no fijaste logros — desbloquea uno y pulsa Fijar."
                            AppLanguage.EN -> "No achievements pinned yet — unlock one and tap Pin."
                        }
                        Text(
                            text = emptyWall,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC5D8EA)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pinnedIds.forEach { id ->
                                val def = achievementById(id)
                                if (def != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = tierAccent(def.tier).copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, tierAccent(def.tier)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EmojiEvents,
                                                contentDescription = def.title(lang),
                                                tint = tierAccent(def.tier),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = def.title(lang),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full Achievements List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ALL_ACHIEVEMENTS.forEach { ach ->
                    val progress = ach.progressOf(profile, friendCount).coerceAtMost(ach.target)
                    val unlocked = ach.id in unlockedIds
                    val pinned = ach.id in pinnedIds
                    val accent = tierAccent(ach.tier)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (unlocked) accent.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (pinned) HeritageGold else if (unlocked) accent.copy(alpha = 0.45f) else Color.Transparent
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (unlocked) accent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                    contentDescription = ach.title(lang),
                                    tint = if (unlocked) accent else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = ach.title(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = ach.description(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(
                                    progress = { (progress.toFloat() / ach.target.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (unlocked) accent else CasbahCobalt
                                )
                            }

                            if (unlocked) {
                                Surface(
                                    onClick = { onTogglePin(ach.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (pinned) HeritageGold else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (pinned) HeritageGold else accent),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pin_achievement_${ach.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = null,
                                            tint = if (pinned) CasbahDeepNavy else accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (pinned) pinnedActionText else pinActionText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (pinned) CasbahDeepNavy else accent
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "$progress/${ach.target}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendsSocialSection(
    friends: List<FriendEntry>,
    loadingFriendWall: Boolean,
    onAddFriendByTag: (String) -> Unit,
    onInspectFriend: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppStrings.current.language
    var friendTagInput by remember { mutableStateOf("") }

    val title = when (lang) {
        AppLanguage.AR -> "الأصدقاء (${friends.size})"
        AppLanguage.FR -> "Amis (${friends.size})"
        AppLanguage.ES -> "Amigos (${friends.size})"
        AppLanguage.EN -> "Friends (${friends.size})"
    }
    val inputHint = when (lang) {
        AppLanguage.AR -> "أدخل ID الصديق (مثال: DZ-A7K9M2)"
        AppLanguage.FR -> "ID d'ami (ex : DZ-A7K9M2)"
        AppLanguage.ES -> "ID de amigo (ej: DZ-A7K9M2)"
        AppLanguage.EN -> "Enter Friend ID (e.g. DZ-A7K9M2)"
    }
    val addBtnText = when (lang) {
        AppLanguage.AR -> "إضافة"
        AppLanguage.FR -> "Ajouter"
        AppLanguage.ES -> "Añadir"
        AppLanguage.EN -> "Add"
    }
    val emptyFriendsMsg = when (lang) {
        AppLanguage.AR -> "لا يوجد أصدقاء بعد. شارك رمز ID الخاص بك وأضف أصدقاءك للاطلاع على حائط إنجازاتهم!"
        AppLanguage.FR -> "Aucun ami encore. Partagez votre ID et ajoutez des amis pour voir leur mur de succès !"
        AppLanguage.ES -> "Sin amigos aún. ¡Comparte tu ID y añade amigos para ver su muro de logros!"
        AppLanguage.EN -> "No friends yet. Share your Player ID and add friends to inspect their Achievements Wall!"
    }
    val viewWallDesc = when (lang) {
        AppLanguage.AR -> "عرض الحائط"
        AppLanguage.FR -> "Voir le mur"
        AppLanguage.ES -> "Ver muro"
        AppLanguage.EN -> "View Wall"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("friends_social_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Group, contentDescription = title, tint = CasbahCobalt)
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (loadingFriendWall) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = friendTagInput,
                    onValueChange = { if (it.length <= 12) friendTagInput = it.uppercase() },
                    singleLine = true,
                    placeholder = { Text(inputHint, style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_friend_id_input")
                )
                Button(
                    onClick = {
                        if (friendTagInput.trim().isNotEmpty()) {
                            onAddFriendByTag(friendTagInput.trim())
                            friendTagInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("add_friend_submit_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(addBtnText)
                }
            }

            if (friends.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = emptyFriendsMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    friends.forEach { friend ->
                        Surface(
                            onClick = { onInspectFriend(friend.friendTag) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("friend_row_${friend.friendTag}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PlayerAvatarView(
                                    avatarKey = friend.friendAvatarKey,
                                    customAvatarBase64 = "",
                                    contentDescription = friend.friendDisplayName,
                                    size = 42.dp,
                                    borderWidth = 1.5.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = friend.friendDisplayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = friend.friendTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CasbahCobalt,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = { onInspectFriend(friend.friendTag) },
                                    modifier = Modifier.testTag("inspect_friend_${friend.friendTag}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = viewWallDesc,
                                        tint = AtlasEmerald
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveFriend(friend.friendTag) },
                                    modifier = Modifier.testTag("remove_friend_${friend.friendTag}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = EnemyCoralRed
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

@Composable
fun FriendProfileWallDialog(
    card: PublicPlayerCard,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language

    val fullName = listOf(card.firstName, card.lastName).filter { it.isNotBlank() }.joinToString(" ")
    val genderLabel = when (card.gender) {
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
    val metaParts = buildList {
        if (fullName.isNotBlank()) add(fullName)
        if (card.age in 10L..99L) {
            add(
                when (lang) {
                    AppLanguage.AR -> "${card.age} سنة"
                    AppLanguage.FR -> "${card.age} ans"
                    AppLanguage.ES -> "${card.age} años"
                    AppLanguage.EN -> "${card.age} yrs"
                }
            )
        }
        if (genderLabel.isNotBlank()) add(genderLabel)
    }
    val wallTitle = when (lang) {
        AppLanguage.AR -> "الإنجازات المعلّقة على الحائط"
        AppLanguage.FR -> "Succès épinglés sur le mur"
        AppLanguage.ES -> "Logros fijados en el muro"
        AppLanguage.EN -> "Pinned Trophy Wall"
    }
    val closeText = when (lang) {
        AppLanguage.AR -> "إغلاق"
        AppLanguage.FR -> "Fermer"
        AppLanguage.ES -> "Cerrar"
        AppLanguage.EN -> "Close"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlayerAvatarView(
                    avatarKey = card.avatarKey,
                    customAvatarBase64 = card.customAvatarBase64,
                    contentDescription = card.displayName,
                    size = 56.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${card.playerTag} • ${strings.levelPrefix(card.level.toInt())}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CasbahCobalt,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (card.bio.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "« ${card.bio} »",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MiniStat(strings.statWins, "${card.totalWins}")
                    MiniStat(strings.statKills, "${card.totalKills}")
                    MiniStat(strings.statStars, "${card.totalStars}/15")
                }

                Text(
                    text = wallTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HeritageGold
                )

                val displayIds = if (card.pinnedAchievements.isNotEmpty()) {
                    card.pinnedAchievements
                } else {
                    card.unlockedAchievements.take(4)
                }
                if (displayIds.isEmpty()) {
                    val noneYet = when (lang) {
                        AppLanguage.AR -> "لا توجد إنجازات معلّقة بعد."
                        AppLanguage.FR -> "Aucun succès affiché pour le moment."
                        AppLanguage.ES -> "Sin logros mostrados todavía."
                        AppLanguage.EN -> "No achievements displayed yet."
                    }
                    Text(
                        text = noneYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        displayIds.mapNotNull { achievementById(it) }.forEach { ach ->
                            val accent = tierAccent(ach.tier)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = ach.title(lang),
                                        tint = accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ach.title(lang),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = ach.description(lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(closeText)
            }
        }
    )
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun tierAccent(tier: AchievementTier): Color = when (tier) {
    AchievementTier.BRONZE -> Color(0xFFC77D12)
    AchievementTier.SILVER -> CasbahCobalt
    AchievementTier.GOLD -> HeritageGold
    AchievementTier.EMERALD -> AtlasEmerald
}
