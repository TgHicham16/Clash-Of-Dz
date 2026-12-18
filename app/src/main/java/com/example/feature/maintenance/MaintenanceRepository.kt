package com.example.feature.maintenance

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await

/**
 * Observes and updates global maintenance mode at `appConfig/status`.
 * Uses the project's named Firestore database (`R.string.firestore_database_id`).
 * Fail-open design: transient network/read errors never lock players out and retry every 30s.
 */
class MaintenanceRepository(
    private val db: FirebaseFirestore
) {
    private val statusDocRef
        get() = db.collection(COLLECTION_APP_CONFIG).document(DOC_STATUS)

    fun observe(): Flow<MaintenanceConfig> = flow {
        emitAll(
            statusDocRef.snapshots().map { snapshot ->
                if (!snapshot.exists()) {
                    MaintenanceConfig(enabled = false)
                } else {
                    MaintenanceConfig(
                        enabled = snapshot.getBoolean("enabled") ?: false,
                        messageAr = snapshot.getString("message_ar").orEmpty(),
                        messageEn = snapshot.getString("message_en").orEmpty(),
                        messageFr = snapshot.getString("message_fr").orEmpty(),
                        messageEs = snapshot.getString("message_es").orEmpty(),
                        updatedByEmail = snapshot.getString("updatedByEmail").orEmpty()
                    )
                }
            }
        )
    }.retryWhen { cause, _ ->
        if (cause is CancellationException) throw cause
        Log.w(TAG, "Maintenance observe failed (fail-open), retrying in 30s", cause)
        emit(MaintenanceConfig(enabled = false))
        delay(RETRY_DELAY_MS)
        true
    }

    suspend fun setEnabled(
        enabled: Boolean,
        messageAr: String? = null,
        messageEn: String? = null,
        messageFr: String? = null,
        messageEs: String? = null
    ): Result<Unit> = runCatching {
        val email = Firebase.auth.currentUser?.email?.trim()?.lowercase()
            ?: error("Owner authentication required")

        val payload = hashMapOf<String, Any>(
            "enabled" to enabled,
            "updatedAt" to FieldValue.serverTimestamp(),
            "updatedByEmail" to email
        )
        messageAr?.trim()?.take(300)?.let { payload["message_ar"] = it }
        messageEn?.trim()?.take(300)?.let { payload["message_en"] = it }
        messageFr?.trim()?.take(300)?.let { payload["message_fr"] = it }
        messageEs?.trim()?.take(300)?.let { payload["message_es"] = it }

        statusDocRef.set(payload, SetOptions.merge()).await()
    }

    companion object {
        private const val TAG = "MaintenanceRepo"
        const val COLLECTION_APP_CONFIG = "appConfig"
        const val DOC_STATUS = "status"
        private const val RETRY_DELAY_MS = 30_000L

        fun fromContext(context: Context): MaintenanceRepository {
            val databaseId = context.getString(R.string.firestore_database_id)
            return MaintenanceRepository(FirebaseFirestore.getInstance(databaseId))
        }
    }
}
