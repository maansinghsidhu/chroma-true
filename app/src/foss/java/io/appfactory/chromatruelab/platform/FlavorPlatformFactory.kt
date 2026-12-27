package io.appfactory.chromatruelab.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import io.appfactory.chromatruelab.data.local.SwatchDao
import io.appfactory.chromatruelab.data.preferences.ChromaPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS offline account repository for the FOSS / F-Droid flavor.
 * Never imports Play Services or Firebase and makes zero network requests.
 */
class FossLocalAccountRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)

    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = false,
            isEmailAuthSupported = false,
            isCloudSyncSupported = false,
            isLiveFirebaseConfigured = false,
            providerLabel = "On-Device Storage Only",
        )

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> = disabled()

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = disabled()

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = disabled()

    override suspend fun sendPasswordReset(email: String): Result<Unit> = disabled()

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> = disabled()

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> = disabled()

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Success
    }

    private fun <T> disabled(): Result<T> = Result.failure(UnsupportedOperationException(FOSS_DISABLED_MSG))

    private companion object {
        const val FOSS_DISABLED_MSG = "Cloud accounts are unavailable in the offline FOSS edition."
    }
}

/**
 * Strictly offline-only cloud sync implementation for the FOSS / F-Droid flavor.
 */
class FossNoOpCloudSyncRepository : CloudSyncRepository {
    private val _syncState =
        MutableStateFlow(
            CloudSyncState(
                status = CloudSyncStatus.OFFLINE_ONLY,
                message = "Offline local vault only",
            ),
        )
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override suspend fun syncNow(uid: String): Result<CloudSyncState> {
        val error = UnsupportedOperationException("Cloud sync is unavailable in the offline FOSS edition.")
        return Result.failure(error)
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)

    override suspend fun resetLocalSyncMetadata() = Unit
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
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") telemetryHook: AppTelemetryHook,
        @Suppress("UNUSED_PARAMETER") scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    ): AccountAuthRepository = FossLocalAccountRepository()

    fun createCloudSyncRepository(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") swatchDao: SwatchDao,
        @Suppress("UNUSED_PARAMETER") preferencesRepository: ChromaPreferencesRepository,
        @Suppress("UNUSED_PARAMETER") telemetryHook: AppTelemetryHook,
        @Suppress("UNUSED_PARAMETER") scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    ): CloudSyncRepository = FossNoOpCloudSyncRepository()

    fun createTelemetryHook(@Suppress("UNUSED_PARAMETER") context: Context): AppTelemetryHook {
        val noOp: AppTelemetryHook = FossNoOpTelemetryHook()
        return noOp
    }

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()

    fun createEntitlementRepository(
        context: Context,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        entitlementDataStore: DataStore<Preferences>? = null,
    ): EntitlementRepository = PlatformEntitlementRepository(context.applicationContext, scope, entitlementDataStore)
}
