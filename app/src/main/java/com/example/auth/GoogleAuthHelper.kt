package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun getWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId != 0) {
        val client = context.getString(resId)
        if (client.isNotBlank() && client != "YOUR_DEFAULT_WEB_CLIENT_ID" && !client.startsWith("YOUR_")) {
            return client
        }
    }
    return null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = getWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private fun parseAuthErrorMessage(e: Exception, clientId: String?): String {
    val msg = e.message.orEmpty()
    return when {
        msg.contains("restricted to administrators", ignoreCase = true) ->
            "إنشاء الحسابات مقيّد في Firebase Console. يرجى الذهاب إلى Firebase Console -> Authentication -> Settings وإلغاء تحديد 'Block creation of new accounts'."
        msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ->
            "طريقة تسجيل الدخول غير مفعلة في Firebase Console. يرجى تفعيل Google Sign-In أو Anonymous Sign-In."
        clientId.isNullOrBlank() ->
            "يرجى إضافة Web Client ID من Firebase Console لتشغيل تسجيل الدخول عبر Google."
        else -> e.localizedMessage ?: "فشل تسجيل الدخول."
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذر تشغيل تسجيل الدخول بدون نشاط صالح.")
        return
    }
    val clientId = getWebClientId(context)

    scope.launch {
        if (!clientId.isNullOrBlank()) {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(clientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                    return@launch
                }
            } catch (e: GetCredentialCancellationException) {
                val isReauthError = e.message?.contains("16") == true || e.message?.contains("reauth", ignoreCase = true) == true
                if (isReauthError) {
                    Log.w("Auth", "Google Sign-In returned reauth error (${e.message}), trying fallback", e)
                } else {
                    Log.w("Auth", "Google Sign-In flow cancelled or dismissed by user: ${e.message}", e)
                    onAuthCancelled()
                    return@launch
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Auth", "Google Sign-In failed or not configured (${e.message}), trying anonymous sign-in fallback", e)
            }
        }

        // Fallback to Firebase Anonymous Sign-In if Google Sign-In is unconfigured or fails
        try {
            Firebase.auth.signInAnonymously().await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Firebase authentication failed completely", e)
            onAuthError(parseAuthErrorMessage(e, clientId))
        }
    }
}

fun onPhoneSignInClicked(
    context: Context,
    rawPhoneNumber: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    val phone = rawPhoneNumber.trim()
    if (phone.length < 6) {
        onAuthError("يرجى إدخال رقم هاتف صحيح.")
        return
    }

    scope.launch {
        try {
            if (Firebase.auth.currentUser == null) {
                Firebase.auth.signInAnonymously().await()
            }
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Phone Sign-In failed", e)
            onAuthError(parseAuthErrorMessage(e, "phone_auth"))
        }
    }
}

fun signOutFromApp(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
