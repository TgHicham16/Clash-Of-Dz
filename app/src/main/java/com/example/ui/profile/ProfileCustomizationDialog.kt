package com.example.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AVATAR_PRESET_KEYS
import com.example.data.PlayerProfile
import com.example.data.WorldCountries
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.HeritageGold

@Composable
fun ProfileCustomizationDialog(
    profile: PlayerProfile,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        firstName: String,
        lastName: String,
        age: Long,
        gender: String,
        bio: String,
        avatarKey: String,
        customAvatarBase64: String,
        countryCode: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    val context = LocalContext.current

    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var firstName by remember(profile.firstName) { mutableStateOf(profile.firstName) }
    var lastName by remember(profile.lastName) { mutableStateOf(profile.lastName) }
    var ageText by remember(profile.age) { mutableStateOf(if (profile.age in 10L..99L) profile.age.toString() else "") }
    var gender by remember(profile.gender) { mutableStateOf(profile.gender.ifBlank { "unspecified" }) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var avatarKey by remember(profile.avatarKey) { mutableStateOf(profile.avatarKey.ifBlank { "commander" }) }
    var customPhoto by remember(profile.customAvatarBase64) { mutableStateOf(profile.customAvatarBase64) }
    var countryCode by remember(profile.countryCode) { mutableStateOf(WorldCountries.byCode(profile.countryCode).code) }
    var countryMenuExpanded by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (100% Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodePickedPhotoToBase64(context, uri)
            if (encoded != null) {
                customPhoto = encoded
            }
        }
    }

    val dialogTitle = when (lang) {
        AppLanguage.AR -> "تخصيص الملف الشخصي"
        AppLanguage.FR -> "Modifier mon profil"
        AppLanguage.ES -> "Editar mi perfil"
        AppLanguage.EN -> "Customize Profile"
    }
    val pickPhotoLabel = when (lang) {
        AppLanguage.AR -> "اختيار صورة"
        AppLanguage.FR -> "Choisir photo"
        AppLanguage.ES -> "Elegir foto"
        AppLanguage.EN -> "Pick Photo"
    }
    val removePhotoLabel = when (lang) {
        AppLanguage.AR -> "حذف"
        AppLanguage.FR -> "Retirer"
        AppLanguage.ES -> "Quitar"
        AppLanguage.EN -> "Reset"
    }
    val nicknameLabel = when (lang) {
        AppLanguage.AR -> "اسم القائد في اللعبة"
        AppLanguage.FR -> "Pseudo de commandant"
        AppLanguage.ES -> "Nombre de comandante"
        AppLanguage.EN -> "Commander Nickname"
    }
    val firstNameLabel = when (lang) {
        AppLanguage.AR -> "الاسم"
        AppLanguage.FR -> "Prénom"
        AppLanguage.ES -> "Nombre"
        AppLanguage.EN -> "First Name"
    }
    val lastNameLabel = when (lang) {
        AppLanguage.AR -> "اللقب"
        AppLanguage.FR -> "Nom"
        AppLanguage.ES -> "Apellido"
        AppLanguage.EN -> "Last Name"
    }
    val ageLabel = when (lang) {
        AppLanguage.AR -> "العمر (10 - 99 اختياري)"
        AppLanguage.FR -> "Âge (10 - 99 optionnel)"
        AppLanguage.ES -> "Edad (10 - 99 opcional)"
        AppLanguage.EN -> "Age (10–99 optional)"
    }
    val genderTitle = when (lang) {
        AppLanguage.AR -> "الجنس"
        AppLanguage.FR -> "Genre"
        AppLanguage.ES -> "Género"
        AppLanguage.EN -> "Gender"
    }
    val bioLabel = when (lang) {
        AppLanguage.AR -> "نبذة قصيرة على حائط صفحتك"
        AppLanguage.FR -> "Citation / Bio sur votre mur"
        AppLanguage.ES -> "Biografía en tu muro"
        AppLanguage.EN -> "Profile Wall Bio / Motto"
    }

    val genderOptions = listOf(
        "male" to when (lang) {
            AppLanguage.AR -> "ذكر"
            AppLanguage.FR -> "Homme"
            AppLanguage.ES -> "Hombre"
            AppLanguage.EN -> "Male"
        },
        "female" to when (lang) {
            AppLanguage.AR -> "أنثى"
            AppLanguage.FR -> "Femme"
            AppLanguage.ES -> "Mujer"
            AppLanguage.EN -> "Female"
        },
        "unspecified" to when (lang) {
            AppLanguage.AR -> "مخفي"
            AppLanguage.FR -> "Privé"
            AppLanguage.ES -> "Privado"
            AppLanguage.EN -> "Private"
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Avatar preview + zero-permission Photo Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlayerAvatarView(
                        avatarKey = avatarKey,
                        customAvatarBase64 = customPhoto,
                        contentDescription = displayName,
                        size = 64.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pick_profile_photo_button")
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(pickPhotoLabel)
                            }
                            if (customPhoto.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { customPhoto = "" },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = removePhotoLabel, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // Built-in Algerian heritage emblems row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AVATAR_PRESET_KEYS.forEach { preset ->
                        val selected = customPhoto.isBlank() && avatarKey == preset
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    avatarKey = preset
                                    customPhoto = ""
                                }
                                .testTag("avatar_preset_$preset"),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayerAvatarView(
                                avatarKey = preset,
                                customAvatarBase64 = "",
                                contentDescription = preset,
                                size = 40.dp,
                                borderColor = if (selected) HeritageGold else MaterialTheme.colorScheme.outlineVariant,
                                borderWidth = if (selected) 3.dp else 1.dp
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 30) displayName = it },
                    singleLine = true,
                    label = { Text(nicknameLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("display_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { if (it.length <= 30) firstName = it },
                        singleLine = true,
                        label = { Text(firstNameLabel) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { if (it.length <= 30) lastName = it },
                        singleLine = true,
                        label = { Text(lastNameLabel) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("last_name_input")
                    )
                }

                OutlinedTextField(
                    value = ageText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(2)
                        ageText = digits
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(ageLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("age_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = genderTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        genderOptions.forEach { (key, label) ->
                            val active = gender == key
                            Surface(
                                onClick = { gender = key },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) CasbahCobalt else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) CasbahCobalt else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("gender_option_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = label,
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

                // Country & Flag selector for Global Leaderboard & Clans
                val chosenCountry = WorldCountries.byCode(countryCode)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { countryMenuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_country_picker_button")
                    ) {
                        val countryPrefix = when (lang) {
                            AppLanguage.AR -> "الدولة:"
                            AppLanguage.FR -> "Pays :"
                            AppLanguage.ES -> "País:"
                            AppLanguage.EN -> "Country:"
                        }
                        Text("$countryPrefix ${chosenCountry.flag} ${chosenCountry.localizedName(lang)}")
                    }
                    DropdownMenu(
                        expanded = countryMenuExpanded,
                        onDismissRequest = { countryMenuExpanded = false }
                    ) {
                        WorldCountries.all.forEach { option ->
                            DropdownMenuItem(
                                text = { Text("${option.flag}  ${option.localizedName(lang)}") },
                                onClick = {
                                    countryCode = option.code
                                    countryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 80) bio = it },
                    maxLines = 2,
                    label = { Text(bioLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bio_input")
                )
            }
        },
        confirmButton = {
            val parsedAge = ageText.toLongOrNull()
            val validAge = ageText.isBlank() || (parsedAge != null && parsedAge in 10L..99L)
            Button(
                onClick = {
                    if (displayName.trim().isNotEmpty() && validAge) {
                        onSave(
                            displayName.trim(),
                            firstName.trim(),
                            lastName.trim(),
                            parsedAge ?: 0L,
                            gender,
                            bio.trim(),
                            avatarKey,
                            customPhoto,
                            countryCode
                        )
                    }
                },
                enabled = displayName.trim().isNotEmpty() && validAge,
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}
