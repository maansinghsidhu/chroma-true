package io.appfactory.chromatruelab.ui.screens.settings

import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.data.local.BackupSwatchMapper
import io.appfactory.chromatruelab.data.preferences.ChromaUserSettings
import io.appfactory.chromatruelab.domain.export.ExportStudioEngine
import io.appfactory.chromatruelab.platform.AccountState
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
                if (tier == AppTier.PRO) {
                    "Pro Studio preview enabled"
                } else {
                    "Free Plan active"
                }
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
                    onSuccess = { sync -> sync.message ?: "Cloud backup synced" },
                    onFailure = { err -> err.message ?: "Unable to sync right now" },
                )
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            container.cloudSyncRepository.resetLocalSyncMetadata()
            _uiState.update { it.copy(statusMessage = "Signed out. Your local swatches remain safe on device.") }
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
                            statusMessage = "Cloud account deleted. Returned to offline mode.",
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
            _uiState.update { it.copy(statusMessage = "Room light calibration reset to Auto AWB") }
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
            val msg = if (kb > 0L) "Cleared $kb KB of temporary cache" else "Temporary cache already clean"
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun exportJsonBackup() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val all = container.swatchDao.getAllSwatchesSync()
                val items = BackupSwatchMapper.toExportItems(all)
                val json = ExportStudioEngine.toBackupJson(items, boardName = "ChromaTrue Backup")
                val dispatched =
                    ChromaShareFileHelper.shareBytesExport(
                        context = appContext,
                        fileName = "chromatruelab_backup.json",
                        mimeType = "application/json",
                        bytes = json.toByteArray(StandardCharsets.UTF_8),
                        chooserTitle = "Export ChromaTrue JSON Backup",
                    )
                val msg =
                    if (dispatched) {
                        "Exported ${items.size} swatch(es) to JSON"
                    } else {
                        "Unable to open share sheet for JSON backup"
                    }
                _uiState.update { it.copy(statusMessage = msg) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.update { it.copy(statusMessage = "Storage error while exporting JSON backup") }
            } catch (_: SecurityException) {
                _uiState.update { it.copy(statusMessage = "Permission denied while exporting JSON backup") }
            } catch (_: IllegalStateException) {
                _uiState.update { it.copy(statusMessage = "Unable to export JSON backup cleanly") }
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(statusMessage = "Database error while reading swatches") }
            } catch (_: OutOfMemoryError) {
                _uiState.update { it.copy(statusMessage = "Too many swatches to export into memory") }
            }
        }
    }

    fun importJsonBackup(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val raw =
                    ChromaShareFileHelper.readBoundedUtf8Text(appContext, uri).getOrElse { err ->
                        _uiState.update { it.copy(statusMessage = err.message ?: "Unable to read backup file") }
                        return@launch
                    }
                val payload = ExportStudioEngine.parseBackupJson(raw)
                val entities = BackupSwatchMapper.toEntities(payload.swatches.take(500))
                if (entities.isNotEmpty()) {
                    container.boardDao.insertAllSwatches(entities)
                    ChromaWidgetUpdater.refreshAll(appContext)
                }
                _uiState.update {
                    it.copy(statusMessage = "Imported ${entities.size} swatch(es) from JSON backup")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                _uiState.update { it.copy(statusMessage = "Unable to read selected backup file") }
            } catch (_: SecurityException) {
                _uiState.update { it.copy(statusMessage = "Access denied for selected backup file") }
            } catch (_: SerializationException) {
                _uiState.update { it.copy(statusMessage = "Invalid ChromaTrue JSON backup format") }
            } catch (_: IllegalArgumentException) {
                _uiState.update { it.copy(statusMessage = "Corrupted JSON backup payload") }
            } catch (_: IllegalStateException) {
                _uiState.update { it.copy(statusMessage = "Unable to process selected backup") }
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(statusMessage = "Database error while importing backup") }
            } catch (_: OutOfMemoryError) {
                _uiState.update { it.copy(statusMessage = "Backup file is too large for device memory") }
            } catch (_: StackOverflowError) {
                _uiState.update { it.copy(statusMessage = "Backup JSON structure is too deeply nested") }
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
