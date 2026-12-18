package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.RewardedAdManager
import com.example.audio.BattleSfxType
import com.example.audio.BattleSoundEffects
import com.example.audio.GameMusicPlayer
import com.example.auth.signOutFromApp
import com.example.billing.PlayBillingManager
import com.example.data.AdminRepository
import com.example.data.AdminRole
import com.example.data.PlayerRepository
import com.example.feature.maintenance.MaintenanceGate
import com.example.game.model.DefenseType
import com.example.game.model.MapConfig
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.bannedScreenSubtitle
import com.example.i18n.bannedScreenTitle
import com.example.i18n.navAdmin
import com.example.i18n.stringsFor
import com.example.security.SecureVault
import com.example.ui.admin.AdminControlPanelScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.battle.BattleScreen
import com.example.ui.global.ClansHubDialog
import com.example.ui.global.GlobalLeaderboardDialog
import com.example.ui.global.HeritageCodexDialog
import com.example.ui.global.HeroUpgradeDialog
import com.example.ui.legal.CURRENT_LEGAL_CONSENT_VERSION
import com.example.ui.legal.LegalConsentScreen
import com.example.ui.maps.MapsTabScreen
import com.example.ui.missions.MissionsTabScreen
import com.example.ui.profile.ProfileTabScreen
import com.example.ui.shop.ShopTabScreen
import com.example.ui.theme.ClashOfDzTheme
import com.example.ui.tutorial.NewPlayerGuideDialog
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.BattleViewModel
import com.example.viewmodel.PlayerViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val PREF_KEY_APP_LANG = "app_lang"
private const val PREF_KEY_MUSIC_ENABLED = "music_enabled"
private const val PREF_KEY_MUSIC_VOLUME = "music_volume"
private const val PREF_KEY_SFX_ENABLED = "sfx_enabled"
private const val PREF_KEY_SFX_VOLUME = "sfx_volume"
private const val PREF_KEY_LEGAL_VERSION = "legal_consent_version"
private const val PREF_KEY_LEGAL_ACCEPTED_AT = "legal_consent_accepted_at"

class MainActivity : ComponentActivity() {
    private lateinit var rewardedAdManager: RewardedAdManager
    private lateinit var playBillingManager: PlayBillingManager
    private lateinit var gameMusicPlayer: GameMusicPlayer
    private lateinit var battleSoundEffects: BattleSoundEffects

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        rewardedAdManager = RewardedAdManager(applicationContext)
        playBillingManager = PlayBillingManager(applicationContext)

        val initialMusicOn = SecureVault.getEncryptedPref(applicationContext, PREF_KEY_MUSIC_ENABLED) != "false"
        val initialMusicVol = SecureVault.getEncryptedPref(applicationContext, PREF_KEY_MUSIC_VOLUME)
            ?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.72f
        val initialSfxOn = SecureVault.getEncryptedPref(applicationContext, PREF_KEY_SFX_ENABLED) != "false"
        val initialSfxVol = SecureVault.getEncryptedPref(applicationContext, PREF_KEY_SFX_VOLUME)
            ?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.80f

        val savedLegalVer = SecureVault.getEncryptedPref(applicationContext, PREF_KEY_LEGAL_VERSION) ?: ""
        val savedLegalTs = SecureVault.getEncryptedPref(applicationContext, PREF_KEY_LEGAL_ACCEPTED_AT)
            ?.toLongOrNull() ?: 0L

        gameMusicPlayer = GameMusicPlayer(
            initialEnabled = initialMusicOn,
            initialVolume = initialMusicVol
        ).also {
            it.startIfEnabled()
        }
        battleSoundEffects = BattleSoundEffects(
            initialEnabled = initialSfxOn,
            initialVolume = initialSfxVol
        )

        setContent {
            val context = LocalContext.current
            var appLanguage by remember {
                val savedCode = SecureVault.getEncryptedPref(context, PREF_KEY_APP_LANG)
                mutableStateOf(
                    if (savedCode.isNullOrBlank()) AppLanguage.detectFromDeviceLocale()
                    else AppLanguage.fromCode(savedCode)
                )
            }
            var musicEnabled by remember { mutableStateOf(initialMusicOn) }
            var musicVolume by remember { mutableFloatStateOf(initialMusicVol) }
            var sfxEnabled by remember { mutableStateOf(initialSfxOn) }
            var sfxVolume by remember { mutableFloatStateOf(initialSfxVol) }
            var legalVersion by remember { mutableStateOf(savedLegalVer) }
            var legalAcceptedAtMs by remember { mutableStateOf(savedLegalTs) }

            val appStrings = remember(appLanguage) { stringsFor(appLanguage) }
            val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            val onSelectLanguage: (AppLanguage) -> Unit = { chosen ->
                appLanguage = chosen
                SecureVault.putEncryptedPref(context, PREF_KEY_APP_LANG, chosen.code)
            }
            val onToggleMusic: () -> Unit = {
                val next = !musicEnabled
                musicEnabled = next
                SecureVault.putEncryptedPref(context, PREF_KEY_MUSIC_ENABLED, next.toString())
                gameMusicPlayer.setEnabled(next)
            }
            val onMusicVolumeChange: (Float) -> Unit = { vol ->
                val clamped = vol.coerceIn(0f, 1f)
                musicVolume = clamped
                val enabled = clamped > 0.01f
                if (musicEnabled != enabled) {
                    musicEnabled = enabled
                    SecureVault.putEncryptedPref(context, PREF_KEY_MUSIC_ENABLED, enabled.toString())
                    gameMusicPlayer.setEnabled(enabled)
                }
                SecureVault.putEncryptedPref(context, PREF_KEY_MUSIC_VOLUME, clamped.toString())
                gameMusicPlayer.setVolume(clamped)
            }
            val onToggleSfx: () -> Unit = {
                val next = !sfxEnabled
                sfxEnabled = next
                SecureVault.putEncryptedPref(context, PREF_KEY_SFX_ENABLED, next.toString())
                battleSoundEffects.setEnabled(next)
            }
            val onSfxVolumeChange: (Float) -> Unit = { vol ->
                val clamped = vol.coerceIn(0f, 1f)
                sfxVolume = clamped
                val enabled = clamped > 0.01f
                if (sfxEnabled != enabled) {
                    sfxEnabled = enabled
                    SecureVault.putEncryptedPref(context, PREF_KEY_SFX_ENABLED, enabled.toString())
                    battleSoundEffects.setEnabled(enabled)
                }
                SecureVault.putEncryptedPref(context, PREF_KEY_SFX_VOLUME, clamped.toString())
                battleSoundEffects.setVolume(clamped)
            }

            ClashOfDzTheme {
                CompositionLocalProvider(
                    LocalAppStrings provides appStrings,
                    LocalLayoutDirection provides layoutDirection
                ) {
                    MaintenanceGate(language = appLanguage) {
                        if (legalVersion != CURRENT_LEGAL_CONSENT_VERSION) {
                            LegalConsentScreen(
                                selectedLanguage = appLanguage,
                                onSelectLanguage = onSelectLanguage,
                                onAcceptTerms = {
                                    val nowMs = System.currentTimeMillis()
                                    legalVersion = CURRENT_LEGAL_CONSENT_VERSION
                                    legalAcceptedAtMs = nowMs
                                    SecureVault.putEncryptedPref(context, PREF_KEY_LEGAL_VERSION, CURRENT_LEGAL_CONSENT_VERSION)
                                    SecureVault.putEncryptedPref(context, PREF_KEY_LEGAL_ACCEPTED_AT, nowMs.toString())
                                }
                            )
                        } else {
                            ClashOfDzRoot(
                                rewardedAdManager = rewardedAdManager,
                                playBillingManager = playBillingManager,
                                gameMusicPlayer = gameMusicPlayer,
                                battleSoundEffects = battleSoundEffects,
                                musicEnabled = musicEnabled,
                                musicVolume = musicVolume,
                                sfxEnabled = sfxEnabled,
                                sfxVolume = sfxVolume,
                                legalConsentVersion = legalVersion,
                                legalAcceptedAtMs = legalAcceptedAtMs,
                                onToggleMusic = onToggleMusic,
                                onMusicVolumeChange = onMusicVolumeChange,
                                onToggleSfx = onToggleSfx,
                                onSfxVolumeChange = onSfxVolumeChange,
                                selectedLanguage = appLanguage,
                                onSelectLanguage = onSelectLanguage
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::gameMusicPlayer.isInitialized) {
            gameMusicPlayer.onAppResumed()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::gameMusicPlayer.isInitialized) {
            gameMusicPlayer.onAppPaused()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::playBillingManager.isInitialized) {
            playBillingManager.endConnection()
        }
        if (::gameMusicPlayer.isInitialized) {
            gameMusicPlayer.release()
        }
        if (::battleSoundEffects.isInitialized) {
            battleSoundEffects.release()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private enum class HomeTab(val icon: ImageVector, val tag: String) {
    MAPS(Icons.Rounded.Map, "nav_tab_maps"),
    MISSIONS(Icons.Rounded.AssignmentTurnedIn, "nav_tab_missions"),
    SHOP(Icons.Rounded.Storefront, "nav_tab_shop"),
    PROFILE(Icons.Rounded.Person, "nav_tab_profile"),
    ADMIN(Icons.Rounded.AdminPanelSettings, "nav_tab_admin")
}

@Composable
fun ClashOfDzRoot(
    rewardedAdManager: RewardedAdManager,
    playBillingManager: PlayBillingManager,
    gameMusicPlayer: GameMusicPlayer,
    battleSoundEffects: BattleSoundEffects,
    musicEnabled: Boolean,
    musicVolume: Float,
    sfxEnabled: Boolean,
    sfxVolume: Float,
    legalConsentVersion: String,
    legalAcceptedAtMs: Long,
    onToggleMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onToggleSfx: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        LaunchedEffect(Unit) { gameMusicPlayer.setBattleMode(false) }
        AuthScreen(
            selectedLanguage = selectedLanguage,
            onSelectLanguage = onSelectLanguage,
            musicEnabled = musicEnabled,
            onToggleMusic = onToggleMusic,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedClashOfDzApp(
                currentUserId = user.uid,
                userEmail = user.email,
                initialDisplayName = user.displayName,
                rewardedAdManager = rewardedAdManager,
                playBillingManager = playBillingManager,
                gameMusicPlayer = gameMusicPlayer,
                battleSoundEffects = battleSoundEffects,
                musicEnabled = musicEnabled,
                musicVolume = musicVolume,
                sfxEnabled = sfxEnabled,
                sfxVolume = sfxVolume,
                legalConsentVersion = legalConsentVersion,
                legalAcceptedAtMs = legalAcceptedAtMs,
                onToggleMusic = onToggleMusic,
                onMusicVolumeChange = onMusicVolumeChange,
                onToggleSfx = onToggleSfx,
                onSfxVolumeChange = onSfxVolumeChange,
                selectedLanguage = selectedLanguage,
                onSelectLanguage = onSelectLanguage
            )
        }
    }
}

@Composable
private fun AuthenticatedClashOfDzApp(
    currentUserId: String,
    userEmail: String?,
    initialDisplayName: String?,
    rewardedAdManager: RewardedAdManager,
    playBillingManager: PlayBillingManager,
    gameMusicPlayer: GameMusicPlayer,
    battleSoundEffects: BattleSoundEffects,
    musicEnabled: Boolean,
    musicVolume: Float,
    sfxEnabled: Boolean,
    sfxVolume: Float,
    legalConsentVersion: String,
    legalAcceptedAtMs: Long,
    onToggleMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onToggleSfx: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(context) {
        val databaseId = context.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(databaseId)
    }

    val adminRole by remember(currentUserId, userEmail) {
        AdminRepository(db).observeAdminRole(userEmail)
    }.collectAsStateWithLifecycle(initialValue = AdminRole.NONE)

    val playerViewModel: PlayerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                PlayerViewModel(
                    repository = PlayerRepository(firestore),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    legalConsentVersion = legalConsentVersion,
                    legalAcceptedAtMs = legalAcceptedAtMs
                )
            }
        }
    )

    val adminViewModel: AdminViewModel? = if (adminRole != AdminRole.NONE) {
        viewModel(
            key = "${currentUserId}_admin_${adminRole.name}",
            factory = viewModelFactory {
                initializer {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    AdminViewModel(
                        appContext = app.applicationContext,
                        repository = AdminRepository(firestore),
                        userEmail = userEmail,
                        role = adminRole
                    )
                }
            }
        )
    } else {
        null
    }

    val profileState by playerViewModel.profileState.collectAsStateWithLifecycle()
    val recentBattlesState by playerViewModel.recentBattlesState.collectAsStateWithLifecycle()
    val friends by playerViewModel.friendsState.collectAsStateWithLifecycle()
    val inspectedFriend by playerViewModel.inspectedFriend.collectAsStateWithLifecycle()
    val loadingFriendWall by playerViewModel.loadingFriendWall.collectAsStateWithLifecycle()
    val leaderboardState by playerViewModel.leaderboardState.collectAsStateWithLifecycle()
    val clans by playerViewModel.clansState.collectAsStateWithLifecycle()
    val clanMembers by playerViewModel.clanMembersState.collectAsStateWithLifecycle()
    val feedback by playerViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val latestProfile by rememberUpdatedState((profileState as? UiState.Success)?.data)
    val latestStrings by rememberUpdatedState(strings)

    DisposableEffect(playBillingManager, currentUserId) {
        playBillingManager.setListeners(
            onVerifiedPurchase = { verified ->
                val currentProfile = latestProfile
                if (currentProfile != null) {
                    playerViewModel.creditGooglePlayPurchase(currentProfile, verified, latestStrings)
                }
            },
            onPurchaseError = { errorMsg ->
                playerViewModel.postFeedback(errorMsg)
            }
        )
        onDispose {
            playBillingManager.setListeners(
                onVerifiedPurchase = {},
                onPurchaseError = {}
            )
        }
    }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            playerViewModel.clearFeedback()
        }
    }

    if (adminViewModel != null) {
        val adminFeedback by adminViewModel.feedbackMessage.collectAsStateWithLifecycle()
        LaunchedEffect(adminFeedback) {
            val msg = adminFeedback
            if (msg != null) {
                snackbarHostState.showSnackbar(msg)
                adminViewModel.clearFeedback()
            }
        }
    }

    var currentTab by remember { mutableStateOf(HomeTab.MAPS) }
    var activeBattleMap by remember { mutableStateOf<MapConfig?>(null) }
    var battleSessionCounter by remember { mutableIntStateOf(0) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showLeaderboardDialog by remember { mutableStateOf(false) }
    var showCodexDialog by remember { mutableStateOf(false) }
    var showHeroDialog by remember { mutableStateOf(false) }
    var showClansDialog by remember { mutableStateOf(false) }

    LaunchedEffect(activeBattleMap != null) {
        gameMusicPlayer.setBattleMode(activeBattleMap != null)
    }

    LaunchedEffect(adminRole) {
        if (adminRole == AdminRole.NONE && currentTab == HomeTab.ADMIN) {
            currentTab = HomeTab.MAPS
        }
    }

    when (val state = profileState) {
        UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = strings.loadingCastle,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = strings.cloudErrorTitle,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            signOutFromApp(credentialManager, scope)
                        }
                    ) {
                        Text(strings.retrySignIn)
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile = state.data
            val battleMap = activeBattleMap

            if (profile.accountStatus == "banned" && adminRole != AdminRole.OWNER) {
                BannedAccountScreen(
                    banReason = profile.banReason,
                    onSignOut = { signOutFromApp(credentialManager, scope) }
                )
            } else if (battleMap != null) {
                val battleKey = "${currentUserId}_${battleMap.id}_$battleSessionCounter"
                val cardLevels = remember(
                    profile.archerCardLevel,
                    profile.cannonCardLevel,
                    profile.frostCardLevel,
                    profile.lightningCardLevel
                ) {
                    mapOf(
                        DefenseType.ARCHER to profile.archerCardLevel.toInt(),
                        DefenseType.CANNON to profile.cannonCardLevel.toInt(),
                        DefenseType.FROST to profile.frostCardLevel.toInt(),
                        DefenseType.LIGHTNING to profile.lightningCardLevel.toInt()
                    )
                }
                val battleViewModel: BattleViewModel = viewModel(
                    key = battleKey,
                    factory = viewModelFactory {
                        initializer {
                            BattleViewModel(
                                map = battleMap,
                                cardLevels = cardLevels,
                                initialShowTips = !profile.tutorialCompleted,
                                heroLevel = profile.heroLevel.toInt()
                            )
                        }
                    }
                )
                BattleScreen(
                    battleViewModel = battleViewModel,
                    profile = profile,
                    musicEnabled = musicEnabled,
                    onToggleMusic = onToggleMusic,
                    battleSoundEffects = battleSoundEffects,
                    onBattleFinished = { won, stars, kills, hpPct, gold, gems, waveReached ->
                        playerViewModel.recordBattleResult(
                            profile = profile,
                            mapId = battleMap.id,
                            won = won,
                            stars = stars,
                            kills = kills,
                            castleHpPercent = hpPct,
                            rewardGold = gold,
                            rewardGems = gems,
                            waveReached = waveReached
                        )
                    },
                    onRescueCastleRequested = { onSuccess ->
                        playerViewModel.spendGemsForRescue(profile, onSuccess)
                    },
                    onReplayBattle = {
                        battleSessionCounter++
                    },
                    onExitBattle = {
                        activeBattleMap = null
                    }
                )
            } else {
                val visibleTabs = remember(adminRole) {
                    if (adminRole != AdminRole.NONE) {
                        HomeTab.entries
                    } else {
                        HomeTab.entries.filter { it != HomeTab.ADMIN }
                    }
                }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar {
                            visibleTabs.forEach { tab ->
                                val label = when (tab) {
                                    HomeTab.MAPS -> strings.navMaps
                                    HomeTab.MISSIONS -> strings.navMissions
                                    HomeTab.SHOP -> strings.navShop
                                    HomeTab.PROFILE -> strings.navProfile
                                    HomeTab.ADMIN -> strings.navAdmin
                                }
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = label) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Crossfade(
                        targetState = currentTab,
                        animationSpec = tween(durationMillis = 200),
                        label = "home_tab_crossfade"
                    ) { activeTab ->
                    when (activeTab) {
                        HomeTab.MAPS -> {
                            MapsTabScreen(
                                profile = profile,
                                musicEnabled = musicEnabled,
                                onToggleMusic = onToggleMusic,
                                onPlayMap = { selectedMap ->
                                    battleSessionCounter++
                                    activeBattleMap = selectedMap
                                },
                                onOpenGuide = { showGuideDialog = true },
                                onSkipGuide = { playerViewModel.setTutorialCompleted(true) },
                                onOpenLeaderboard = { showLeaderboardDialog = true },
                                onOpenCodex = { showCodexDialog = true },
                                onOpenHero = { showHeroDialog = true },
                                onOpenClans = { showClansDialog = true },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        HomeTab.MISSIONS -> {
                            MissionsTabScreen(
                                profile = profile,
                                missions = playerViewModel.buildDailyMissions(profile, strings),
                                canClaimDailyLogin = playerViewModel.canClaimDailyLogin(profile),
                                freeChestRemainingSec = playerViewModel.remainingFreeChestSeconds(profile),
                                onClaimDailyLogin = { playerViewModel.claimDailyLogin(profile, strings) },
                                onClaimFreeChest = { playerViewModel.claimFreeChest(profile, strings) },
                                onOpenRareChest = { playerViewModel.openRareChest(profile, strings) },
                                onClaimMission = { mission -> playerViewModel.claimMission(profile, mission, strings) },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        HomeTab.SHOP -> {
                            LaunchedEffect(rewardedAdManager) {
                                rewardedAdManager.initializeAndPreload()
                            }
                            LaunchedEffect(playBillingManager) {
                                playBillingManager.connectAndLoadProducts()
                            }
                            val adLoadState by rewardedAdManager.loadState.collectAsStateWithLifecycle()
                            val billingStatus by playBillingManager.status.collectAsStateWithLifecycle()
                            val gemPackPrices by playBillingManager.formattedPrices.collectAsStateWithLifecycle()
                            val storeProductsReady by playBillingManager.storeProductsReady.collectAsStateWithLifecycle()
                            ShopTabScreen(
                                profile = profile,
                                adLoadState = adLoadState,
                                adsWatchedToday = playerViewModel.adsWatchedToday(profile),
                                billingStatus = billingStatus,
                                gemPackPrices = gemPackPrices,
                                storeProductsReady = storeProductsReady,
                                onWatchRewardedAd = {
                                    val activity = context.findActivity()
                                    if (activity != null) {
                                        rewardedAdManager.showAd(
                                            activity = activity,
                                            onRewardEarned = { gems ->
                                                playerViewModel.claimRewardedAdGems(profile, gems, strings)
                                            },
                                            onDismissedWithoutReward = {
                                                val msg = when (strings.language) {
                                                    AppLanguage.AR -> "يجب إكمال مشاهدة الإعلان بالكامل للحصول على الجواهر."
                                                    AppLanguage.EN -> "Watch the full ad to earn your Gem reward."
                                                    AppLanguage.FR -> "Regardez la pub jusqu'à la fin pour gagner les gemmes."
                                                    AppLanguage.ES -> "Mira el anuncio completo para ganar tus gemas."
                                                }
                                                playerViewModel.postFeedback(msg)
                                            },
                                            onFailedToShow = {
                                                val msg = when (strings.language) {
                                                    AppLanguage.AR -> "تعذّر عرض الإعلان حالياً، حاول بعد لحظات."
                                                    AppLanguage.EN -> "Ad unavailable right now. Please try again shortly."
                                                    AppLanguage.FR -> "Publicité indisponible pour le moment. Réessayez."
                                                    AppLanguage.ES -> "Anuncio no disponible ahora. Intenta en un momento."
                                                }
                                                playerViewModel.postFeedback(msg)
                                            }
                                        )
                                    }
                                },
                                onRetryLoadAd = { rewardedAdManager.preloadAd() },
                                onBuyGemPack = { pack ->
                                    val activity = context.findActivity()
                                    val launched = if (activity != null) {
                                        playBillingManager.launchPurchaseFlow(activity, pack.productId)
                                    } else {
                                        false
                                    }
                                    if (!launched) {
                                        val msg = when (strings.language) {
                                            AppLanguage.AR -> "بوابة الدفع Google Play / Visa جاهزة وتُفعَّل تلقائياً بعد نشر حزمة (${pack.productId}) في Google Play Console."
                                            AppLanguage.EN -> "Google Play / Visa checkout activates automatically once product (${pack.productId}) is published in Google Play Console."
                                            AppLanguage.FR -> "Le paiement Google Play / Visa s'active dès que (${pack.productId}) est publié dans Google Play Console."
                                            AppLanguage.ES -> "El pago con Google Play / Visa se activa al publicar (${pack.productId}) en Google Play Console."
                                        }
                                        playerViewModel.postFeedback(msg)
                                    }
                                },
                                onUpgradeCard = { def -> playerViewModel.upgradeDefenseCard(profile, def.key, strings) },
                                onBuyOrEquipSkin = { skin -> playerViewModel.buyOrEquipSkin(profile, skin, strings) },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        HomeTab.PROFILE -> {
                            val battles = (recentBattlesState as? UiState.Success)?.data ?: emptyList()
                            ProfileTabScreen(
                                profile = profile,
                                recentBattles = battles,
                                friends = friends,
                                inspectedFriend = inspectedFriend,
                                loadingFriendWall = loadingFriendWall,
                                selectedLanguage = selectedLanguage,
                                musicEnabled = musicEnabled,
                                musicVolume = musicVolume,
                                sfxEnabled = sfxEnabled,
                                sfxVolume = sfxVolume,
                                onSelectLanguage = onSelectLanguage,
                                onToggleMusic = onToggleMusic,
                                onMusicVolumeChange = onMusicVolumeChange,
                                onToggleSfx = onToggleSfx,
                                onSfxVolumeChange = onSfxVolumeChange,
                                onPreviewSfx = { battleSoundEffects.play(BattleSfxType.TOWER_UPGRADE) },
                                onUpdateFullProfile = { dName, fName, lName, age, gender, bio, avatarKey, photo, countryCode ->
                                    playerViewModel.updateFullProfile(
                                        profile = profile,
                                        displayName = dName,
                                        firstName = fName,
                                        lastName = lName,
                                        age = age,
                                        gender = gender,
                                        bio = bio,
                                        avatarKey = avatarKey,
                                        customAvatarBase64 = photo,
                                        strings = strings,
                                        countryCode = countryCode
                                    )
                                },
                                onTogglePinAchievement = { achId ->
                                    playerViewModel.togglePinnedAchievement(profile, achId, strings)
                                },
                                onAddFriendByTag = { rawTag ->
                                    playerViewModel.addFriendByTag(profile, rawTag, strings)
                                },
                                onInspectFriend = { friendTag ->
                                    playerViewModel.inspectFriendWall(friendTag, strings)
                                },
                                onDismissInspectedFriend = {
                                    playerViewModel.dismissInspectedFriend()
                                },
                                onRemoveFriend = { friendTag ->
                                    playerViewModel.removeFriend(friendTag, strings)
                                },
                                onPostFeedback = { msg ->
                                    playerViewModel.postFeedback(msg)
                                },
                                onOpenGuide = { showGuideDialog = true },
                                onDeleteAccount = {
                                    playerViewModel.deleteAccountData(profile.resolvedPlayerTag, strings) {
                                        signOutFromApp(credentialManager, scope)
                                    }
                                },
                                onSignOut = {
                                    signOutFromApp(credentialManager, scope)
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                        HomeTab.ADMIN -> {
                            if (adminViewModel != null) {
                                AdminControlPanelScreen(
                                    adminViewModel = adminViewModel,
                                    modifier = Modifier.padding(innerPadding)
                                )
                            }
                        }
                    }
                    }
                }

                if (showGuideDialog) {
                    NewPlayerGuideDialog(
                        onDismiss = { showGuideDialog = false },
                        onComplete = {
                            showGuideDialog = false
                            if (!profile.tutorialCompleted) {
                                playerViewModel.setTutorialCompleted(true)
                            }
                        }
                    )
                }

                if (showLeaderboardDialog) {
                    GlobalLeaderboardDialog(
                        profile = profile,
                        leaderboardState = leaderboardState,
                        onRefresh = { countryFilter -> playerViewModel.refreshLeaderboard(countryFilter) },
                        onDismiss = { showLeaderboardDialog = false }
                    )
                }

                if (showCodexDialog) {
                    HeritageCodexDialog(
                        profile = profile,
                        onClaimCodex = { entry -> playerViewModel.claimCodexEntry(profile, entry, strings) },
                        onDismiss = { showCodexDialog = false }
                    )
                }

                if (showHeroDialog) {
                    HeroUpgradeDialog(
                        profile = profile,
                        onUpgradeHero = { playerViewModel.upgradeHero(profile, strings) },
                        onDismiss = { showHeroDialog = false }
                    )
                }

                if (showClansDialog) {
                    ClansHubDialog(
                        profile = profile,
                        clans = clans,
                        members = clanMembers,
                        onObserveClanMembers = { clanId -> playerViewModel.observeMembersOfClan(clanId) },
                        onCreateClan = { name, tag, motto, countryCode ->
                            playerViewModel.createClan(profile, name, tag, motto, countryCode, strings)
                        },
                        onJoinClan = { clan -> playerViewModel.joinClan(profile, clan, strings) },
                        onLeaveClan = { playerViewModel.leaveClan(profile, strings) },
                        onDismiss = { showClansDialog = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun BannedAccountScreen(
    banReason: String,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = strings.bannedScreenTitle,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = strings.bannedScreenTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.bannedScreenSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (banReason.isNotBlank()) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = banReason,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("banned_sign_out_button")
                    ) {
                        Text(strings.signOutBtn)
                    }
                }
            }
        }
    }
}
