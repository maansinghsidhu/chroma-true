package io.appfactory.chromatruelab.platform

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

enum class AuthProvider(val label: String) {
    NONE("Signed Out"),
    LOCAL_GOOGLE_PREVIEW("Local OAuth Preview"),
    GOOGLE_FIREBASE("Google Firebase Auth"),
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: AuthProvider,
    ) : AccountState
}

data class AuthCapabilities(
    val isSignInSupported: Boolean,
    val isLiveFirebaseConfigured: Boolean,
    val providerLabel: String,
)

/**
 * Optional account authentication contract.
 * Core offline color detection, calibration, and local swatch storage never require sign-in.
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val capabilities: AuthCapabilities

    suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn>

    suspend fun signOut()
}
