package com.example.security

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.data.AdminRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android JobScheduler periodic background service for the Clash of DZ Sentinel Anti-Cheat Bot.
 * Runs periodically (minimum OS interval 15 minutes) when an authorized Owner/Admin is signed in,
 * with zero restricted foreground-service permissions required.
 */
class AntiCheatJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val currentUser = Firebase.auth.currentUser
        if (currentUser == null || !currentUser.isEmailVerified) {
            jobFinished(params, false)
            return false
        }

        activeJob = serviceScope.launch {
            try {
                val repo = AdminRepository(applicationContext)
                val result = repo.runFullAntiCheatScan(triggerType = "background_job")
                result.onSuccess { report ->
                    Log.i(TAG, "Periodic background scan complete: ${report.summary}")
                }.onFailure { err ->
                    Log.w(TAG, "Periodic background scan skipped/failed: ${err.message}")
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AntiCheatJobService"
    }
}

object AntiCheatScheduler {
    private const val SENTINEL_JOB_ID = 42071

    fun syncSchedule(context: Context, enabled: Boolean, intervalMinutes: Long) {
        val scheduler = context.applicationContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return

        if (!enabled) {
            scheduler.cancel(SENTINEL_JOB_ID)
            return
        }

        // Android JobScheduler enforces a minimum periodic interval of 15 minutes
        val periodMs = intervalMinutes.coerceAtLeast(15L) * 60L * 1000L
        val component = ComponentName(context.applicationContext, AntiCheatJobService::class.java)
        val jobInfo = JobInfo.Builder(SENTINEL_JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(periodMs)
            .build()
        scheduler.schedule(jobInfo)
    }
}
