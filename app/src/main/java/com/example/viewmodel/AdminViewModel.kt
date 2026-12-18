package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminEntry
import com.example.data.AdminRepository
import com.example.data.AdminRole
import com.example.data.AntiCheatBotConfig
import com.example.data.PlayerProfile
import com.example.data.SecurityScanReport
import com.example.i18n.AppStrings
import com.example.i18n.adminAddedSuccess
import com.example.i18n.adminBotSaved
import com.example.i18n.adminPlayerStatusUpdated
import com.example.i18n.adminRemovedSuccess
import com.example.i18n.adminScanSuccess
import com.example.security.AntiCheatScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AdminViewModel(
    private val appContext: Context,
    private val repository: AdminRepository,
    private val userEmail: String?,
    val role: AdminRole
) : ViewModel() {

    val isOwner: Boolean get() = role == AdminRole.OWNER

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _secondsUntilNextScan = MutableStateFlow<Long?>(null)
    val secondsUntilNextScan: StateFlow<Long?> = _secondsUntilNextScan.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val players: StateFlow<List<PlayerProfile>> = repository.observeAllPlayers()
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "observeAllPlayers error", err)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val admins: StateFlow<List<AdminEntry>> = repository.observeAdmins()
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "observeAdmins error", err)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val botConfig: StateFlow<AntiCheatBotConfig> = repository.observeBotConfig()
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "observeBotConfig error", err)
            emit(AntiCheatBotConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AntiCheatBotConfig())

    val securityScans: StateFlow<List<SecurityScanReport>> = repository.observeSecurityScans()
        .catch { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "observeSecurityScans error", err)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        // Sync OS-level JobScheduler whenever bot config changes
        viewModelScope.launch {
            botConfig.collect { cfg ->
                AntiCheatScheduler.syncSchedule(
                    context = appContext,
                    enabled = cfg.enabled,
                    intervalMinutes = cfg.intervalMinutes
                )
            }
        }

        // Foreground periodic sentinel loop: ticks every second for countdown and runs auto-scans on schedule
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val cfg = botConfig.value
                if (!cfg.enabled) {
                    _secondsUntilNextScan.value = null
                    continue
                }
                val intervalMs = cfg.intervalMinutes.coerceIn(1L, 1440L) * 60_000L
                val now = System.currentTimeMillis()
                val elapsed = if (cfg.lastScanAtMs > 0L) now - cfg.lastScanAtMs else intervalMs
                val remainingSec = ((intervalMs - elapsed) / 1000L).coerceAtLeast(0L)
                _secondsUntilNextScan.value = remainingSec

                if (remainingSec <= 0L && !_isScanning.value) {
                    runScanInternal("periodic_auto", null)
                }
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun postFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun triggerManualScan(strings: AppStrings) {
        if (_isScanning.value) return
        viewModelScope.launch {
            runScanInternal("manual_admin", strings)
        }
    }

    private suspend fun runScanInternal(triggerType: String, strings: AppStrings?) {
        _isScanning.value = true
        try {
            val result = repository.runFullAntiCheatScan(triggerType)
            result.onSuccess { report ->
                if (strings != null) {
                    _feedbackMessage.value = strings.adminScanSuccess(
                        report.accountsScanned.toInt(),
                        report.suspiciousFound.toInt()
                    )
                }
            }.onFailure { err ->
                if (strings != null) {
                    _feedbackMessage.value = err.localizedMessage ?: strings.cloudErrorTitle
                }
            }
        } finally {
            _isScanning.value = false
        }
    }

    fun updateBotSettings(
        enabled: Boolean,
        intervalMinutes: Long,
        autoFlagThreshold: Long,
        autoBanEnabled: Boolean,
        strings: AppStrings
    ) {
        viewModelScope.launch {
            val current = botConfig.value
            val updated = current.copy(
                enabled = enabled,
                intervalMinutes = intervalMinutes.coerceIn(1L, 1440L),
                autoFlagThreshold = autoFlagThreshold.coerceIn(20L, 100L),
                autoBanEnabled = autoBanEnabled
            )
            repository.saveBotConfig(updated)
                .onSuccess { _feedbackMessage.value = strings.adminBotSaved }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun moderatePlayer(
        player: PlayerProfile,
        newStatus: String,
        reason: String,
        strings: AppStrings
    ) {
        viewModelScope.launch {
            val targetUid = player.userId.ifBlank { player.id }
            val nextRisk = if (newStatus == "active") 0L else player.riskScore
            repository.updatePlayerModeration(
                userId = targetUid,
                status = newStatus,
                reason = if (newStatus == "active") "" else reason,
                riskScore = nextRisk
            )
                .onSuccess { _feedbackMessage.value = strings.adminPlayerStatusUpdated }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun addDelegatedAdmin(email: String, displayName: String, strings: AppStrings) {
        if (!isOwner) return
        viewModelScope.launch {
            repository.addAdmin(email, displayName)
                .onSuccess { _feedbackMessage.value = strings.adminAddedSuccess(email.trim().lowercase()) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    fun removeDelegatedAdmin(email: String, strings: AppStrings) {
        if (!isOwner) return
        viewModelScope.launch {
            repository.removeAdmin(email)
                .onSuccess { _feedbackMessage.value = strings.adminRemovedSuccess(email.trim().lowercase()) }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: strings.cloudErrorTitle }
        }
    }

    private companion object {
        const val TAG = "AdminVM"
    }
}
