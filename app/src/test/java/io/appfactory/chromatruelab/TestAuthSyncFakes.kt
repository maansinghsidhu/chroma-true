package io.appfactory.chromatruelab

import android.content.Context
import io.appfactory.chromatruelab.platform.AccountAuthRepository
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AuthCapabilities
import io.appfactory.chromatruelab.platform.AuthProvider
import io.appfactory.chromatruelab.platform.CloudSyncRepository
import io.appfactory.chromatruelab.platform.CloudSyncState
import io.appfactory.chromatruelab.platform.CloudSyncStatus
import io.appfactory.chromatruelab.platform.DeleteAccountResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class FakeAccountAuthRepository(
    initialState: AccountState = AccountState.SignedOut,
    private val events: MutableList<String> = mutableListOf(),
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow(initialState)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = true,
            isEmailAuthSupported = true,
            isCloudSyncSupported = true,
            isLiveFirebaseConfigured = false,
            providerLabel = "Test Cloud Account",
        )

    var requiresRecentLogin: Boolean = false
    var reauthError: Throwable? = null
    var resetError: Throwable? = null
    var signInError: Throwable? = null
    var deleteFailureMessage: String? = null
    var lastResetEmail: String? = null
    var lastCreatedAccount: Triple<String, String, String>? = null

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> {
        events.add("signInWithGoogle")
        signInError?.let { return Result.failure(it) }
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-google",
                displayName = "Google Tester",
                email = "google@example.com",
                provider = AuthProvider.GOOGLE_FIREBASE,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        events.add("signInWithEmail")
        signInError?.let { return Result.failure(it) }
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-email",
                displayName = email.substringBefore("@").ifBlank { "Member" },
                email = email,
                provider = AuthProvider.EMAIL_FIREBASE,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        events.add("createAccountWithEmail")
        signInError?.let { return Result.failure(it) }
        lastCreatedAccount = Triple(displayName, email, password)
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-created",
                displayName = displayName.ifBlank { email.substringBefore("@") },
                email = email,
                provider = AuthProvider.EMAIL_FIREBASE,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        events.add("sendPasswordReset")
        lastResetEmail = email
        resetError?.let { return Result.failure(it) }
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> {
        events.add("reauthenticateWithGoogle")
        reauthError?.let { return Result.failure(it) }
        requiresRecentLogin = false
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        events.add("reauthenticateWithEmail")
        reauthError?.let { return Result.failure(it) }
        requiresRecentLogin = false
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        events.add("signOut")
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        val blockedMessage = deleteFailureMessage
        return when {
            current == null -> DeleteAccountResult.Failure("No signed-in cloud account found.")
            requiresRecentLogin -> {
                events.add("deleteAccount:requiresRecentLogin")
                DeleteAccountResult.RequiresRecentLogin(
                    provider = current.provider,
                    email = current.email,
                    message = "Please verify your sign-in before deleting your account.",
                )
            }
            blockedMessage != null -> DeleteAccountResult.Failure(blockedMessage)
            else -> executeDeleteFlow(current.uid, beforeAuthDelete)
        }
    }

    private suspend fun executeDeleteFlow(
        uid: String,
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        events.add("deleteAccount:beforeAuthDelete")
        val cleanup = beforeAuthDelete(uid)
        return if (cleanup.isFailure) {
            DeleteAccountResult.Failure(cleanup.exceptionOrNull()?.message ?: "Cloud cleanup failed")
        } else {
            events.add("deleteAccount:remote")
            _accountState.value = AccountState.SignedOut
            DeleteAccountResult.Success
        }
    }
}

internal class FakeCloudSyncRepository(
    private val events: MutableList<String> = mutableListOf(),
) : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    val syncedUids = mutableListOf<String>()
    val deletedUids = mutableListOf<String>()
    var resetCount: Int = 0

    override suspend fun syncNow(uid: String): Result<CloudSyncState> {
        events.add("syncNow:$uid")
        syncedUids.add(uid)
        val synced =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = 1_000L,
                syncedSwatchCount = 1,
                message = "Synced 1 swatch",
            )
        _syncState.value = synced
        return Result.success(synced)
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        events.add("deleteUserCloudData:$uid")
        deletedUids.add(uid)
        return Result.success(Unit)
    }

    override suspend fun resetLocalSyncMetadata() {
        events.add("resetLocalSyncMetadata")
        resetCount++
        _syncState.value = CloudSyncState(status = CloudSyncStatus.IDLE)
    }
}

internal fun AppContainer.installFakeAuthAndSync(
    authRepository: AccountAuthRepository,
    cloudSyncRepository: CloudSyncRepository,
) {
    listOf(
        "accountAuthRepository\$delegate" to lazyOf(authRepository),
        "cloudSyncRepository\$delegate" to lazyOf(cloudSyncRepository),
    ).forEach { (fieldName, delegateValue) ->
        val field = AppContainer::class.java.getDeclaredField(fieldName)
        field.isAccessible = true
        field.set(this, delegateValue)
    }
}
