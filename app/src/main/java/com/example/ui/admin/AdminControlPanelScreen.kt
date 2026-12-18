package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminEntry
import com.example.data.AdminRepository
import com.example.data.AntiCheatBotConfig
import com.example.data.PlayerProfile
import com.example.data.SecurityScanReport
import com.example.feature.maintenance.MaintenanceAdminCard
import com.example.i18n.LocalAppStrings
import com.example.i18n.adminActionBan
import com.example.i18n.adminActionFlag
import com.example.i18n.adminActionRestore
import com.example.i18n.adminAddAdminBtn
import com.example.i18n.adminAddAdminTitle
import com.example.i18n.adminBanDialogTitle
import com.example.i18n.adminBanReasonLabel
import com.example.i18n.adminBotActiveTitle
import com.example.i18n.adminBotAutoBanLabel
import com.example.i18n.adminBotEnabledLabel
import com.example.i18n.adminBotIntervalLabel
import com.example.i18n.adminBotPausedNote
import com.example.i18n.adminEmailInputLabel
import com.example.i18n.adminFilterAll
import com.example.i18n.adminFilterBanned
import com.example.i18n.adminFilterFlagged
import com.example.i18n.adminMetricBanned
import com.example.i18n.adminMetricFlagged
import com.example.i18n.adminMetricPlayers
import com.example.i18n.adminMetricScans
import com.example.i18n.adminNameInputLabel
import com.example.i18n.adminNextScanIn
import com.example.i18n.adminNoScansYet
import com.example.i18n.adminOwnerOnlyNote
import com.example.i18n.adminPanelTitle
import com.example.i18n.adminRevokeBtn
import com.example.i18n.adminRoleModeratorBadge
import com.example.i18n.adminRoleOwnerBadge
import com.example.i18n.adminRunScanNow
import com.example.i18n.adminSaveBotSettings
import com.example.i18n.adminScanLogsHeader
import com.example.i18n.adminScanningNow
import com.example.i18n.adminStatusBadge
import com.example.i18n.adminTabBot
import com.example.i18n.adminTabPlayers
import com.example.i18n.adminTabTeam
import com.example.i18n.adminTriggerLabel
import com.example.i18n.anomalyLabel
import com.example.security.AntiCheatBotEngine
import com.example.ui.theme.AtlasEmerald
import com.example.ui.theme.CasbahCobalt
import com.example.ui.theme.CasbahDeepNavy
import com.example.ui.theme.EnemyCoralRed
import com.example.ui.theme.HeritageGold
import com.example.viewmodel.AdminViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminSubTab { BOT, PLAYERS, TEAM }
private enum class PlayerFilter { ALL, FLAGGED, BANNED }

@Composable
fun AdminControlPanelScreen(
    adminViewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    OwnerVaultLockGate(
        isOwner = adminViewModel.isOwner,
        ownerEmail = AdminRepository.OWNER_EMAIL,
        modifier = modifier
    ) { onLockVault, onChangeVaultCode ->
        AdminControlPanelContent(
            adminViewModel = adminViewModel,
            onLockVault = onLockVault,
            onChangeVaultCode = onChangeVaultCode,
            modifier = modifier
        )
    }
}

@Composable
private fun AdminControlPanelContent(
    adminViewModel: AdminViewModel,
    onLockVault: () -> Unit,
    onChangeVaultCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val players by adminViewModel.players.collectAsStateWithLifecycle()
    val admins by adminViewModel.admins.collectAsStateWithLifecycle()
    val botConfig by adminViewModel.botConfig.collectAsStateWithLifecycle()
    val scans by adminViewModel.securityScans.collectAsStateWithLifecycle()
    val isScanning by adminViewModel.isScanning.collectAsStateWithLifecycle()
    val secondsUntilNextScan by adminViewModel.secondsUntilNextScan.collectAsStateWithLifecycle()

    var activeSubTab by remember { mutableStateOf(AdminSubTab.BOT) }
    var playerFilter by remember { mutableStateOf(PlayerFilter.ALL) }
    var banDialogPlayer by remember { mutableStateOf<PlayerProfile?>(null) }

    val flaggedCount = remember(players) { players.count { it.accountStatus == "flagged" || it.riskScore >= 40L } }
    val bannedCount = remember(players) { players.count { it.accountStatus == "banned" } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Command Center Header Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = CasbahDeepNavy),
                    border = BorderStroke(1.5.dp, HeritageGold)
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
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(HeritageGold),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = strings.adminPanelTitle,
                                        tint = CasbahDeepNavy,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Text(
                                    text = strings.adminPanelTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (adminViewModel.isOwner) {
                                    IconButton(
                                        onClick = onChangeVaultCode,
                                        modifier = Modifier.testTag("owner_change_vault_code_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Key,
                                            contentDescription = "Change Vault Passphrase",
                                            tint = HeritageGold
                                        )
                                    }
                                    IconButton(
                                        onClick = onLockVault,
                                        modifier = Modifier.testTag("owner_lock_vault_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Lock Owner Vault",
                                            tint = Color.White
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (adminViewModel.isOwner) HeritageGold else AtlasEmerald
                                ) {
                                    Text(
                                        text = if (adminViewModel.isOwner) strings.adminRoleOwnerBadge else strings.adminRoleModeratorBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (adminViewModel.isOwner) CasbahDeepNavy else Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF17314A))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            HeaderMetric(strings.adminMetricPlayers, "${players.size}", Color.White)
                            HeaderMetric(strings.adminMetricFlagged, "$flaggedCount", HeritageGold)
                            HeaderMetric(strings.adminMetricBanned, "$bannedCount", Color(0xFFFF8A80))
                            HeaderMetric(strings.adminMetricScans, "${botConfig.totalScansRun}", Color(0xFF64FFDA))
                        }
                    }
                }
            }

            // 3 Sub-Tabs Switcher (48dp accessible touch targets)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminSubTabButton(
                        label = strings.adminTabBot,
                        icon = Icons.Rounded.Radar,
                        selected = activeSubTab == AdminSubTab.BOT,
                        onClick = { activeSubTab = AdminSubTab.BOT },
                        tag = "admin_subtab_bot",
                        modifier = Modifier.weight(1f)
                    )
                    AdminSubTabButton(
                        label = strings.adminTabPlayers,
                        icon = Icons.Rounded.Shield,
                        selected = activeSubTab == AdminSubTab.PLAYERS,
                        onClick = { activeSubTab = AdminSubTab.PLAYERS },
                        tag = "admin_subtab_players",
                        modifier = Modifier.weight(1f)
                    )
                    AdminSubTabButton(
                        label = strings.adminTabTeam,
                        icon = Icons.Rounded.Group,
                        selected = activeSubTab == AdminSubTab.TEAM,
                        onClick = { activeSubTab = AdminSubTab.TEAM },
                        tag = "admin_subtab_team",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (activeSubTab) {
                AdminSubTab.BOT -> {
                    if (adminViewModel.isOwner) {
                        item {
                            MaintenanceAdminCard(
                                onStatusMessage = { msg -> adminViewModel.postFeedback(msg) }
                            )
                        }
                    }
                    item {
                        SentinelBotControlCard(
                            config = botConfig,
                            isScanning = isScanning,
                            secondsUntilNextScan = secondsUntilNextScan,
                            onRunScanNow = { adminViewModel.triggerManualScan(strings) },
                            onSaveConfig = { enabled, interval, autoBan ->
                                adminViewModel.updateBotSettings(
                                    enabled = enabled,
                                    intervalMinutes = interval,
                                    autoFlagThreshold = botConfig.autoFlagThreshold,
                                    autoBanEnabled = autoBan,
                                    strings = strings
                                )
                            }
                        )
                    }
                    item {
                        Text(
                            text = strings.adminScanLogsHeader,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    if (scans.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(
                                    text = strings.adminNoScansYet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(scans, key = { it.id.ifEmpty { "${it.triggeredByEmail}_${it.createdAt}" } }) { scan ->
                            ScanReportCard(scan)
                        }
                    }
                }

                AdminSubTab.PLAYERS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterPill(
                                label = "${strings.adminFilterAll} (${players.size})",
                                selected = playerFilter == PlayerFilter.ALL,
                                onClick = { playerFilter = PlayerFilter.ALL },
                                modifier = Modifier.weight(1f)
                            )
                            FilterPill(
                                label = "${strings.adminFilterFlagged} ($flaggedCount)",
                                selected = playerFilter == PlayerFilter.FLAGGED,
                                onClick = { playerFilter = PlayerFilter.FLAGGED },
                                modifier = Modifier.weight(1f)
                            )
                            FilterPill(
                                label = "${strings.adminFilterBanned} ($bannedCount)",
                                selected = playerFilter == PlayerFilter.BANNED,
                                onClick = { playerFilter = PlayerFilter.BANNED },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val filtered = players.filter { p ->
                        when (playerFilter) {
                            PlayerFilter.ALL -> true
                            PlayerFilter.FLAGGED -> p.accountStatus == "flagged" || p.riskScore >= 40L
                            PlayerFilter.BANNED -> p.accountStatus == "banned"
                        }
                    }.sortedByDescending { it.riskScore }

                    items(filtered, key = { it.userId.ifBlank { it.id } }) { player ->
                        PlayerModerationCard(
                            player = player,
                            onFlag = {
                                adminViewModel.moderatePlayer(
                                    player = player,
                                    newStatus = "flagged",
                                    reason = "Flagged for review by Admin",
                                    strings = strings
                                )
                            },
                            onBanClick = { banDialogPlayer = player },
                            onRestore = {
                                adminViewModel.moderatePlayer(
                                    player = player,
                                    newStatus = "active",
                                    reason = "",
                                    strings = strings
                                )
                            }
                        )
                    }
                }

                AdminSubTab.TEAM -> {
                    item {
                        AdminTeamSection(
                            isOwner = adminViewModel.isOwner,
                            admins = admins,
                            onAddAdmin = { email, name ->
                                adminViewModel.addDelegatedAdmin(email, name, strings)
                            },
                            onRemoveAdmin = { email ->
                                adminViewModel.removeDelegatedAdmin(email, strings)
                            }
                        )
                    }
                }
            }
        }
    }

    // Ban confirmation modal with reason input
    val targetBan = banDialogPlayer
    if (targetBan != null) {
        var reasonDraft by remember(targetBan.userId) {
            mutableStateOf(
                targetBan.banReason.ifBlank { "Cheat / account tampering detected" }
            )
        }
        AlertDialog(
            onDismissRequest = { banDialogPlayer = null },
            title = { Text(strings.adminBanDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${targetBan.displayName} (${targetBan.email.ifBlank { targetBan.userId.take(10) }})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = reasonDraft,
                        onValueChange = { if (it.length <= 200) reasonDraft = it },
                        label = { Text(strings.adminBanReasonLabel) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_ban_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        adminViewModel.moderatePlayer(
                            player = targetBan,
                            newStatus = "banned",
                            reason = reasonDraft.trim().ifBlank { "Suspended by Admin" },
                            strings = strings
                        )
                        banDialogPlayer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EnemyCoralRed),
                    modifier = Modifier.testTag("confirm_ban_player_button")
                ) {
                    Text(strings.adminActionBan)
                }
            },
            dismissButton = {
                TextButton(onClick = { banDialogPlayer = null }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}

@Composable
private fun HeaderMetric(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB5C9DB)
        )
    }
}

@Composable
private fun AdminSubTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) CasbahCobalt else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) AtlasEmerald else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SentinelBotControlCard(
    config: AntiCheatBotConfig,
    isScanning: Boolean,
    secondsUntilNextScan: Long?,
    onRunScanNow: () -> Unit,
    onSaveConfig: (enabled: Boolean, intervalMinutes: Long, autoBanEnabled: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var draftEnabled by remember(config.enabled) { mutableStateOf(config.enabled) }
    var draftInterval by remember(config.intervalMinutes) { mutableLongStateOf(config.intervalMinutes) }
    var draftAutoBan by remember(config.autoBanEnabled) { mutableStateOf(config.autoBanEnabled) }
    val intervalOptions = listOf(1L, 5L, 15L, 30L, 60L)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, if (draftEnabled) AtlasEmerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (draftEnabled) AtlasEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = strings.adminBotActiveTitle,
                        tint = if (draftEnabled) AtlasEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.adminBotActiveTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (secondsUntilNextScan != null && config.enabled) {
                            strings.adminNextScanIn(secondsUntilNextScan / 60L, secondsUntilNextScan % 60L)
                        } else {
                            strings.adminBotPausedNote
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (config.enabled) AtlasEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onRunScanNow,
                enabled = !isScanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("run_anticheat_scan_now_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CasbahCobalt)
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminScanningNow)
                } else {
                    Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adminRunScanNow, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.adminBotEnabledLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = draftEnabled,
                    onCheckedChange = { draftEnabled = it },
                    modifier = Modifier.testTag("toggle_periodic_bot_switch")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.adminBotIntervalLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    intervalOptions.forEach { mins ->
                        val active = draftInterval == mins
                        Surface(
                            onClick = { draftInterval = mins },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) HeritageGold else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("bot_interval_${mins}m")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) CasbahDeepNavy else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.adminBotAutoBanLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = draftAutoBan,
                    onCheckedChange = { draftAutoBan = it },
                    modifier = Modifier.testTag("toggle_autoban_switch")
                )
            }

            OutlinedButton(
                onClick = { onSaveConfig(draftEnabled, draftInterval, draftAutoBan) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_bot_settings_button")
            ) {
                Text(strings.adminSaveBotSettings, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ScanReportCard(scan: SecurityScanReport) {
    val strings = LocalAppStrings.current
    val timeStr = remember(scan.createdAt) {
        val date = scan.createdAt?.toDate() ?: Date()
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(date)
    }
    val hasIssues = scan.suspiciousFound > 0L

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (hasIssues) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (hasIssues) EnemyCoralRed else AtlasEmerald,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.adminTriggerLabel(scan.triggerType),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = scan.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = scan.triggeredByEmail,
                    style = MaterialTheme.typography.labelSmall,
                    color = CasbahCobalt
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerModerationCard(
    player: PlayerProfile,
    onFlag: () -> Unit,
    onBanClick: () -> Unit,
    onRestore: () -> Unit
) {
    val strings = LocalAppStrings.current
    val inspection = remember(player) { AntiCheatBotEngine.inspectAccount(player, checkLocalDevice = false) }
    val displayRisk = maxOf(player.riskScore.toInt(), inspection.riskScore)
    val isPrimaryOwner = player.email.equals(AdminRepository.OWNER_EMAIL, ignoreCase = true)

    val riskColor = when {
        displayRisk >= 60 -> EnemyCoralRed
        displayRisk >= 30 -> Color(0xFFD98200)
        else -> AtlasEmerald
    }
    val statusColor = when (player.accountStatus) {
        "banned" -> EnemyCoralRed
        "flagged" -> Color(0xFFD98200)
        else -> AtlasEmerald
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (player.accountStatus == "banned" || displayRisk >= 50) EnemyCoralRed.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = player.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = player.email.ifBlank { player.userId.take(18) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = riskColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "Risk $displayRisk%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = riskColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = strings.adminStatusBadge(player.accountStatus),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = "${strings.statGold}: ${player.gold} • ${strings.statGems}: ${player.gems} • ${strings.statStars}: ${player.totalStars}/15 • ${strings.statWins}: ${player.totalWins}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (inspection.findings.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    inspection.findings.forEach { code ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EnemyCoralRed.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = strings.anomalyLabel(code),
                                style = MaterialTheme.typography.labelSmall,
                                color = EnemyCoralRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (player.banReason.isNotBlank()) {
                Text(
                    text = player.banReason,
                    style = MaterialTheme.typography.labelSmall,
                    color = EnemyCoralRed
                )
            }

            if (!isPrimaryOwner) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (player.accountStatus != "active") {
                        Button(
                            onClick = onRestore,
                            colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(strings.adminActionRestore)
                        }
                    }
                    if (player.accountStatus == "active") {
                        OutlinedButton(
                            onClick = onFlag,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.adminActionFlag)
                        }
                    }
                    if (player.accountStatus != "banned") {
                        Button(
                            onClick = onBanClick,
                            colors = ButtonDefaults.buttonColors(containerColor = EnemyCoralRed),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.adminActionBan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTeamSection(
    isOwner: Boolean,
    admins: List<AdminEntry>,
    onAddAdmin: (email: String, displayName: String) -> Unit,
    onRemoveAdmin: (email: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var emailDraft by remember { mutableStateOf("") }
    var nameDraft by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Primary Owner Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = HeritageGold.copy(alpha = 0.14f)),
            border = BorderStroke(1.dp, HeritageGold)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = strings.adminRoleOwnerBadge,
                    tint = HeritageGold,
                    modifier = Modifier.size(30.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.adminRoleOwnerBadge,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = AdminRepository.OWNER_EMAIL,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Owner-Only Add Admin Form
        if (isOwner) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.adminAddAdminTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = emailDraft,
                        onValueChange = { if (it.length <= 120) emailDraft = it },
                        singleLine = true,
                        label = { Text(strings.adminEmailInputLabel) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_admin_email_input")
                    )
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { if (it.length <= 40) nameDraft = it },
                        singleLine = true,
                        label = { Text(strings.adminNameInputLabel) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_admin_name_input")
                    )
                    Button(
                        onClick = {
                            if (emailDraft.trim().contains("@")) {
                                onAddAdmin(emailDraft.trim(), nameDraft.trim())
                                emailDraft = ""
                                nameDraft = ""
                            }
                        },
                        enabled = emailDraft.trim().contains("@"),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("grant_admin_access_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AtlasEmerald)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.adminAddAdminBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = strings.adminOwnerOnlyNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Delegated Admins List
        admins.forEach { entry ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = CasbahCobalt,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.displayName.ifBlank { entry.email },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = entry.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isOwner) {
                        IconButton(
                            onClick = { onRemoveAdmin(entry.email) },
                            modifier = Modifier.testTag("revoke_admin_${entry.email}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.adminRevokeBtn,
                                tint = EnemyCoralRed
                            )
                        }
                    }
                }
            }
        }
    }
}
