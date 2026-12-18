package com.example.feature.maintenance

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminRepository
import com.example.i18n.AppLanguage
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.HeritageGold
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

internal fun FirebaseUser?.isVerifiedOwner(): Boolean {
    val user = this ?: return false
    val email = user.email?.trim()?.lowercase() ?: return false
    return user.isEmailVerified && email == AdminRepository.OWNER_EMAIL
}

@Composable
fun MaintenanceGate(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) { MaintenanceRepository.fromContext(context) }
    val maintenanceConfig by repository.observe()
        .collectAsStateWithLifecycle(initialValue = MaintenanceConfig(enabled = false))

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var ownerSignInRequested by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser.isVerifiedOwner()) {
                ownerSignInRequested = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val isOwner = currentUser.isVerifiedOwner()
    val allowOwnerLoginScreen = currentUser == null && ownerSignInRequested

    if (maintenanceConfig.enabled && !isOwner && !allowOwnerLoginScreen) {
        MaintenanceScreen(
            config = maintenanceConfig,
            language = language,
            showOwnerAccessAction = currentUser == null,
            onOwnerAccessClick = { ownerSignInRequested = true }
        )
    } else {
        content()
    }
}

@Composable
fun MaintenanceScreen(
    config: MaintenanceConfig,
    language: AppLanguage,
    showOwnerAccessAction: Boolean = false,
    onOwnerAccessClick: () -> Unit = {}
) {
    val ownerLoginLabel = when (language) {
        AppLanguage.AR -> "دخول المالك"
        AppLanguage.EN -> "Owner Sign In"
        AppLanguage.FR -> "Connexion propriétaire"
        AppLanguage.ES -> "Acceso propietario"
    }

    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(CasbahDeepNavy, Color(0xFF0A1624))
                    )
                )
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("maintenance_screen_card"),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF13263B)),
                border = BorderStroke(1.5.dp, HeritageGold.copy(alpha = 0.85f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(HeritageGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = MaintenanceConfig.defaultTitleFor(language),
                            tint = HeritageGold,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Text(
                        text = "Clash of DZ",
                        style = MaterialTheme.typography.labelLarge,
                        color = HeritageGold,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = MaintenanceConfig.defaultTitleFor(language),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0D1D2E),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = config.messageFor(language),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFD6E4F0),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    }

                    if (showOwnerAccessAction) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = onOwnerAccessClick,
                            modifier = Modifier.testTag("maintenance_owner_access_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = ownerLoginLabel,
                                    tint = HeritageGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = ownerLoginLabel,
                                    color = HeritageGold,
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
