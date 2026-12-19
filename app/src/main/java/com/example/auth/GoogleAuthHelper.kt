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
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DiscouragedApi")
private fun getWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId != 0) {
        val client = context.getString(resId)
        if (client.isNotBlank() && (client != "YOUR_DEFAULT_WEB_CLIENT_ID") && (!client.startsWith("YOUR_"))) {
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
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser?.isAnonymous == false) {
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
        .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts = true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(autoSelectEnabled = true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if ((cred is CustomCredential) && (cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                signInOrLinkCredential(GoogleAuthProvider.getCredential(token, null))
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

private fun parseAuthErrorMessage(e: Exception): String {
    val msg = e.message.orEmpty()
    return when {
        msg.contains("restricted to administrators", ignoreCase = true) ->
            "إنشاء الحسابات مقيّد في Firebase Console. يرجى الذهاب إلى Firebase Console -> Authentication -> Settings وإلغاء تحديد 'Block creation of new accounts'."
        msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ->
            "طريقة المصادقة غير مهيأة في Firebase. تحقق من تفعيل Phone وGoogle في Authentication."
        else -> e.localizedMessage ?: "فشل تسجيل الدخول."
    }
}

private suspend fun signInOrLinkCredential(credential: AuthCredential) {
    val currentUser = Firebase.auth.currentUser
    if (currentUser?.isAnonymous == true) {
        try {
            currentUser.linkWithCredential(credential).await()
            return
        } catch (_: FirebaseAuthUserCollisionException) {
            Log.w("Auth", "Credential already belongs to another account; signing in to it")
        }
    }
    Firebase.auth.signInWithCredential(credential).await()
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذر تشغيل تسجيل الدخول بدون نشاط صالح.")
        return
    }
    val clientId = getWebClientId(context)
    if (clientId.isNullOrBlank()) {
        onAuthError("إعداد Google غير مكتمل: لم يتم العثور على Web Client ID في إعدادات Firebase.")
        return
    }

    scope.launch {
        try {
            // This is an explicit Google-button flow. Unlike GetGoogleIdOption,
            // it can prompt the user to add or re-authenticate a Google account.
            val googleOption = GetSignInWithGoogleOption.Builder(clientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val cred = credentialManager.getCredential(activity, request).credential
            if ((cred !is CustomCredential) || (cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)) {
                onAuthError("لم يتم استلام بيانات اعتماد Google صالحة.")
                return@launch
            }
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
            onAuthSuccess()
        } catch (e: GetCredentialCancellationException) {
            Log.i("Auth", "Google Sign-In cancelled by user", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(parseAuthErrorMessage(e))
        }
    }
}

/**
 * Starts Firebase's real SMS phone-verification flow. A phone number is not
 * considered authenticated until Firebase completes verification.
 */
@Suppress("unused")
fun startPhoneVerification(
    context: Context,
    e164PhoneNumber: String,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String) -> Unit,
    onVerified: () -> Unit,
    onError: (String) -> Unit,
) {
    val activity = context.findActivity() ?: run {
        onError("تعذر بدء التحقق: لم يتم العثور على شاشة Android صالحة.")
        return
    }
    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    signInOrLinkCredential(credential)
                    onVerified()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("Auth", "Automatic phone verification sign-in failed", e)
                    onError(parseAuthErrorMessage(e))
                }
            }
        }

        override fun onVerificationFailed(exception: com.google.firebase.FirebaseException) {
            Log.e("Auth", "Phone verification request failed", exception)
            onError(parseAuthErrorMessage(exception))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken,
        ) {
            onCodeSent(verificationId)
        }
    }
    try {
        val options = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(e164PhoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    } catch (e: Exception) {
        Log.e("Auth", "Could not start phone verification", e)
        onError(parseAuthErrorMessage(e))
    }
}

@Suppress("unused")
fun verifyPhoneSmsCode(
    verificationId: String,
    smsCode: String,
    scope: CoroutineScope,
    onVerified: () -> Unit,
    onError: (String) -> Unit,
) {
    if ((smsCode.length != 6) || (!smsCode.all(Char::isDigit))) {
        onError("أدخل رمز التحقق المكوّن من 6 أرقام.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, smsCode)
            signInOrLinkCredential(credential)
            onVerified()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "SMS code verification failed", e)
            onError("رمز التحقق غير صحيح أو انتهت صلاحيته. تحقق منه وحاول مجدداً.")
        }
    }
}

fun signOutFromApp(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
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
