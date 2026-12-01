package io.appfactory.chromatruelab.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.fossAccountDataStore: DataStore<Preferences> by preferencesDataStore(name = "foss_account")

/**
 * Zero-GMS local account repository for the FOSS / F-Droid flavor.
 * Never imports Play Services or Firebase and makes zero network requests.
 */
class FossLocalAccountRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val appContext = context.applicationContext
    private val signedInKey = booleanPreferencesKey("local_profile_active")
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)

    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = true,
            isLiveFirebaseConfigured = false,
            providerLabel = "FOSS Local Profile (No Google Services)",
        )

    init {
        scope.launch {
            val prefs =
                appContext.fossAccountDataStore.data
                    .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                    .first()
            if (prefs[signedInKey] == true) {
                _accountState.value = buildLocalProfile()
            }
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> {
        safeAccountEdit { it[signedInKey] = true }
        val signedIn = buildLocalProfile()
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun signOut() {
        safeAccountEdit { it[signedInKey] = false }
        _accountState.value = AccountState.SignedOut
    }

    private suspend fun safeAccountEdit(block: (MutablePreferences) -> Unit) {
        try {
            appContext.fossAccountDataStore.edit(block)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal local account DataStore error guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed DataStore error guard
        }
    }

    private fun buildLocalProfile(): AccountState.SignedIn = AccountState.SignedIn(
        uid = "foss-local-profile",
        displayName = "FOSS Offline Profile",
        email = "local@chromatruelab.foss",
        provider = AuthProvider.LOCAL_GOOGLE_PREVIEW,
    )
}

/**
 * Strictly no-op telemetry & remote config hook for the FOSS / F-Droid flavor.
 */
class FossNoOpTelemetryHook : AppTelemetryHook {
    override val isRemoteConfigActive: Boolean = false

    override fun initialize() = Unit

    override fun logScreenView(screenName: String) = Unit

    override fun logColorAction(
        actionName: String,
        catalogSource: String?,
    ) = Unit

    override fun setUserId(uid: String?) = Unit

    override fun recordNonFatal(throwable: Throwable) = Unit
}

object FlavorPlatformFactory {
    fun createAuthRepository(
        context: Context,
        @Suppress("UNUSED_PARAMETER") telemetryHook: AppTelemetryHook,
    ): AccountAuthRepository = FossLocalAccountRepository(context.applicationContext)

    fun createTelemetryHook(context: Context): AppTelemetryHook = FossNoOpTelemetryHook()
}
