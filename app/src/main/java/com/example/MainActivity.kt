package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.auth.signOutFromApp
import com.example.data.AdminRepository
import com.example.data.AdminRole
import com.example.data.PlayerRepository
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            var appLanguage by remember {
                mutableStateOf(
                    AppLanguage.fromCode(SecureVault.getEncryptedPref(context, PREF_KEY_APP_LANG))
                )
            }
            val appStrings = remember(appLanguage) { stringsFor(appLanguage) }
            val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            val onSelectLanguage: (AppLanguage) -> Unit = { chosen ->
                appLanguage = chosen
                SecureVault.putEncryptedPref(context, PREF_KEY_APP_LANG, chosen.code)
            }

            ClashOfDzTheme {
                CompositionLocalProvider(
                    LocalAppStrings provides appStrings,
                    LocalLayoutDirection provides layoutDirection
                ) {
                    ClashOfDzRoot(
                        selectedLanguage = appLanguage,
                        onSelectLanguage = onSelectLanguage
                    )
                }
            }
        }
    }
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
        AuthScreen(
            selectedLanguage = selectedLanguage,
            onSelectLanguage = onSelectLanguage,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedClashOfDzApp(
                currentUserId = user.uid,
                userEmail = user.email,
                initialDisplayName = user.displayName,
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
                    initialDisplayName = initialDisplayName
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
    val feedback by playerViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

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
                                initialShowTips = !profile.tutorialCompleted
                            )
                        }
                    }
                )
                BattleScreen(
                    battleViewModel = battleViewModel,
                    profile = profile,
                    onBattleFinished = { won, stars, kills, hpPct, gold, gems ->
                        playerViewModel.recordBattleResult(
                            profile = profile,
                            mapId = battleMap.id,
                            won = won,
                            stars = stars,
                            kills = kills,
                            castleHpPercent = hpPct,
                            rewardGold = gold,
                            rewardGems = gems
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
                    when (currentTab) {
                        HomeTab.MAPS -> {
                            MapsTabScreen(
                                profile = profile,
                                onPlayMap = { selectedMap ->
                                    battleSessionCounter++
                                    activeBattleMap = selectedMap
                                },
                                onOpenGuide = { showGuideDialog = true },
                                onSkipGuide = { playerViewModel.setTutorialCompleted(true) },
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
                            ShopTabScreen(
                                profile = profile,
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
                                selectedLanguage = selectedLanguage,
                                onSelectLanguage = onSelectLanguage,
                                onUpdateName = { newName ->
                                    playerViewModel.updateProfileIdentity(profile, newName, profile.avatarKey, strings)
                                },
                                onOpenGuide = { showGuideDialog = true },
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
