package io.appfactory.chromatruelab.ui.screens.settings

import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.data.local.SwatchEntity
import io.appfactory.chromatruelab.data.preferences.ChromaUserSettings
import io.appfactory.chromatruelab.domain.color.ColorCatalogRepository
import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.export.ExportStudioEngine
import io.appfactory.chromatruelab.domain.export.ExportSwatchItem
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.AuthCapabilities
import io.appfactory.chromatruelab.platform.ChromaShareFileHelper
import io.appfactory.chromatruelab.platform.ChromaWidgetUpdater
import io.appfactory.chromatruelab.platform.EntitlementSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.nio.charset.StandardCharsets

data class SettingsUiState(
    val settings: ChromaUserSettings = ChromaUserSettings(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val authCapabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = true,
            isLiveFirebaseConfigured = false,
            providerLabel = "Local Profile",
        ),
    val savedSwatchCount: Int = 0,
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
            container.entitlementRepository.source.collect { src ->
                _uiState.update { it.copy(entitlementSource = src) }
            }
        }
        viewModelScope.launch {
            container.accountAuthRepository.accountState.collect { account ->
                _uiState.update { it.copy(accountState = account) }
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
                    "Pro Preview activated — all on-device AI/Vision tools unlocked"
                } else {
                    "Switched to Free Tier preview"
                }
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun updateSettings(transform: (ChromaUserSettings) -> ChromaUserSettings) {
        viewModelScope.launch { container.preferencesRepository.updateSettings(transform) }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            val result = container.accountAuthRepository.signInWithGoogle(activityContext)
            val msg =
                result.fold(
                    onSuccess = { signedIn -> "Signed in as ${signedIn.displayName}" },
                    onFailure = { err -> err.message ?: "Google Sign-In canceled or unavailable" },
                )
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            _uiState.update { it.copy(statusMessage = "Signed out; local offline swatches preserved") }
        }
    }

    fun clearCalibration() {
        viewModelScope.launch {
            container.preferencesRepository.clearCalibration()
            ChromaWidgetUpdater.refreshAll(appContext)
            _uiState.update { it.copy(statusMessage = "Room light calibration reset to Auto AWB") }
        }
    }

    fun exportJsonBackup() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val all = container.swatchDao.getAllSwatchesSync()
                val items =
                    all.map { sw ->
                        ExportSwatchItem(
                            name = sw.label,
                            hex = sw.hex,
                            argb = sw.calibratedArgb,
                            ralCode = sw.ralCode,
                            ralName = sw.ralName,
                            deltaE = sw.deltaE,
                            lab = LabColor(sw.labL, sw.labA, sw.labB),
                            lightingTag = sw.lightingTag,
                        )
                    }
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
                val raw = ChromaShareFileHelper.readBoundedUtf8Text(appContext, uri).getOrElse { err ->
                    _uiState.update { it.copy(statusMessage = err.message ?: "Unable to read backup file") }
                    return@launch
                }
                val payload = ExportStudioEngine.parseBackupJson(raw)
                val entities = BackupImportMapper.mapEntities(payload.swatches.take(500))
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

private object BackupImportMapper {
    private val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")

    fun mapEntities(items: List<ExportSwatchItem>): List<SwatchEntity> {
        val now = System.currentTimeMillis()
        return items.map { item ->
            val safeName = item.name.trim().take(64).ifBlank { "Imported Swatch" }
            val opaqueArgb = normalizeArgb(item.argb, item.hex)
            val analyzed = ColorCatalogRepository.analyzeColor(opaqueArgb)
            val safeHex =
                if (hexRegex.matches(item.hex.trim())) {
                    item.hex.trim().uppercase()
                } else {
                    ColorScience.formatHex(opaqueArgb)
                }
            SwatchEntity(
                label = safeName,
                plainName = analyzed.plainEnglishName,
                calibratedArgb = opaqueArgb,
                rawArgb = opaqueArgb,
                hex = safeHex,
                labL = finiteInRange(item.lab.l, analyzed.lab.l, 0.0, 100.0),
                labA = finiteInRange(item.lab.a, analyzed.lab.a, -128.0, 127.0),
                labB = finiteInRange(item.lab.b, analyzed.lab.b, -128.0, 127.0),
                ralCode =
                item.ralCode
                    .trim()
                    .take(32)
                    .ifBlank { analyzed.bestMatch?.entry?.code.orEmpty() },
                ralName =
                item.ralName
                    .trim()
                    .take(64)
                    .ifBlank { analyzed.bestMatch?.entry?.name.orEmpty() },
                deltaE = finiteInRange(item.deltaE, 0.0, 0.0, 200.0),
                cctKelvin = 6500,
                isCalibrated = false,
                lightingTag = item.lightingTag.trim().take(24).ifBlank { "D65" },
                createdAtMs = now,
            )
        }
    }

    private fun normalizeArgb(
        rawArgb: Int,
        hex: String,
    ): Int {
        val alpha = (rawArgb ushr 24) and 0xFF
        val parsed =
            if (alpha == 0 && hexRegex.matches(hex.trim())) {
                runCatching { android.graphics.Color.parseColor(hex.trim()) }.getOrDefault(0)
            } else {
                0
            }
        return when {
            parsed != 0 -> parsed
            alpha == 0 -> (rawArgb and 0x00FFFFFF) or (0xFF shl 24)
            else -> rawArgb
        }
    }

    private fun finiteInRange(
        raw: Double,
        fallback: Double,
        min: Double,
        max: Double,
    ): Double = if (raw.isFinite()) raw.coerceIn(min, max) else fallback
}
