package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.security.OwnerSecurityVault
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.EnemyCoralRed
import com.example.ui.theme.HeritageGold
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Cryptographic Owner Passphrase Gate protecting the Owner's live Admin & Encryption Vault.
 *
 * - Zero hardcoded passwords or PINs anywhere in source code.
 * - First launch for Owner: prompts to create a personal secret passphrase (6–64 chars).
 * - Subsequent launches: requires passphrase verification (PBKDF2-HMAC-SHA256 + AES-256-GCM verifier).
 * - Enforces brute-force lockout countdown after 5 wrong attempts.
 */
@Composable
fun OwnerVaultLockGate(
    isOwner: Boolean,
    ownerEmail: String,
    modifier: Modifier = Modifier,
    content: @Composable (onRequestLock: () -> Unit, onRequestChangeCode: () -> Unit) -> Unit
) {
    if (!isOwner) {
        content({}, {})
        return
    }

    val strings = LocalAppStrings.current
    val lang = strings.language
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    var loadingStatus by remember { mutableStateOf(true) }
    var isConfigured by remember { mutableStateOf(false) }
    var isUnlocked by remember { mutableStateOf(false) }
    var lockoutRemainingSec by remember { mutableLongStateOf(0L) }
    var showChangeCodeDialog by remember { mutableStateOf(false) }

    var inputCode by remember { mutableStateOf("") }
    var confirmCode by remember { mutableStateOf("") }
    var showChars by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val status = OwnerSecurityVault.loadLockStatus(context, db)
        isConfigured = status.isConfigured
        lockoutRemainingSec = status.lockoutRemainingSec
        loadingStatus = false
    }

    LaunchedEffect(lockoutRemainingSec) {
        if (lockoutRemainingSec > 0L) {
            delay(1000L)
            lockoutRemainingSec = OwnerSecurityVault.getLockoutRemainingSeconds(context)
        }
    }

    if (loadingStatus) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = HeritageGold)
        }
        return
    }

    if (isUnlocked) {
        content(
            {
                isUnlocked = false
                inputCode = ""
                errorMessage = null
            },
            {
                inputCode = ""
                confirmCode = ""
                errorMessage = null
                showChangeCodeDialog = true
            }
        )

        if (showChangeCodeDialog) {
            AlertDialog(
                onDismissRequest = { if (!busy) showChangeCodeDialog = false },
                title = {
                    Text(
                        text = when (lang) {
                            AppLanguage.AR -> "تغيير رمز قفل التشفير"
                            AppLanguage.FR -> "Changer le code du coffre"
                            AppLanguage.ES -> "Cambiar código de bóveda"
                            AppLanguage.EN -> "Rotate Owner Vault Code"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = inputCode,
                            onValueChange = { if (it.length <= 64) inputCode = it },
                            singleLine = true,
                            visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation(),
                            label = {
                                Text(
                                    when (lang) {
                                        AppLanguage.AR -> "الرمز الجديد (6 أحرف على الأقل)"
                                        AppLanguage.FR -> "Nouveau code (6 car. min)"
                                        AppLanguage.ES -> "Nuevo código (mín. 6 car.)"
                                        AppLanguage.EN -> "New Passphrase (min 6 chars)"
                                    }
                                )
                            }
                        )
                        OutlinedTextField(
                            value = confirmCode,
                            onValueChange = { if (it.length <= 64) confirmCode = it },
                            singleLine = true,
                            visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation(),
                            label = {
                                Text(
                                    when (lang) {
                                        AppLanguage.AR -> "تأكيد الرمز الجديد"
                                        AppLanguage.FR -> "Confirmer le nouveau code"
                                        AppLanguage.ES -> "Confirmar nuevo código"
                                        AppLanguage.EN -> "Confirm New Passphrase"
                                    }
                                )
                            }
                        )
                        if (errorMessage != null) {
                            Text(errorMessage.orEmpty(), color = EnemyCoralRed, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !busy && inputCode.trim().length >= 6 && inputCode == confirmCode,
                        onClick = {
                            busy = true
                            errorMessage = null
                            scope.launch {
                                val res = OwnerSecurityVault.setupOwnerPassphrase(context, db, ownerEmail, inputCode)
                                busy = false
                                res.onSuccess {
                                    showChangeCodeDialog = false
                                    inputCode = ""
                                    confirmCode = ""
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage
                                }
                            }
                        }
                    ) {
                        Text(strings.saveBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { if (!busy) showChangeCodeDialog = false }) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }
        return
    }

    // Locked or First-Time Setup Screen
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("owner_vault_lock_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, HeritageGold)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(CasbahDeepNavy),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isConfigured) Icons.Rounded.Lock else Icons.Rounded.Key,
                        contentDescription = null,
                        tint = HeritageGold,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = if (isConfigured) {
                        when (lang) {
                            AppLanguage.AR -> "قفل التشفير الخاص بالمالك"
                            AppLanguage.FR -> "Coffre Chiffré du Propriétaire"
                            AppLanguage.ES -> "Bóveda Cifrada del Propietario"
                            AppLanguage.EN -> "Owner Encryption Vault Lock"
                        }
                    } else {
                        when (lang) {
                            AppLanguage.AR -> "إنشاء رمز قفل التشفير الخاص بك"
                            AppLanguage.FR -> "Créer votre code secret de chiffrement"
                            AppLanguage.ES -> "Crear tu código secreto de cifrado"
                            AppLanguage.EN -> "Create Your Owner Vault Passphrase"
                        }
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isConfigured) {
                        when (lang) {
                            AppLanguage.AR -> "أدخل رمزك السري الشخصي لفتح لوحة التحكم والتشفير. الرمز محمي بـ PBKDF2 + AES-256-GCM."
                            AppLanguage.FR -> "Entrez votre code secret personnel pour déverrouiller le panneau et le chiffrement."
                            AppLanguage.ES -> "Ingresa tu código secreto personal para desbloquear el panel y el cifrado."
                            AppLanguage.EN -> "Enter your personal secret passphrase to unlock Owner Admin & Vault controls (PBKDF2 + AES-256-GCM)."
                        }
                    } else {
                        when (lang) {
                            AppLanguage.AR -> "اختر رمزاً سرياً خاصاً بك (6 أحرف أو أرقام على الأقل). لا يوجد أي رمز افتراضي محفوظ في الكود — أنت وحدك تملكه."
                            AppLanguage.FR -> "Choisissez un code personnel (6 caractères min.). Aucun code par défaut n'est stocké dans l'app."
                            AppLanguage.ES -> "Elige un código personal (mín. 6 caracteres). No existe ningún código predeterminado en la app."
                            AppLanguage.EN -> "Choose your personal secret code (6+ chars). Zero default codes exist in source code — only you hold the key."
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    value = inputCode,
                    onValueChange = { if (it.length <= 64) inputCode = it },
                    singleLine = true,
                    enabled = !busy && lockoutRemainingSec == 0L,
                    visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showChars = !showChars }) {
                            Icon(
                                imageVector = if (showChars) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle visibility"
                            )
                        }
                    },
                    label = {
                        Text(
                            when (lang) {
                                AppLanguage.AR -> "الرمز السري"
                                AppLanguage.FR -> "Code secret"
                                AppLanguage.ES -> "Código secreto"
                                AppLanguage.EN -> "Secret Passphrase"
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_vault_passphrase_input")
                )

                if (!isConfigured) {
                    OutlinedTextField(
                        value = confirmCode,
                        onValueChange = { if (it.length <= 64) confirmCode = it },
                        singleLine = true,
                        enabled = !busy,
                        visualTransformation = if (showChars) VisualTransformation.None else PasswordVisualTransformation(),
                        label = {
                            Text(
                                when (lang) {
                                    AppLanguage.AR -> "تأكيد الرمز السري"
                                    AppLanguage.FR -> "Confirmer le code"
                                    AppLanguage.ES -> "Confirmar código"
                                    AppLanguage.EN -> "Confirm Passphrase"
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_vault_confirm_input")
                    )
                }

                if (lockoutRemainingSec > 0L) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EnemyCoralRed.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.AR -> "تم القفل مؤقتاً للحماية من الاختراق — انتظر $lockoutRemainingSec ثانية"
                                AppLanguage.FR -> "Verrouillage temporaire anti-intrusion — patientez ${lockoutRemainingSec}s"
                                AppLanguage.ES -> "Bloqueo temporal de seguridad — espera ${lockoutRemainingSec}s"
                                AppLanguage.EN -> "Temporary brute-force lockout — wait ${lockoutRemainingSec}s"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = EnemyCoralRed,
                            modifier = Modifier.padding(10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = EnemyCoralRed,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        errorMessage = null
                        if (!isConfigured) {
                            if (inputCode.trim().length < 6) {
                                errorMessage = when (lang) {
                                    AppLanguage.AR -> "يجب أن يتكون الرمز من 6 أحرف أو أرقام على الأقل."
                                    AppLanguage.FR -> "Le code doit contenir au moins 6 caractères."
                                    AppLanguage.ES -> "El código debe tener al menos 6 caracteres."
                                    AppLanguage.EN -> "Passphrase must be at least 6 characters."
                                }
                                return@Button
                            }
                            if (inputCode != confirmCode) {
                                errorMessage = when (lang) {
                                    AppLanguage.AR -> "الرمزان غير متطابقين."
                                    AppLanguage.FR -> "Les codes ne correspondent pas."
                                    AppLanguage.ES -> "Los códigos no coinciden."
                                    AppLanguage.EN -> "Passphrases do not match."
                                }
                                return@Button
                            }
                            busy = true
                            scope.launch {
                                val res = OwnerSecurityVault.setupOwnerPassphrase(context, db, ownerEmail, inputCode)
                                busy = false
                                res.onSuccess {
                                    isConfigured = true
                                    isUnlocked = true
                                    inputCode = ""
                                    confirmCode = ""
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Failed to save vault lock."
                                }
                            }
                        } else {
                            val ok = OwnerSecurityVault.verifyPassphrase(context, inputCode)
                            if (ok) {
                                isUnlocked = true
                                inputCode = ""
                                errorMessage = null
                            } else {
                                lockoutRemainingSec = OwnerSecurityVault.getLockoutRemainingSeconds(context)
                                errorMessage = when (lang) {
                                    AppLanguage.AR -> "الرمز السري غير صحيح."
                                    AppLanguage.FR -> "Code secret incorrect."
                                    AppLanguage.ES -> "Código secreto incorrecto."
                                    AppLanguage.EN -> "Incorrect passphrase."
                                }
                            }
                        }
                    },
                    enabled = !busy && lockoutRemainingSec == 0L && inputCode.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_vault_unlock_button")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isConfigured) {
                            when (lang) {
                                AppLanguage.AR -> "فتح لوحة المالك"
                                AppLanguage.FR -> "Déverrouiller"
                                AppLanguage.ES -> "Desbloquear"
                                AppLanguage.EN -> "Unlock Owner Vault"
                            }
                        } else {
                            when (lang) {
                                AppLanguage.AR -> "حفظ وقفل التشفير"
                                AppLanguage.FR -> "Activer le verrou chiffré"
                                AppLanguage.ES -> "Activar bloqueo cifrado"
                                AppLanguage.EN -> "Set & Activate Vault Lock"
                            }
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
