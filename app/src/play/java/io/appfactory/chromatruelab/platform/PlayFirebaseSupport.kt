package io.appfactory.chromatruelab.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Bundle
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import io.appfactory.chromatruelab.BuildConfig
import io.appfactory.chromatruelab.R
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal object PlayFirebaseEnv {
    fun isRobolectricHost(): Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    fun configuredTenantId(): String = BuildConfig.FIREBASE_TENANT_ID.trim()

    fun configuredFirestoreDbId(): String {
        val configured = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        return configured.ifEmpty { "chroma-true" }
    }

    fun ensureFirebaseInitialized(context: Context): Boolean {
        if (isRobolectricHost()) return false
        if (FirebaseApp.getApps(context).isNotEmpty()) return true
        return try {
            FirebaseApp.initializeApp(context) != null
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun isFirebaseAuthReady(context: Context): Boolean {
        val hasTenant = configuredTenantId().isNotEmpty()
        return hasTenant && ensureFirebaseInitialized(context)
    }

    fun resolveWebClientId(context: Context): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId).trim() else ""
    }

    tailrec fun unwrapActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> unwrapActivity(context.baseContext)
        else -> null
    }

    suspend fun <T> awaitTask(task: Task<T>): T = suspendCancellableCoroutine { cont ->
        task
            .addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
            .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
            .addOnCanceledListener { if (cont.isActive) cont.cancel() }
    }
}

internal object PlayAuthErrorMapper {
    fun map(error: Throwable): String = when (error) {
        is GetCredentialCancellationException -> "Google Sign-In was canceled."
        is NoCredentialException ->
            "No Google account is set up on this device. Try Email Sign-In or continue offline."
        is GetCredentialException ->
            "Unable to sign in with Google right now. Try Email Sign-In or continue offline."
        is FirebaseAuthWeakPasswordException ->
            "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException ->
            "No ChromaTrue account was found for that email address."
        is FirebaseAuthInvalidCredentialsException ->
            "That email or password didn't match. Please double-check and try again."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please sign in again before completing this change."
        is FirebaseAuthException -> mapAuthCode(error.errorCode)
        is FirebaseNetworkException ->
            "You appear to be offline. Connect to the internet or continue offline."
        is FirebaseTooManyRequestsException ->
            "Too many attempts right now. Please wait a minute and try again."
        is FirebaseFirestoreException -> mapFirestoreCode(error.code)
        is FirebaseException ->
            "Unable to reach cloud services right now. Your local swatches remain safe."
        is IllegalArgumentException -> error.message ?: "Please check the fields and try again."
        else -> "Something went wrong while signing in. Please try again."
    }

    private fun mapAuthCode(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in option is currently unavailable."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
        else -> "Unable to complete authentication. Please check your connection and try again."
    }

    private fun mapFirestoreCode(code: FirebaseFirestoreException.Code): String = when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud sync is temporarily offline. Your local swatches are saved safely."
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Please sign in again to sync your account."
        else -> "Cloud sync couldn't finish right now. Please try again shortly."
    }
}

/**
 * Play flavor telemetry, Crashlytics, and Remote Config hook.
 * Activates only when FirebaseApp is initialized outside Robolectric JVM tests.
 */
class PlayFirebaseTelemetryHook(
    context: Context,
) : AppTelemetryHook {
    private val appContext = context.applicationContext
    private val isInitialized: Boolean
        get() = PlayFirebaseEnv.ensureFirebaseInitialized(appContext)

    override val isRemoteConfigActive: Boolean
        get() = isInitialized

    override fun initialize() {
        if (!isInitialized) return
        try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()
            remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults)
            remoteConfig.fetchAndActivate()
        } catch (_: IllegalStateException) {
            // Safe no-op when FirebaseApp defaults are unavailable
        }
    }

    override fun logScreenView(screenName: String) {
        if (!isInitialized) return
        try {
            val bundle = Bundle().apply { putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName) }
            FirebaseAnalytics.getInstance(appContext).logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        } catch (_: IllegalStateException) {
            // Safe no-op when FirebaseAnalytics is unavailable
        }
    }

    override fun logColorAction(
        actionName: String,
        catalogSource: String?,
    ) {
        if (!isInitialized) return
        try {
            val bundle =
                Bundle().apply {
                    putString("action_name", actionName)
                    if (!catalogSource.isNullOrBlank()) putString("catalog_source", catalogSource)
                }
            FirebaseAnalytics.getInstance(appContext).logEvent("chroma_action", bundle)
        } catch (_: IllegalStateException) {
            // Safe no-op when FirebaseAnalytics is unavailable
        }
    }

    override fun setUserId(uid: String?) {
        if (!isInitialized) return
        try {
            FirebaseAnalytics.getInstance(appContext).setUserId(uid)
            FirebaseCrashlytics.getInstance().setUserId(uid.orEmpty())
        } catch (_: IllegalStateException) {
            // Safe no-op when Firebase instances are unavailable
        }
    }

    override fun recordNonFatal(throwable: Throwable) {
        if (!isInitialized) return
        try {
            FirebaseCrashlytics.getInstance().recordException(throwable)
        } catch (_: IllegalStateException) {
            // Safe no-op when Crashlytics is unavailable
        }
    }
}
