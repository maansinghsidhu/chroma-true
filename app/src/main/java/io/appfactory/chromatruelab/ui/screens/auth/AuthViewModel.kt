package io.appfactory.chromatruelab.ui.screens.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppLocaleManager
import io.appfactory.chromatruelab.platform.AuthProvider
import io.appfactory.chromatruelab.platform.DeleteAccountResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    CREATE_ACCOUNT,
    REAUTH,
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val reauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    val authCompleted: Boolean = false,
    val accountDeletedAfterReauth: Boolean = false,
)

class AuthViewModel(
    private val container: AppContainer,
    initialMode: AuthMode = AuthMode.SIGN_IN,
    prefilledEmail: String = "",
    initialReauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            AuthUiState(
                mode = initialMode,
                email = prefilledEmail,
                reauthProvider = initialReauthProvider,
            ),
        )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun configureMode(
        mode: AuthMode,
        prefilledEmail: String = "",
        reauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    ) {
        _uiState.update { current ->
            current.copy(
                mode = mode,
                email = if (prefilledEmail.isNotBlank()) prefilledEmail else current.email,
                reauthProvider = reauthProvider,
                password = "",
                errorMessage = null,
                infoMessage = null,
                authCompleted = false,
                accountDeletedAfterReauth = false,
            )
        }
    }

    fun switchSignInOrCreate(createAccount: Boolean) {
        _uiState.update {
            it.copy(
                mode = if (createAccount) AuthMode.CREATE_ACCOUNT else AuthMode.SIGN_IN,
                errorMessage = null,
                infoMessage = null,
            )
        }
    }

    fun updateDisplayName(value: String) {
        _uiState.update { it.copy(displayName = value, errorMessage = null) }
    }

    fun updateEmail(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null, infoMessage = null) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun continueWithGoogle(activityContext: Context) {
        val current = _uiState.value
        if (current.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            if (current.mode == AuthMode.REAUTH) {
                val reauthRes = container.accountAuthRepository.reauthenticateWithGoogle(activityContext)
                AuthFlowExecutor.finishReauth(container, reauthRes, _uiState)
            } else {
                val res = container.accountAuthRepository.signInWithGoogle(activityContext)
                val fallback = AuthFlowExecutor.localized(container, R.string.auth_err_google_failed)
                AuthFlowExecutor.finishAuthResult(container, res, fallback, _uiState)
            }
        }
    }

    fun submitEmailForm() {
        val current = _uiState.value
        val validationError = AuthFlowExecutor.validateForm(container, current)
        if (!current.isLoading && validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
        } else if (!current.isLoading) {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
                AuthFlowExecutor.executeEmailAction(container, current, _uiState)
            }
        }
    }

    fun sendPasswordReset() {
        val current = _uiState.value
        if (current.isLoading) return
        val cleanEmail = current.email.trim()
        if (!AuthFlowExecutor.isValidEmail(cleanEmail)) {
            _uiState.update {
                it.copy(errorMessage = AuthFlowExecutor.localized(container, R.string.auth_err_enter_email_reset))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = container.accountAuthRepository.sendPasswordReset(cleanEmail)
            res.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage =
                            AuthFlowExecutor.localized(container, R.string.auth_info_reset_sent_format, cleanEmail),
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage =
                            err.message ?: AuthFlowExecutor.localized(container, R.string.auth_err_reset_failed),
                        )
                    }
                },
            )
        }
    }

    fun consumeCompletion() {
        _uiState.update { it.copy(authCompleted = false, accountDeletedAfterReauth = false) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(container) as T
    }
}

private object AuthFlowExecutor {
    private val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun localized(
        container: AppContainer,
        resId: Int,
        vararg args: Any,
    ): String {
        val ctx = AppLocaleManager.wrapContext(container.appContext)
        return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
    }

    fun validateForm(
        container: AppContainer,
        state: AuthUiState,
    ): String? {
        val cleanEmail = state.email.trim()
        return when {
            state.mode != AuthMode.REAUTH && !isValidEmail(cleanEmail) ->
                localized(container, R.string.auth_err_invalid_email)
            state.password.isBlank() ->
                localized(container, R.string.auth_err_empty_password)
            state.mode == AuthMode.CREATE_ACCOUNT && state.password.length < 6 ->
                localized(container, R.string.auth_err_short_password)
            else -> null
        }
    }

    suspend fun executeEmailAction(
        container: AppContainer,
        state: AuthUiState,
        uiState: MutableStateFlow<AuthUiState>,
    ) {
        val cleanEmail = state.email.trim()
        when (state.mode) {
            AuthMode.SIGN_IN -> {
                val res = container.accountAuthRepository.signInWithEmail(cleanEmail, state.password)
                finishAuthResult(container, res, localized(container, R.string.auth_err_email_sign_in), uiState)
            }
            AuthMode.CREATE_ACCOUNT -> {
                val res =
                    container.accountAuthRepository.createAccountWithEmail(
                        displayName = state.displayName,
                        email = cleanEmail,
                        password = state.password,
                    )
                finishAuthResult(container, res, localized(container, R.string.auth_err_create_account), uiState)
            }
            AuthMode.REAUTH -> {
                val reauthRes = container.accountAuthRepository.reauthenticateWithEmail(state.password)
                finishReauth(container, reauthRes, uiState)
            }
        }
    }

    suspend fun finishAuthResult(
        container: AppContainer,
        result: Result<AccountState.SignedIn>,
        fallbackError: String,
        uiState: MutableStateFlow<AuthUiState>,
    ) {
        result.fold(
            onSuccess = { signedIn ->
                container.cloudSyncRepository.syncNow(signedIn.uid)
                uiState.update { it.copy(isLoading = false, password = "", authCompleted = true) }
            },
            onFailure = { err ->
                uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: fallbackError) }
            },
        )
    }

    suspend fun finishReauth(
        container: AppContainer,
        reauthResult: Result<Unit>,
        uiState: MutableStateFlow<AuthUiState>,
    ) {
        if (reauthResult.isFailure) {
            uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage =
                    reauthResult.exceptionOrNull()?.message
                        ?: localized(container, R.string.auth_err_reauth_failed),
                )
            }
            return
        }
        when (
            val deleteRes =
                container.accountAuthRepository.deleteAccount { uid ->
                    container.cloudSyncRepository.deleteUserCloudData(uid)
                }
        ) {
            DeleteAccountResult.Success -> {
                container.cloudSyncRepository.resetLocalSyncMetadata()
                uiState.update {
                    it.copy(isLoading = false, password = "", accountDeletedAfterReauth = true)
                }
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                uiState.update { it.copy(isLoading = false, errorMessage = deleteRes.message) }
            }
            is DeleteAccountResult.Failure -> {
                uiState.update { it.copy(isLoading = false, errorMessage = deleteRes.message) }
            }
        }
    }
}
