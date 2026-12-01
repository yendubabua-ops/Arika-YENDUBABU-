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
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun normalizePhoneNumber(rawInput: String): String? {
    val cleaned = rawInput.trim().replace(Regex("[\\s\\-()]"), "")
    return when {
        cleaned.matches(Regex("^\\d{10}$")) -> "+91$cleaned"
        cleaned.matches(Regex("^91\\d{10}$")) -> "+$cleaned"
        cleaned.matches(Regex("^\\+[1-9]\\d{7,14}$")) -> cleaned
        else -> null
    }
}

fun startPhoneVerification(
    context: Context,
    phoneNumberInput: String,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken, normalizedPhone: String) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit
) {
    val normalizedPhone = normalizePhoneNumber(phoneNumberInput)
    if (normalizedPhone == null) {
        onError("దయచేసి సరైన 10 అంకెల మొబైల్ నంబర్ నమోదు చేయండి (ఉదా: 9876543210).")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onError("OTP ధృవీకరణకు Activity కనుగొనబడలేదు. దయచేసి మళ్లీ ప్రయత్నించండి.")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onAutoVerified()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    Log.e("PhoneAuth", "Auto credential sign-in failed", e)
                    onError(mapPhoneAuthError(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("PhoneAuth", "Phone verification failed", e)
            onError(mapPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token, normalizedPhone)
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(normalizedPhone)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)

    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }

    PhoneAuthProvider.verifyPhoneNumber(builder.build())
}

fun verifyPhoneOtpCode(
    verificationId: String,
    otpCode: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val trimmedOtp = otpCode.trim()
    if (!trimmedOtp.matches(Regex("^\\d{6}$"))) {
        onError("దయచేసి 6 అంకెల OTP నంబర్‌ను సరిగ్గా నమోదు చేయండి.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, trimmedOtp)
            Firebase.auth.signInWithCredential(credential).await()
            onAuthSuccess()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e("PhoneAuth", "OTP verification failed", e)
            onError(mapPhoneAuthError(e))
        }
    }
}

private fun mapPhoneAuthError(e: Exception): String {
    val code = (e as? FirebaseAuthException)?.errorCode
    return when {
        code == "ERROR_OPERATION_NOT_ALLOWED" ||
            e.message?.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) == true ->
            "Firebase Console → Authentication → Sign-in method లో Phone OTP ను ఆన్ చేయండి, లేదా కింద ఉన్న Google సైన్ ఇన్ ఉపయోగించండి."
        e is FirebaseAuthInvalidCredentialsException || code == "ERROR_INVALID_VERIFICATION_CODE" ->
            "OTP తప్పుగా ఉంది లేదా సమయం ముగిసింది. దయచేసి సరిగ్గా నమోదు చేయండి."
        e is FirebaseTooManyRequestsException || code == "ERROR_TOO_MANY_REQUESTS" ->
            "అభ్యర్థనలు ఎక్కువయ్యాయి. కొద్దిసేపటి తర్వాత మళ్లీ ప్రయత్నించండి."
        else -> e.localizedMessage ?: "మొబైల్ OTP ధృవీకరణ విఫలమైంది. దయచేసి మళ్లీ ప్రయత్నించండి."
    }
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
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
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
            val cred = credentialManager.getCredential(context.findActivity() ?: context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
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
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activityContext = context.findActivity() ?: context
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type received")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed")
        }
    }
}

fun signOutUser(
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
