package com.example.feature.maintenance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.EnemyCoralRed
import com.example.ui.theme.HeritageGold
import kotlinx.coroutines.launch

@Composable
fun MaintenanceAdminCard(
    onStatusMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    val scope = rememberCoroutineScope()
    val repository = remember(context) { MaintenanceRepository.fromContext(context) }
    val config by repository.observe()
        .collectAsStateWithLifecycle(initialValue = MaintenanceConfig(enabled = false))

    var pendingTargetState by remember { mutableStateOf<Boolean?>(null) }
    var customNotice by remember(config.messageAr, config.messageEn, config.messageFr, config.messageEs, lang) {
        mutableStateOf(
            when (lang) {
                AppLanguage.AR -> config.messageAr
                AppLanguage.EN -> config.messageEn
                AppLanguage.FR -> config.messageFr
                AppLanguage.ES -> config.messageEs
            }
        )
    }
    var isUpdating by remember { mutableStateOf(false) }

    val title = when (lang) {
        AppLanguage.AR -> "وضع الصيانة (للمالك فقط)"
        AppLanguage.EN -> "Maintenance Mode (Owner Only)"
        AppLanguage.FR -> "Mode Maintenance (Propriétaire)"
        AppLanguage.ES -> "Modo Mantenimiento (Propietario)"
    }
    val subtitle = when (lang) {
        AppLanguage.AR -> "إيقاف دخول اللاعبين مؤقتاً مع إظهار رسالة صيانة، بينما يبقى حسابك كمالك مفتوحاً."
        AppLanguage.EN -> "Temporarily pause player access with a maintenance notice while keeping your Owner access active."
        AppLanguage.FR -> "Met en pause l'accès des joueurs avec un avis de maintenance tout en gardant l'accès propriétaire."
        AppLanguage.ES -> "Pausa el acceso de jugadores con aviso de mantenimiento manteniendo activo el acceso de propietario."
    }
    val statusBadge = if (config.enabled) {
        when (lang) {
            AppLanguage.AR -> "مفعّل • اللعبة مغلقة للاعبين"
            AppLanguage.EN -> "ACTIVE • Players Paused"
            AppLanguage.FR -> "ACTIF • Joueurs bloqués"
            AppLanguage.ES -> "ACTIVO • Jugadores pausados"
        }
    } else {
        when (lang) {
            AppLanguage.AR -> "مطفأ • اللعبة متاحة للجميع"
            AppLanguage.EN -> "OFF • Game Live"
            AppLanguage.FR -> "INACTIF • Jeu ouvert"
            AppLanguage.ES -> "INACTIVO • Juego abierto"
        }
    }
    val noticeHint = when (lang) {
        AppLanguage.AR -> "رسالة صيانة مخصصة (اختياري)"
        AppLanguage.EN -> "Custom maintenance message (optional)"
        AppLanguage.FR -> "Message personnalisé (optionnel)"
        AppLanguage.ES -> "Mensaje personalizado (opcional)"
    }
    val confirmEnableText = when (lang) {
        AppLanguage.AR -> "سيتم إظهار شاشة الصيانة لجميع اللاعبين فوراً باستثناء حسابك كمالك. هل تريد المتابعة؟"
        AppLanguage.EN -> "All players except your Owner account will immediately see the maintenance screen. Continue?"
        AppLanguage.FR -> "Tous les joueurs sauf votre compte propriétaire verront l'écran de maintenance. Continuer ?"
        AppLanguage.ES -> "Todos los jugadores excepto tu cuenta de propietario verán la pantalla de mantenimiento. ¿Continuar?"
    }
    val confirmDisableText = when (lang) {
        AppLanguage.AR -> "سيتم فتح اللعبة وإتاحة الدخول لجميع اللاعبين فوراً. هل تريد المتابعة؟"
        AppLanguage.EN -> "The game will immediately reopen for all players. Continue?"
        AppLanguage.FR -> "Le jeu rouvrira immédiatement pour tous les joueurs. Continuer ?"
        AppLanguage.ES -> "El juego volverá a abrirse para todos los jugadores. ¿Continuar?"
    }
    val confirmBtnText = when (lang) {
        AppLanguage.AR -> "تأكيد"
        AppLanguage.EN -> "Confirm"
        AppLanguage.FR -> "Confirmer"
        AppLanguage.ES -> "Confirmar"
    }
    val cancelBtnText = when (lang) {
        AppLanguage.AR -> "إلغاء"
        AppLanguage.EN -> "Cancel"
        AppLanguage.FR -> "Annuler"
        AppLanguage.ES -> "Cancelar"
    }

    fun applyMaintenanceChange(targetEnabled: Boolean) {
        if (isUpdating) return
        isUpdating = true
        scope.launch {
            val trimmed = customNotice.trim()
            val result = repository.setEnabled(
                enabled = targetEnabled,
                messageAr = if (lang == AppLanguage.AR) trimmed else null,
                messageEn = if (lang == AppLanguage.EN) trimmed else null,
                messageFr = if (lang == AppLanguage.FR) trimmed else null,
                messageEs = if (lang == AppLanguage.ES) trimmed else null
            )
            isUpdating = false
            result.onSuccess {
                val msg = if (targetEnabled) {
                    when (lang) {
                        AppLanguage.AR -> "تم تفعيل وضع الصيانة بنجاح"
                        AppLanguage.EN -> "Maintenance mode enabled"
                        AppLanguage.FR -> "Mode maintenance activé"
                        AppLanguage.ES -> "Modo mantenimiento activado"
                    }
                } else {
                    when (lang) {
                        AppLanguage.AR -> "تم إيقاف وضع الصيانة وفتح اللعبة"
                        AppLanguage.EN -> "Maintenance mode disabled — game is live"
                        AppLanguage.FR -> "Mode maintenance désactivé — jeu ouvert"
                        AppLanguage.ES -> "Modo mantenimiento desactivado — juego abierto"
                    }
                }
                onStatusMessage(msg)
            }.onFailure { err ->
                onStatusMessage(err.localizedMessage ?: strings.cloudErrorTitle)
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("maintenance_admin_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (config.enabled) EnemyCoralRed else HeritageGold.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = title,
                        tint = if (config.enabled) EnemyCoralRed else HeritageGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (config.enabled) EnemyCoralRed else AtlasEmerald).copy(alpha = 0.14f),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = statusBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (config.enabled) EnemyCoralRed else AtlasEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Switch(
                    checked = config.enabled,
                    enabled = !isUpdating,
                    onCheckedChange = { target -> pendingTargetState = target },
                    modifier = Modifier.testTag("maintenance_toggle_switch")
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = customNotice,
                onValueChange = { if (it.length <= 300) customNotice = it },
                label = { Text(noticeHint) },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("maintenance_message_input")
            )
        }
    }

    val pending = pendingTargetState
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { pendingTargetState = null },
            title = { Text(title) },
            text = { Text(if (pending) confirmEnableText else confirmDisableText) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingTargetState = null
                        applyMaintenanceChange(pending)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pending) EnemyCoralRed else AtlasEmerald
                    ),
                    modifier = Modifier.testTag("maintenance_confirm_button")
                ) {
                    Text(confirmBtnText, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingTargetState = null },
                    modifier = Modifier.testTag("maintenance_cancel_button")
                ) {
                    Text(cancelBtnText)
                }
            }
        )
    }
}
