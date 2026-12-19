package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

enum class RewardedAdLoadState {
    IDLE,
    LOADING,
    READY,
    SHOWING,
    UNAVAILABLE
}

/**
 * Manages real Google AdMob Rewarded Video Ads for Clash of DZ.
 * Initializes lazily off the main thread when the Shop is opened so cold launch stays fast
 * and free of eager Chromium/WebView startup overhead.
 */
class RewardedAdManager(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val adUnitId: String = if (BuildConfig.DEBUG) {
        TEST_REWARDED_AD_UNIT_ID
    } else {
        appContext.getString(R.string.admob_rewarded_unit_id)
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initStarted = AtomicBoolean(false)
    private val initialized = AtomicBoolean(false)

    private var rewardedAd: RewardedAd? = null
    private val _loadState = MutableStateFlow(RewardedAdLoadState.IDLE)
    val loadState: StateFlow<RewardedAdLoadState> = _loadState.asStateFlow()

    private val _lastErrorMessage = MutableStateFlow<String?>(null)
    @Suppress("unused")
    val lastErrorMessage: StateFlow<String?> = _lastErrorMessage.asStateFlow()

    fun initializeAndPreload() {
        if (initialized.get()) {
            preloadAd()
            return
        }
        if (!initStarted.compareAndSet(false, true)) {
            return
        }
        _loadState.value = RewardedAdLoadState.LOADING
        initScope.launch {
            runCatching {
                MobileAds.initialize(appContext) {
                    initialized.set(true)
                    mainHandler.post { preloadAd() }
                }
            }.onFailure { err ->
                Log.w(TAG, "MobileAds.initialize failed", err)
                initStarted.set(false)
                _loadState.value = RewardedAdLoadState.UNAVAILABLE
                _lastErrorMessage.value = err.localizedMessage
            }
        }
    }

    fun preloadAd() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { preloadAd() }
            return
        }
        if (!initialized.get()) {
            initializeAndPreload()
            return
        }
        if (rewardedAd != null) {
            _loadState.value = RewardedAdLoadState.READY
            return
        }
        if (_loadState.value == RewardedAdLoadState.SHOWING) {
            return
        }
        _loadState.value = RewardedAdLoadState.LOADING
        _lastErrorMessage.value = null

        runCatching {
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                adUnitId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _loadState.value = RewardedAdLoadState.READY
                        _lastErrorMessage.value = null
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.w(TAG, "RewardedAd failed to load: ${loadAdError.message}")
                        rewardedAd = null
                        _loadState.value = RewardedAdLoadState.UNAVAILABLE
                        _lastErrorMessage.value = loadAdError.message
                    }
                },
            )
        }.onFailure { err ->
            Log.w(TAG, "RewardedAd.load threw exception", err)
            rewardedAd = null
            _loadState.value = RewardedAdLoadState.UNAVAILABLE
            _lastErrorMessage.value = err.localizedMessage
        }
    }

    fun showAd(
        activity: Activity,
        onRewardEarned: (gemsAmount: Long) -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onFailedToShow: (String) -> Unit,
    ) {
        val ad = rewardedAd
        if (ad == null) {
            preloadAd()
            onFailedToShow("Ad is still loading")
            return
        }

        var rewardGranted = false
        _loadState.value = RewardedAdLoadState.SHOWING

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _loadState.value = RewardedAdLoadState.IDLE
                if (!rewardGranted) {
                    onDismissedWithoutReward()
                }
                preloadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "RewardedAd failed to show: ${adError.message}")
                rewardedAd = null
                _loadState.value = RewardedAdLoadState.UNAVAILABLE
                _lastErrorMessage.value = adError.message
                onFailedToShow(adError.message)
                preloadAd()
            }
        }

        ad.show(activity) { _ ->
            rewardGranted = true
            onRewardEarned(REWARD_GEMS_PER_AD)
        }
    }

    companion object {
        private const val TAG = "RewardedAdManager"
        private const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
        const val REWARD_GEMS_PER_AD: Long = 15L
        const val MAX_DAILY_ADS: Int = 5
        const val AD_COOLDOWN_MS: Long = 30_000L
    }
}
