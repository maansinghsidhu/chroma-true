package io.appfactory.chromatruelab.ui.screens.boards

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.room.withTransaction
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.data.local.ProjectBoardEntity
import io.appfactory.chromatruelab.data.local.SwatchEntity
import io.appfactory.chromatruelab.domain.color.ColorCatalogRepository
import io.appfactory.chromatruelab.domain.export.ExportStudioEngine
import io.appfactory.chromatruelab.domain.export.ExportSwatchItem
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.platform.AccountState
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.AuthCapabilities
import io.appfactory.chromatruelab.platform.ChromaShareFileHelper
import io.appfactory.chromatruelab.platform.ChromaWidgetUpdater
import io.appfactory.chromatruelab.platform.CloudSyncState
import io.appfactory.chromatruelab.platform.PdfSwatchCardPrinter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.nio.charset.StandardCharsets

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
) {
    SVG("SVG Board", "svg", "image/svg+xml"),
    CSS_COMPOSE("CSS & Color.kt", "txt", "text/plain"),
    ADOBE_ASE("Adobe ASE", "ase", "application/octet-stream"),
    PDF_PRINT("Printable PDF", "pdf", "application/pdf"),
}

data class BoardsUiState(
    val searchQuery: String = "",
    val swatches: List<SwatchEntity> = emptyList(),
    val boards: List<ProjectBoardEntity> = emptyList(),
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val syncState: CloudSyncState = CloudSyncState(),
    val authCapabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = false,
            providerLabel = "On-Device Storage",
        ),
    val showProSheetFor: String? = null,
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BoardsViewModel(
    private val appContext: Context,
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val initialQuery = savedStateHandle.get<String>(KEY_SEARCH_QUERY).orEmpty()
    private val queryFlow = MutableStateFlow(initialQuery)
    private val _uiState =
        MutableStateFlow(
            BoardsUiState(
                searchQuery = initialQuery,
                isBillingLive = container.entitlementRepository.isBillingLive,
                authCapabilities = container.accountAuthRepository.capabilities,
            ),
        )
    val uiState: StateFlow<BoardsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            queryFlow
                .flatMapLatest { q ->
                    if (q.isBlank()) {
                        container.swatchDao.observeSwatches()
                    } else {
                        container.swatchDao.searchSwatches(q.trim())
                    }
                }.collect { list ->
                    _uiState.update { it.copy(swatches = list) }
                }
        }
        viewModelScope.launch {
            container.boardDao.observeBoards().collect { boards ->
                _uiState.update { it.copy(boards = boards) }
            }
        }
        viewModelScope.launch {
            container.entitlementRepository.tier.collect { tier ->
                _uiState.update { it.copy(tier = tier) }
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
    }

    fun onSearchQueryChanged(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
        queryFlow.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun inspectSwatch(swatch: SwatchEntity) {
        container.activeColorSession.updateSample(ColorCatalogRepository.analyzeColor(swatch.calibratedArgb))
        _uiState.update { it.copy(statusMessage = "Loaded ${swatch.plainName} into Inspector") }
    }

    fun toggleWidgetPin(swatch: SwatchEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val targetPinned = !swatch.pinnedOnWidget
                if (targetPinned) {
                    val currentlyPinned = container.swatchDao.getPinnedSwatchesSync(10)
                    if (currentlyPinned.size >= 4) {
                        container.swatchDao.setSwatchPinned(currentlyPinned.last().id, false)
                    }
                }
                container.swatchDao.setSwatchPinned(swatch.id, targetPinned)
                ChromaWidgetUpdater.refreshAll(appContext)
                val msg = if (targetPinned) "Pinned ${swatch.hex} to Home Widget" else "Unpinned ${swatch.hex}"
                _uiState.update { it.copy(statusMessage = msg) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(statusMessage = "Database error updating pinned swatch") }
            } catch (_: IllegalStateException) {
                _uiState.update { it.copy(statusMessage = "Unable to update pinned swatch") }
            }
        }
    }

    fun deleteSwatch(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                container.swatchDao.deleteSwatchById(id)
                ChromaWidgetUpdater.refreshAll(appContext)
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(statusMessage = "Database error deleting swatch") }
            } catch (_: IllegalStateException) {
                _uiState.update { it.copy(statusMessage = "Unable to delete swatch") }
            }
        }
    }

    fun createBoardFromLatest(
        name: String,
        description: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val boardTitle = name.trim().ifBlank { "Room Palette ${_uiState.value.boards.size + 1}" }
                container.database.withTransaction {
                    val unboarded = container.swatchDao.getUnboardedSwatchesSync().take(5)
                    val fallbackSwatches =
                        unboarded.ifEmpty { container.swatchDao.getAllSwatchesSync().take(5) }
                    val previewHexes =
                        if (fallbackSwatches.isNotEmpty()) {
                            fallbackSwatches.joinToString(",") { it.hex }
                        } else {
                            container.activeColorSession.currentSample.value.hex
                        }
                    val boardId =
                        container.boardDao.insertBoard(
                            ProjectBoardEntity(
                                name = boardTitle,
                                description = description.trim().ifBlank { "Calibrated paint & palette board" },
                                paletteHexesCsv = previewHexes,
                                createdAtMs = System.currentTimeMillis(),
                            ),
                        )
                    unboarded.forEach { sw ->
                        container.swatchDao.updateSwatch(sw.copy(boardId = boardId))
                    }
                }
                _uiState.update { it.copy(statusMessage = "Created board '$boardTitle'") }
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(statusMessage = "Database error creating project board") }
            } catch (_: IllegalStateException) {
                _uiState.update { it.copy(statusMessage = "Unable to create project board") }
            }
        }
    }

    fun deleteBoard(boardId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                container.boardDao.deleteBoardById(boardId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(statusMessage = "Database error deleting board") }
            } catch (_: IllegalStateException) {
                _uiState.update { it.copy(statusMessage = "Unable to delete board") }
            }
        }
    }

    fun exportSwatches(
        format: ExportFormat,
        board: ProjectBoardEntity? = null,
    ) {
        if (_uiState.value.tier == AppTier.FREE) {
            _uiState.update { it.copy(showProSheetFor = "Studio Swatch Board Export (${format.label})") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val ok = BoardExportDispatcher.collectAndDispatch(appContext, container, format, board)
            val msg =
                if (ok) {
                    "Prepared ${format.label} export"
                } else {
                    "Unable to export ${format.label} (no share/PDF app or storage error)"
                }
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun syncCloudNow() {
        val account = _uiState.value.accountState as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            val result = container.cloudSyncRepository.syncNow(account.uid)
            val msg =
                result.fold(
                    onSuccess = { sync -> sync.message ?: "Cloud backup synced" },
                    onFailure = { err -> err.message ?: "Unable to sync right now" },
                )
            _uiState.update { it.copy(statusMessage = msg) }
        }
    }

    fun updateSheetOrStatus(
        unlockPro: Boolean = false,
        proTitle: String? = null,
        clearStatus: Boolean = false,
    ) {
        if (unlockPro) {
            viewModelScope.launch {
                container.entitlementRepository.setPreviewTier(AppTier.PRO)
                _uiState.update { it.copy(showProSheetFor = null, statusMessage = "Pro Preview unlocked") }
            }
        } else {
            _uiState.update { state ->
                state.copy(
                    showProSheetFor = proTitle,
                    statusMessage = if (clearStatus) null else state.statusMessage,
                )
            }
        }
    }

    class Factory(
        private val context: Context,
        private val container: AppContainer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>,
            extras: CreationExtras,
        ): T {
            val appCtx = context.applicationContext
            val handle = runCatching { extras.createSavedStateHandle() }.getOrDefault(SavedStateHandle())
            return BoardsViewModel(appCtx, container, handle) as T
        }
    }

    private companion object {
        const val KEY_SEARCH_QUERY = "boards_search_query"
    }
}

private object BoardExportDispatcher {
    suspend fun collectAndDispatch(
        context: Context,
        container: AppContainer,
        format: ExportFormat,
        board: ProjectBoardEntity?,
    ): Boolean = try {
        val items = collectExportItems(container, board)
        val title = board?.name ?: "ChromaTrue Project Swatches"
        val slug =
            title
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(64)
                .ifBlank { "chromatruelab" }
        when (format) {
            ExportFormat.SVG -> {
                val svg = ExportStudioEngine.toSvgBoard(title, items)
                ChromaShareFileHelper.shareBytesExport(
                    context = context,
                    fileName = "${slug}_board.svg",
                    mimeType = format.mimeType,
                    bytes = svg.toByteArray(StandardCharsets.UTF_8),
                    chooserTitle = "Export SVG Swatch Board",
                )
            }
            ExportFormat.CSS_COMPOSE -> {
                val code = ExportStudioEngine.toCssAndComposeTokens(title, items)
                ChromaShareFileHelper.shareBytesExport(
                    context = context,
                    fileName = "${slug}_tokens.txt",
                    mimeType = format.mimeType,
                    bytes = code.toByteArray(StandardCharsets.UTF_8),
                    chooserTitle = "Export CSS & Compose Tokens",
                )
            }
            ExportFormat.ADOBE_ASE -> {
                val aseBytes = ExportStudioEngine.toAdobeAseBytes(items)
                ChromaShareFileHelper.shareBytesExport(
                    context = context,
                    fileName = "${slug}_swatches.ase",
                    mimeType = format.mimeType,
                    bytes = aseBytes,
                    chooserTitle = "Export Adobe Swatch Exchange (.ase)",
                )
            }
            ExportFormat.PDF_PRINT -> {
                val pdfFile = PdfSwatchCardPrinter.writeSwatchBoardPdf(context, title, items, "${slug}_card.pdf")
                ChromaShareFileHelper.shareExistingFile(
                    context = context,
                    file = pdfFile,
                    mimeType = format.mimeType,
                    chooserTitle = "Export Printable PDF Swatch Card",
                )
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: IllegalStateException) {
        false
    } catch (_: SQLiteException) {
        false
    }

    private suspend fun collectExportItems(
        container: AppContainer,
        board: ProjectBoardEntity?,
    ): List<ExportSwatchItem> {
        val entities =
            if (board != null) {
                container.swatchDao.getSwatchesForBoardSync(board.id).ifEmpty {
                    container.swatchDao.getAllSwatchesSync().take(8)
                }
            } else {
                container.swatchDao.getAllSwatchesSync().take(12)
            }
        val activePalette = container.activeColorSession.surfaceExtraction.value?.dominantPalette
        return when {
            entities.isNotEmpty() ->
                entities.map { sw ->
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
            !activePalette.isNullOrEmpty() ->
                activePalette.map { p ->
                    ExportSwatchItem(
                        name = p.plainName,
                        hex = p.hex,
                        argb = p.argb,
                        ralCode = p.nearestMatch?.entry?.code.orEmpty(),
                        ralName = p.nearestMatch?.entry?.name.orEmpty(),
                        deltaE = p.nearestMatch?.deltaE2000 ?: 0.0,
                        lab = p.lab,
                    )
                }
            else -> listOf(ExportStudioEngine.fromSampled(container.activeColorSession.currentSample.value))
        }
    }
}
