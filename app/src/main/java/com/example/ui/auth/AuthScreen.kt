package com.example.ui.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Castle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.startPhoneVerification
import com.example.auth.verifyPhoneSmsCode
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.common.LanguageIconPicker
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.EnemyCoralRed
import com.example.ui.theme.HeritageGold
import kotlin.math.PI
import kotlin.math.sin
import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale

private fun countryFlag(region: String): String =
    region.uppercase(Locale.ROOT).map { char ->
        String(Character.toChars(0x1F1E6 + (char.code - 'A'.code)))
    }.joinToString("")

private data class EmberSpec(
    val xFraction: Float,
    val speed: Float,
    val phase: Float,
    val radiusDp: Float,
    val drift: Float
)

@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    musicEnabled: Boolean,
    onToggleMusic: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPhoneDialog by remember { mutableStateOf(false) }
    var phoneNumberInput by remember { mutableStateOf("") }
    var selectedPhoneRegion by remember { mutableStateOf("DZ") }
    var countryMenuExpanded by remember { mutableStateOf(false) }
    var showOtpDialog by remember { mutableStateOf(false) }
    var smsCodeInput by remember { mutableStateOf("") }
    var phoneVerificationId by remember { mutableStateOf<String?>(null) }
    val phoneNumberUtil = remember { PhoneNumberUtil.getInstance() }
    val phoneCountries = remember {
        phoneNumberUtil.supportedRegions
            .filter { it.length == 2 }
            .map { region -> region to phoneNumberUtil.getCountryCodeForRegion(region) }
            .distinctBy { it.first }
            .sortedBy { Locale("", it.first).displayCountry.lowercase(Locale.getDefault()) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    // Smooth GPU-only ambient animations (zero layout recomposition)
    val infiniteTransition = rememberInfiniteTransition(label = "auth_cinematic")
    val kenBurnsScale by infiniteTransition.animateFloat(
        initialValue = 1.03f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_scale"
    )
    val crestPulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_pulse"
    )
    val emberClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_clock"
    )

    val embers = remember {
        List(18) { i ->
            EmberSpec(
                xFraction = ((i * 37 + 11) % 94 + 3) / 100f,
                speed = 0.55f + (i % 5) * 0.20f,
                phase = (i * 0.17f) % 1f,
                radiusDp = 1.5f + (i % 4) * 0.8f,
                drift = 0.016f + (i % 3) * 0.010f
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1929))
    ) {
        // 1. Full-bleed AAA Maqam Echahid + Casbah Fortress key-art with subtle Ken Burns motion
        Image(
            painter = painterResource(id = R.drawable.img_login_maqam_splash_1797556666034),
            contentDescription = "Clash of DZ Maqam Echahid Fortress",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = kenBurnsScale
                    scaleY = kenBurnsScale
                }
        )

        // 2. Soothing velvet twilight-teal atmospheric scrim (eliminates sunset glare & maximizes title legibility)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xCC0A1C2E),
                            0.20f to Color(0x6E0C2236),
                            0.44f to Color(0x660B1E30),
                            0.65f to Color(0xCC0B1C2D),
                            0.84f to Color(0xF0091827),
                            1.00f to Color(0xFA071320)
                        )
                    )
                )
        )

        // 3. Soft floating golden-teal fireflies / embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            embers.forEach { ember ->
                val progress = (emberClock * ember.speed + ember.phase) % 1f
                val y = h * (1.05f - progress * 0.90f)
                val sway = sin((progress * 2f * PI + ember.phase * 6f).toDouble()).toFloat() * w * ember.drift
                val x = w * ember.xFraction + sway
                val alpha = (sin(progress * PI).toFloat().coerceIn(0f, 1f)) * 0.58f
                val r = ember.radiusDp.dp.toPx()
                drawCircle(
                    color = Color(0xFF5CE1B8).copy(alpha = alpha * 0.28f),
                    radius = r * 2.8f,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = Color(0xFFFFF1C1).copy(alpha = alpha),
                    radius = r,
                    center = Offset(x, y)
                )
            }
        }

        // 4. Main Foreground Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar: Single-Icon Language Picker + Calm Music Toggle (48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageIconPicker(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage,
                    darkSurface = true,
                    testTagPrefix = "auth_lang"
                )
                Spacer(Modifier.width(8.dp))

                // Calm Soundtrack Toggle Button (48dp target)
                Surface(
                    shape = CircleShape,
                    color = Color(0xC20A1C2E),
                    border = BorderStroke(1.dp, if (musicEnabled) Color(0xFF34E89E) else Color(0x55A7C0D6))
                ) {
                    IconButton(
                        onClick = onToggleMusic,
                        modifier = Modifier.testTag("auth_music_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (musicEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            contentDescription = "Toggle game music",
                            tint = if (musicEnabled) Color(0xFF4AF2AF) else Color(0xFF9EB5C9),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Center Hero: Maqam Echahid Emblem + High-Contrast Outlined Title Banner
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    // Soothing Emerald-Gold Radial Halo
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .graphicsLayer {
                                scaleX = crestPulse
                                scaleY = crestPulse
                                alpha = 0.72f
                            }
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0x8832E69E),
                                        Color(0x33F2C45A),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    // Maqam Echahid Official Game Emblem
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF0D1F36),
                        shadowElevation = 14.dp,
                        border = BorderStroke(
                            width = 3.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF5AF5B8),
                                    Color(0xFFF3C65F),
                                    Color(0xFF28B884)
                                )
                            )
                        ),
                        modifier = Modifier.size(92.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_icon_maqam_echahid_1797556666873),
                            contentDescription = "Maqam Echahid Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Sculpted High-Contrast Royal Navy Crest Plaque so "CLASH OF DZ" pops unmistakably!
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xE0071627),
                    shadowElevation = 12.dp,
                    border = BorderStroke(
                        width = 1.8.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF2BE59C),
                                Color(0xFFFFD86B),
                                Color(0xFF2BE59C)
                            )
                        )
                    )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                    ) {
                        // Crisp dark outline layer for razor-sharp pop
                        Text(
                            text = "CLASH OF DZ",
                            style = TextStyle(
                                fontSize = 34.sp,
                                letterSpacing = 2.2.sp,
                                fontWeight = FontWeight.Black,
                                drawStyle = Stroke(width = 9f, join = StrokeJoin.Round)
                            ),
                            color = Color(0xFF030A14)
                        )
                        // High-contrast Pure White + Vivid Emerald-Mint DZ foreground
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White)) {
                                    append("CLASH OF ")
                                }
                                withStyle(SpanStyle(color = Color(0xFF3BF5A9))) {
                                    append("DZ")
                                }
                            },
                            style = TextStyle(
                                fontSize = 34.sp,
                                letterSpacing = 2.2.sp,
                                fontWeight = FontWeight.Black
                            )
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Heritage Tagline Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC0A1C2E),
                    border = BorderStroke(1.dp, Color(0x7056D8B2))
                ) {
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFE7F6FF),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom Command Dock: Highlights + Heroic Beveled Sign-In Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xCC0C1E30),
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(Color(0x664CDAA6), Color(0x22FFFFFF))
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        ProFeatureRow(
                            icon = Icons.Rounded.Shield,
                            tint = HeritageGold,
                            text = strings.featureDefenses
                        )
                        ProFeatureRow(
                            icon = Icons.Rounded.Castle,
                            tint = Color(0xFF47DF9E),
                            text = strings.featureMaps
                        )
                        ProFeatureRow(
                            icon = Icons.Rounded.Lock,
                            tint = Color(0xFF5ADAF0),
                            text = strings.featureCloudEncrypted
                        )
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EnemyCoralRed.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, EnemyCoralRed.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFFC5BE),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                val buttonShape = RoundedCornerShape(18.dp)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Google / Gmail Sign-In Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(12.dp, buttonShape, ambientColor = Color(0x8813B874), spotColor = Color(0x9934E89E))
                            .clip(buttonShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = if (!isLoading) {
                                        listOf(
                                            Color(0xFF20C581),
                                            Color(0xFF119660),
                                            Color(0xFF0A6D45)
                                        )
                                    } else {
                                        listOf(
                                            Color(0xFF1A6D4E),
                                            Color(0xFF124D37)
                                        )
                                    }
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF9DFCD3), Color(0xFF26B87E))
                                ),
                                shape = buttonShape
                            )
                            .clickable(enabled = !isLoading) {
                                errorMessage = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isLoading = false
                                    }
                                )
                            }
                            .testTag("google_sign_in_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(20.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x3BFFFFFF), Color.Transparent)
                                    )
                                )
                        )

                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color(0xFFD5FFEC),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = Color(0xFFE0FFF2),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = strings.signInGoogle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    letterSpacing = 0.4.sp
                                )
                            }
                        }
                    }

                    // Phone Number Sign-In Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(12.dp, buttonShape, ambientColor = Color(0x88D4AF37), spotColor = Color(0x99FFD700))
                            .clip(buttonShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = if (!isLoading) {
                                        listOf(
                                            Color(0xFFD4AF37),
                                            Color(0xFFB8860B),
                                            Color(0xFF7A5900)
                                        )
                                    } else {
                                        listOf(
                                            Color(0xFF7A5900),
                                            Color(0xFF4D3800)
                                        )
                                    }
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFFFF1B0), Color(0xFFD4AF37))
                                ),
                                shape = buttonShape
                            )
                            .clickable(enabled = !isLoading) {
                                errorMessage = null
                                showPhoneDialog = true
                            }
                            .testTag("phone_sign_in_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(20.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x3BFFFFFF), Color.Transparent)
                                    )
                                )
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = Color(0xFFFFFCEB),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.signInPhone,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }
                }

    if (showPhoneDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoading) showPhoneDialog = false },
            containerColor = Color(0xFF102030),
            titleContentColor = HeritageGold,
            textContentColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = strings.enterPhoneNumberTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box {
                        TextButton(
                            onClick = { countryMenuExpanded = true },
                            enabled = !isLoading
                        ) {
                            val dialCode = phoneNumberUtil.getCountryCodeForRegion(selectedPhoneRegion)
                            Text(
                                text = "${countryFlag(selectedPhoneRegion)} ${Locale("", selectedPhoneRegion).displayCountry} (+${dialCode})",
                                color = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = countryMenuExpanded,
                            onDismissRequest = { countryMenuExpanded = false }
                        ) {
                            phoneCountries.forEach { (region, dialCode) ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${countryFlag(region)} ${Locale("", region).displayCountry} (+${dialCode})")
                                    },
                                    onClick = {
                                        selectedPhoneRegion = region
                                        countryMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = phoneNumberInput,
                        onValueChange = { phoneNumberInput = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' || ch == '-' || ch == '(' || ch == ')' } },
                        placeholder = { Text(strings.phoneNumberHint, color = Color.Gray) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                                tint = HeritageGold
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HeritageGold,
                            unfocusedBorderColor = Color(0xFF304558),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = EnemyCoralRed,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = "اختر الدولة أولاً، ثم أدخل رقمك المحلي. سنرسل رمز تحقق عبر SMS.",
                        color = Color(0xFFB5CCE0),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        try {
                            val parsed = phoneNumberUtil.parse(phoneNumberInput, selectedPhoneRegion)
                            if (!phoneNumberUtil.isValidNumberForRegion(parsed, selectedPhoneRegion)) {
                                errorMessage = "رقم الهاتف غير صالح لهذه الدولة. تحقق من الرقم ورمز الدولة."
                            } else {
                                val e164 = phoneNumberUtil.format(
                                    parsed,
                                    PhoneNumberUtil.PhoneNumberFormat.E164
                                )
                                isLoading = true
                                errorMessage = null
                                startPhoneVerification(
                                    context = context,
                                    e164PhoneNumber = e164,
                                    scope = scope,
                                    onCodeSent = { verificationId ->
                                        phoneVerificationId = verificationId
                                        smsCodeInput = ""
                                        isLoading = false
                                        showPhoneDialog = false
                                        showOtpDialog = true
                                    },
                                    onVerified = {
                                        isLoading = false
                                        showPhoneDialog = false
                                        showOtpDialog = false
                                        onAuthSuccess()
                                    },
                                    onError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    }
                                )
                            }
                        } catch (_: Exception) {
                            errorMessage = "أدخل رقم هاتف صحيحاً مع اختيار الدولة."
                        }
                    },
                    enabled = !isLoading
                ) {
                    Text("إرسال رمز SMS", color = HeritageGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPhoneDialog = false },
                    enabled = !isLoading
                ) {
                    Text(strings.cancel, color = Color.LightGray)
                }
            }
        )
    }

    if (showOtpDialog) {
        AlertDialog(
            onDismissRequest = { if (!isLoading) showOtpDialog = false },
            containerColor = Color(0xFF102030),
            titleContentColor = HeritageGold,
            textContentColor = Color.White,
            shape = RoundedCornerShape(22.dp),
            title = { Text("تأكيد رقم الهاتف", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("أدخل رمز التحقق المكوّن من 6 أرقام الذي أرسلناه إليك عبر SMS.")
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = EnemyCoralRed,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedTextField(
                        value = smsCodeInput,
                        onValueChange = { smsCodeInput = it.filter(Char::isDigit).take(6) },
                        placeholder = { Text("000000", color = Color.Gray) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HeritageGold,
                            unfocusedBorderColor = Color(0xFF304558),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val verificationId = phoneVerificationId
                        if (verificationId == null) {
                            errorMessage = "انتهت جلسة التحقق. أعد طلب رمز SMS."
                            showOtpDialog = false
                        } else {
                            isLoading = true
                            verifyPhoneSmsCode(
                                verificationId = verificationId,
                                smsCode = smsCodeInput,
                                scope = scope,
                                onVerified = {
                                    isLoading = false
                                    showOtpDialog = false
                                    phoneVerificationId = null
                                    onAuthSuccess()
                                },
                                onError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                }
                            )
                        }
                    },
                    enabled = !isLoading
                ) {
                    Text("تحقق ودخول", color = HeritageGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOtpDialog = false
                        showPhoneDialog = true
                    },
                    enabled = !isLoading
                ) {
                    Text("رجوع", color = Color.LightGray)
                }
            }
        )
    }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = Color(0xFF69DEB4),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.cloudSyncEncryptedNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFB5CCE0),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ProFeatureRow(icon: ImageVector, tint: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color(0xFFF0F6FC)
        )
    }
}
