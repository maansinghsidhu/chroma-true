package io.appfactory.chromatruelab.ui.screens.settings

import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.data.local.BackupSwatchMapper
import io.appfactory.chromatruelab.data.preferences.ChromaUserSettings
import io.appfactory.chromatruelab.domain.export.ExportStudioEngine
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppLocaleManager
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.AuthCapabilities
import io.appfactory.chromatruelab.platform.AuthProvider
import io.appfactory.chromatruelab.platform.ChromaShareFileHelper
import io.appfactory.chromatruelab.platform.ChromaWidgetUpdater
import io.appfactory.chromatruelab.platform.CloudSyncState
import io.appfactory.chromatruelab.platform.DeleteAccountResult
import io.appfactory.chromatruelab.platform.DistributionInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets

enum class LegalDocType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PRIVACY_POLICY -> R.string.legal_privacy_title
                TERMS_OF_SERVICE -> R.string.legal_terms_title
                OPEN_SOURCE_LICENSES -> R.string.legal_licenses_title
            }
}

data class SettingsUiState(
    val settings: ChromaUserSettings = ChromaUserSettings(),
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val isFoss: Boolean = DistributionInfo.IS_FOSS,
    val accountState: AccountState = AccountState.SignedOut,
    val syncState: CloudSyncState = CloudSyncState(),
    val authCapabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = false,
            providerLabel = "On-Device Storage",
        ),
    val savedSwatchCount: Int = 0,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val appContext: Context,
    private val container: AppContainer,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            SettingsUiState(
                isBillingLive = container.entitlementRepository.isBillingLive,
                authCapabilities = container.accountAuthRepository.capabilities,
            ),
        )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.preferencesRepository.settingsFlow.collect { s ->
                _uiState.update { it.copy(settings = s) }
            }
        }
        viewModelScope.launch {
            container.entitlementRepository.tier.collect { t ->
                _uiState.update { it.copy(tier = t) }
            }
        }
        viewModelScope.launch {
            container.accountAuthRepository.accountState.collect { account ->
                _uiState.update { it.copy(accountState = account) }
            }
        }
        viewModelScope.launch {
            container.cloudSyncRepository.syncState.collect { sync ->
                _uiState.update { it.copy(syncState = sync) }
            }
        }
        viewModelScope.launch {
            container.swatchDao.observeSwatches().collect { list ->
                _uiState.update { it.copy(savedSwatchCount = list.size) }
            }
        }
    }

    fun setPreviewTier(tier: AppTier) {
        viewModelScope.launch {
            container.entitlementRepository.setPreviewTier(tier)
            val msg =
                appContext.localizedString(
                    if (tier == AppTier.PRO) R.string.settings_msg_pro_enabled else R.string.settings_msg_free_active,
                )
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun updateSettings(transform: (ChromaUserSettings) -> ChromaUserSettings) {
        viewModelScope.launch { container.preferencesRepository.updateSettings(transform) }
    }

    fun syncCloudNow() {
        val account = _uiState.value.accountState as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            val res = container.cloudSyncRepository.syncNow(account.uid)
            val msg =
                res.fold(
                    onSuccess = { sync -> sync.message ?: appContext.localizedString(R.string.boards_msg_sync_ok) },
                    onFailure = { err -> err.message ?: appContext.localizedString(R.string.boards_msg_sync_fail) },
                )
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            container.cloudSyncRepository.resetLocalSyncMetadata()
            _uiState.update { it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_signed_out)) }
        }
    }

    fun deleteAccount(onRequiresRecentLogin: (AuthProvider, String) -> Unit) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result =
                container.accountAuthRepository.deleteAccount { uid ->
                    container.cloudSyncRepository.deleteUserCloudData(uid)
                }
            when (result) {
                DeleteAccountResult.Success -> {
                    container.cloudSyncRepository.resetLocalSyncMetadata()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = appContext.localizedString(R.string.auth_snackbar_account_deleted),
                        )
                    }
                }
                is DeleteAccountResult.RequiresRecentLogin -> {
                    _uiState.update { it.copy(isBusy = false, statusMessage = result.message) }
                    onRequiresRecentLogin(result.provider, result.email)
                }
                is DeleteAccountResult.Failure -> {
                    _uiState.update { it.copy(isBusy = false, statusMessage = result.message) }
                }
            }
        }
    }

    fun clearCalibration() {
        viewModelScope.launch {
            container.preferencesRepository.clearCalibration()
            ChromaWidgetUpdater.refreshAll(appContext)
            _uiState.update { it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_cal_reset)) }
        }
    }

    fun clearTemporaryCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val clearedBytes =
                runCatching {
                    val exportsDir = File(appContext.cacheDir, "exports")
                    val exportsBytes = deleteDirectoryContents(exportsDir)
                    val tempPhoto = File(appContext.filesDir, "studio_session_photo.png.tmp")
                    val tmpBytes = if (tempPhoto.exists()) tempPhoto.length().also { tempPhoto.delete() } else 0L
                    exportsBytes + tmpBytes
                }.getOrDefault(0L)
            val kb = ((clearedBytes + 1023L) / 1024L).coerceAtLeast(0L)
            val msg =
                if (kb > 0L) {
                    appContext.localizedString(R.string.settings_msg_cache_cleared_format, kb)
                } else {
                    appContext.localizedString(R.string.settings_msg_cache_clean)
                }
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun exportJsonBackup() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val all = container.swatchDao.getAllSwatchesSync()
                val items = BackupSwatchMapper.toExportItems(all)
                val json =
                    ExportStudioEngine.toBackupJson(
                        items,
                        boardName = appContext.localizedString(R.string.settings_backup_board_name),
                    )
                val dispatched =
                    ChromaShareFileHelper.shareBytesExport(
                        context = appContext,
                        fileName = "chromatruelab_backup.json",
                        mimeType = "application/json",
                        bytes = json.toByteArray(StandardCharsets.UTF_8),
                        chooserTitle = appContext.localizedString(R.string.settings_chooser_export_json),
                    )
                val msg =
                    if (dispatched) {
                        appContext.localizedString(R.string.settings_msg_exported_json_format, items.size)
                    } else {
                        appContext.localizedString(R.string.settings_msg_share_sheet_failed)
                    }
                _uiState.update { it.copy(statusMessage = msg) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_export_io_error))
                }
            } catch (_: SecurityException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_export_perm_error))
                }
            } catch (_: IllegalStateException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_export_state_error))
                }
            } catch (_: SQLiteException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_export_db_error))
                }
            } catch (_: OutOfMemoryError) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_export_oom_error))
                }
            }
        }
    }

    fun importJsonBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val raw =
                    ChromaShareFileHelper.readBoundedUtf8Text(appContext, uri).getOrElse { err ->
                        _uiState.update {
                            val fallback = appContext.localizedString(R.string.settings_msg_import_read_failed)
                            it.copy(statusMessage = err.message ?: fallback)
                        }
                        return@launch
                    }
                val payload = ExportStudioEngine.parseBackupJson(raw)
                val entities = BackupSwatchMapper.toEntities(payload.swatches.take(500))
                if (entities.isNotEmpty()) {
                    container.boardDao.insertAllSwatches(entities)
                    ChromaWidgetUpdater.refreshAll(appContext)
                }
                val msg = appContext.localizedString(R.string.settings_msg_imported_json_format, entities.size)
                _uiState.update { it.copy(statusMessage = msg) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_import_io_error))
                }
            } catch (_: SecurityException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_import_perm_error))
                }
            } catch (_: SerializationException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_import_invalid_json))
                }
            } catch (_: IllegalArgumentException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_import_corrupt))
                }
            } catch (_: IllegalStateException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_import_state_error))
                }
            } catch (_: SQLiteException) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_import_db_error))
                }
            } catch (_: OutOfMemoryError) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_import_oom_error))
                }
            } catch (_: StackOverflowError) {
                _uiState.update {
                    it.copy(statusMessage = appContext.localizedString(R.string.settings_msg_import_nested_error))
                }
            }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    class Factory(
        private val context: Context,
        private val container: AppContainer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appCtx = context.applicationContext
            return SettingsViewModel(appCtx, container) as T
        }
    }
}

private fun Context.localizedString(
    resId: Int,
    vararg args: Any,
): String {
    val ctx = AppLocaleManager.wrapContext(this)
    return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
}

private fun deleteDirectoryContents(dir: File): Long {
    if (!dir.exists() || !dir.isDirectory) return 0L
    var total = 0L
    dir.listFiles()?.forEach { child ->
        total +=
            if (child.isDirectory) {
                val nested = deleteDirectoryContents(child)
                child.delete()
                nested
            } else {
                val len = child.length()
                if (child.delete()) len else 0L
            }
    }
    return total
}
