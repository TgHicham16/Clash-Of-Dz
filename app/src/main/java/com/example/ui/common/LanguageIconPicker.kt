package com.example.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt

/**
 * Compact single-icon Language Picker (Globe icon + 2-letter code) with 48dp accessible touch target.
 * Keeps top bars clean while allowing instant switching across EN / FR / AR / ES.
 */
@Composable
fun LanguageIconPicker(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    darkSurface: Boolean = false,
    testTagPrefix: String = "lang_picker",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val containerColor = if (darkSurface) Color(0xC20A1C2E) else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (darkSurface) Color(0x665CD6B0) else CasbahCobalt.copy(alpha = 0.35f)
    val contentColor = if (darkSurface) Color(0xFFE7F6FF) else MaterialTheme.colorScheme.onSurface
    val iconTint = if (darkSurface) Color(0xFF4AF2AF) else CasbahCobalt

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(24.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("${testTagPrefix}_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = "Change language",
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = selectedLanguage.code.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            AppLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                val flag = when (lang) {
                    AppLanguage.EN -> "🇬🇧"
                    AppLanguage.FR -> "🇫🇷"
                    AppLanguage.AR -> "🇩🇿"
                    AppLanguage.ES -> "🇪🇸"
                }
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = flag, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = lang.nativeLabel,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) AtlasEmerald else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = AtlasEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelectLanguage(lang)
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_${lang.code}")
                )
            }
        }
    }
}
