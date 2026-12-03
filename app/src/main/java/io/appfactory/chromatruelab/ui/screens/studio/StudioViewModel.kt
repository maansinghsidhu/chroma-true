package io.appfactory.chromatruelab.ui.screens.studio

import android.content.Context
import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.data.local.SwatchEntity
import io.appfactory.chromatruelab.domain.color.ChromaticAdaptation
import io.appfactory.chromatruelab.domain.color.ColorCatalogRepository
import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.colors.ResistorColorTable
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.domain.model.DaltonizationMode
import io.appfactory.chromatruelab.domain.model.ResistorDecodedResult
import io.appfactory.chromatruelab.domain.model.ReticleMode
import io.appfactory.chromatruelab.domain.model.SampledColorInfo
import io.appfactory.chromatruelab.domain.model.SurfaceExtractionResult
import io.appfactory.chromatruelab.domain.model.VisionFilterIntent
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import io.appfactory.chromatruelab.domain.session.createPlaceholderSample
import io.appfactory.chromatruelab.platform.AppLocaleManager
import io.appfactory.chromatruelab.platform.AppTier
import io.appfactory.chromatruelab.platform.ChromaShareFileHelper
import io.appfactory.chromatruelab.platform.ChromaWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

data class StudioUiState(
    val reticleMode: ReticleMode = ReticleMode.LOUPE,
    val aperture: ApertureSize = ApertureSize.PX_25,
    val daltonizationMode: DaltonizationMode = DaltonizationMode.NONE,
    val filterIntent: VisionFilterIntent = VisionFilterIntent.ASSIST,
    val torchEnabled: Boolean = false,
    val isFrozen: Boolean = false,
    val isTtsAutoSpeak: Boolean = false,
    val ttsSpeechRate: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val calibration: WhiteBalanceCalibration = WhiteBalanceCalibration(),
    val tapNormX: Float = 0.5f,
    val tapNormY: Float = 0.5f,
    val sampledColor: SampledColorInfo,
    val resistorResult: ResistorDecodedResult? = null,
    val loadedPhotoBitmap: Bitmap? = null,
    val surfaceExtraction: SurfaceExtractionResult? = null,
    val isSegmentingSurface: Boolean = false,
    val cameraAvailable: Boolean = true,
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val showProSheetFor: String? = null,
    val statusMessage: String? = null,
)

enum class StudioAction {
    CALIBRATE_WHITE_PAPER,
    CLEAR_CALIBRATION,
    CYCLE_APERTURE,
    TOGGLE_TORCH,
    TOGGLE_FROZEN,
    TOGGLE_AUTO_TTS,
    SPEAK_NOW,
    SAVE_SWATCH,
    CLEAR_PHOTO,
    TOGGLE_VISION_INTENT,
    CAMERA_UNAVAILABLE,
    SHOW_PRO_SURFACE,
    UNLOCK_PRO,
    DISMISS_PRO_SHEET,
    CLEAR_STATUS,
}

class StudioViewModel(
    private val appContext: Context,
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val restoredReticle =
        savedStateHandle.get<String>(KEY_RETICLE)?.let {
            runCatching { ReticleMode.valueOf(it) }.getOrNull()
        } ?: ReticleMode.LOUPE
    private val restoredTapX = savedStateHandle.get<Float>(KEY_TAP_X)?.takeIf { it.isFinite() } ?: 0.5f
    private val restoredTapY = savedStateHandle.get<Float>(KEY_TAP_Y)?.takeIf { it.isFinite() } ?: 0.5f
    private val restoredFrozen = savedStateHandle.get<Boolean>(KEY_FROZEN) ?: false
    private val restoredSample =
        savedStateHandle.get<Int>(KEY_RAW_ARGB)?.let { raw ->
            createPlaceholderSample(raw)
        } ?: container.activeColorSession.currentSample.value

    private val _uiState =
        MutableStateFlow(
            StudioUiState(
                reticleMode = restoredReticle,
                tapNormX = restoredTapX,
                tapNormY = restoredTapY,
                isFrozen = restoredFrozen,
                sampledColor = restoredSample,
                isBillingLive = container.entitlementRepository.isBillingLive,
            ),
        )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()
    private var surfaceExtractionJob: Job? = null
    private var photoRestoreJob: Job? = null
    private var photoDecodeJob: Job? = null
    private var photoPersistJob: Job? = null
    private var samplingJob: Job? = null
    private val photoFileMutex = Mutex()
    private var surfaceExtractionGeneration: Long = 0L

    @Volatile
    private var lastSavedSampleTimeMs: Long = 0L

    init {
        photoRestoreJob =
            viewModelScope.launch {
                val initCal = container.preferencesRepository.settingsFlow.first().calibration
                val savedRaw = savedStateHandle.get<Int>(KEY_RAW_ARGB)
                val targetRaw = savedRaw ?: _uiState.value.sampledColor.rawArgb
                val hydratedSample =
                    withContext(Dispatchers.Default) {
                        ColorCatalogRepository.analyzeColor(targetRaw, initCal)
                    }
                if (savedRaw != null) {
                    val savedEpoch = savedStateHandle.get<Long>(KEY_SAMPLE_EPOCH_MS) ?: 0L
                    val accepted =
                        container.activeColorSession.restoreSampleIfNewer(
                            hydratedSample,
                            savedEpoch,
                            preferOnTie = false,
                        )
                    val shown = if (accepted) hydratedSample else container.activeColorSession.currentSample.value
                    _uiState.update { it.copy(calibration = initCal, sampledColor = shown) }
                } else {
                    container.activeColorSession.restoreSampleIfNewer(hydratedSample, 0L, preferOnTie = false)
                    _uiState.update { it.copy(calibration = initCal, sampledColor = hydratedSample) }
                }

                val restoredBitmap =
                    StudioBitmapSampler.decodeRestoredPhoto(
                        appContext = appContext,
                        cachedPath = savedStateHandle.get<String>(KEY_PHOTO_PATH),
                        pendingUri = savedStateHandle.get<String>(KEY_PENDING_PHOTO_URI),
                        photoFileMutex = photoFileMutex,
                    )
                if (restoredBitmap != null && StudioBitmapSampler.isUsable(restoredBitmap)) {
                    val base = _uiState.value.copy(loadedPhotoBitmap = restoredBitmap, calibration = initCal)
                    val (analyzed, resistor) =
                        withContext(Dispatchers.Default) {
                            StudioBitmapSampler.sampleBitmap(restoredBitmap, base.tapNormX, base.tapNormY, base)
                        }
                    val nowMs = System.currentTimeMillis()
                    savedStateHandle[KEY_RAW_ARGB] = analyzed.rawArgb
                    savedStateHandle[KEY_SAMPLE_EPOCH_MS] = nowMs
                    container.activeColorSession.updateSample(analyzed, nowMs)
                    _uiState.update {
                        it.copy(
                            loadedPhotoBitmap = restoredBitmap,
                            calibration = initCal,
                            sampledColor = analyzed,
                            resistorResult = resistor ?: it.resistorResult,
                        )
                    }
                    if (base.reticleMode == ReticleMode.SURFACE) {
                        container.entitlementRepository.refreshEntitlements()
                        if (container.entitlementRepository.tier.value == AppTier.PRO) {
                            runSurfaceExtraction(restoredBitmap, base.tapNormX, base.tapNormY)
                        }
                    }
                } else if (_uiState.value.isFrozen) {
                    savedStateHandle[KEY_FROZEN] = false
                    _uiState.update { it.copy(isFrozen = false) }
                }
            }
        viewModelScope.launch {
            container.preferencesRepository.settingsFlow.collect { settings ->
                val calChanged = settings.calibration != _uiState.value.calibration
                _uiState.update { state ->
                    state.copy(
                        aperture = settings.aperture,
                        daltonizationMode = settings.daltonizationMode,
                        filterIntent = settings.visionFilterIntent,
                        isTtsAutoSpeak = settings.ttsAutoSpeak,
                        ttsSpeechRate = settings.ttsSpeechRate,
                        hapticsEnabled = settings.hapticsEnabled,
                        calibration = settings.calibration,
                    )
                }
                if (calChanged) {
                    val rawArgb = _uiState.value.sampledColor.rawArgb
                    val recalibrated =
                        withContext(Dispatchers.Default) {
                            ColorCatalogRepository.analyzeColor(rawArgb, settings.calibration)
                        }
                    val nowMs = System.currentTimeMillis()
                    savedStateHandle[KEY_RAW_ARGB] = recalibrated.rawArgb
                    savedStateHandle[KEY_SAMPLE_EPOCH_MS] = nowMs
                    container.activeColorSession.updateSample(recalibrated, nowMs)
                    _uiState.update { it.copy(sampledColor = recalibrated) }
                }
            }
        }
        viewModelScope.launch {
            container.activeColorSession.currentSample.drop(1).collect { sessionSample ->
                if (_uiState.value.sampledColor != sessionSample) {
                    savedStateHandle[KEY_RAW_ARGB] = sessionSample.rawArgb
                    savedStateHandle[KEY_SAMPLE_EPOCH_MS] = container.activeColorSession.currentEpochMs()
                    _uiState.update { it.copy(sampledColor = sessionSample) }
                }
            }
        }
        viewModelScope.launch {
            container.entitlementRepository.tier.collect { tier ->
                _uiState.update { it.copy(tier = tier) }
            }
        }
        viewModelScope.launch {
            container.activeColorSession.surfaceExtraction.collect { extraction ->
                _uiState.update { it.copy(surfaceExtraction = extraction) }
            }
        }
    }

    fun onLiveFrameSampled(
        rawArgb: Int,
        resistorBands: List<Int>?,
    ) {
        val state = _uiState.value
        if (state.loadedPhotoBitmap != null || state.isFrozen) return
        val analyzed = ColorCatalogRepository.analyzeColor(rawArgb, state.calibration)
        val decodedResistor =
            resistorBands?.let { bands ->
                ResistorColorTable.decodeFourBand(
                    bands.map { b -> ChromaticAdaptation.applyWhiteBalance(b, state.calibration) },
                )
            }
        val nowMs = System.currentTimeMillis()
        container.activeColorSession.updateSample(analyzed, nowMs)
        if (nowMs - lastSavedSampleTimeMs >= 500L) {
            lastSavedSampleTimeMs = nowMs
            viewModelScope.launch(Dispatchers.Main) {
                val current = _uiState.value
                if (current.loadedPhotoBitmap == null && !current.isFrozen) {
                    savedStateHandle[KEY_RAW_ARGB] = rawArgb
                    savedStateHandle[KEY_SAMPLE_EPOCH_MS] = nowMs
                }
            }
        }
        _uiState.update { it.copy(sampledColor = analyzed, resistorResult = decodedResistor ?: it.resistorResult) }
        if (state.isTtsAutoSpeak) {
            container.ttsSpeaker.speakColor(analyzed.spokenCue, state.ttsSpeechRate, force = false)
        }
    }

    fun onPreviewTap(
        normX: Float,
        normY: Float,
        capturedCameraBitmap: Bitmap?,
    ) {
        val safeX = if (normX.isFinite()) normX.coerceIn(0.05f, 0.95f) else 0.5f
        val safeY = if (normY.isFinite()) normY.coerceIn(0.05f, 0.95f) else 0.5f
        savedStateHandle[KEY_TAP_X] = safeX
        savedStateHandle[KEY_TAP_Y] = safeY
        _uiState.update { it.copy(tapNormX = safeX, tapNormY = safeY) }
        val targetBitmap = _uiState.value.loadedPhotoBitmap ?: capturedCameraBitmap
        if (targetBitmap != null && StudioBitmapSampler.isUsable(targetBitmap)) {
            samplingJob?.cancel()
            samplingJob =
                viewModelScope.launch {
                    val snapshot = _uiState.value
                    val (analyzed, resistor) =
                        withContext(Dispatchers.Default) {
                            StudioBitmapSampler.sampleBitmap(targetBitmap, safeX, safeY, snapshot)
                        }
                    val nowMs = System.currentTimeMillis()
                    container.activeColorSession.updateSample(analyzed, nowMs)
                    savedStateHandle[KEY_RAW_ARGB] = analyzed.rawArgb
                    savedStateHandle[KEY_SAMPLE_EPOCH_MS] = nowMs
                    _uiState.update { it.copy(sampledColor = analyzed, resistorResult = resistor ?: it.resistorResult) }
                    if (_uiState.value.reticleMode == ReticleMode.SURFACE) {
                        runSurfaceExtraction(targetBitmap, safeX, safeY)
                    }
                }
        }
    }

    fun sampleBenchmarkColor(argb: Int) {
        val state = _uiState.value
        val analyzed = ColorCatalogRepository.analyzeColor(argb, state.calibration)
        val nowMs = System.currentTimeMillis()
        container.activeColorSession.updateSample(analyzed, nowMs)
        savedStateHandle[KEY_RAW_ARGB] = argb
        savedStateHandle[KEY_SAMPLE_EPOCH_MS] = nowMs
        _uiState.update { it.copy(sampledColor = analyzed, statusMessage = null) }
        if (state.isTtsAutoSpeak) {
            container.ttsSpeaker.speakColor(analyzed.spokenCue, state.ttsSpeechRate, force = true)
        }
    }

    fun loadPhotoFromUri(uri: Uri) {
        photoRestoreJob?.cancel()
        photoDecodeJob?.cancel()
        savedStateHandle[KEY_PENDING_PHOTO_URI] = uri.toString()
        photoDecodeJob =
            viewModelScope.launch {
                val decoded =
                    withContext(Dispatchers.IO) {
                        ChromaShareFileHelper.decodeOrientedBitmap(appContext, uri)
                    }
                if (decoded != null) {
                    loadPhotoBitmap(decoded)
                } else {
                    savedStateHandle.remove<String>(KEY_PENDING_PHOTO_URI)
                    _uiState.update {
                        it.copy(statusMessage = appContext.localizedString(R.string.studio_msg_decode_failed))
                    }
                }
            }
    }

    fun loadPhotoBitmap(bitmap: Bitmap) {
        if (!StudioBitmapSampler.isUsable(bitmap)) {
            _uiState.update { it.copy(statusMessage = appContext.localizedString(R.string.studio_msg_empty_image)) }
            return
        }
        photoRestoreJob?.cancel()
        savedStateHandle[KEY_TAP_X] = 0.5f
        savedStateHandle[KEY_TAP_Y] = 0.5f
        savedStateHandle[KEY_FROZEN] = false
        _uiState.update {
            it.copy(
                loadedPhotoBitmap = bitmap,
                tapNormX = 0.5f,
                tapNormY = 0.5f,
                isFrozen = false,
                statusMessage = appContext.localizedString(R.string.studio_msg_photo_loaded),
            )
        }
        photoPersistJob?.cancel()
        photoPersistJob =
            viewModelScope.launch(Dispatchers.IO) {
                val cachedFile = File(appContext.filesDir, SESSION_PHOTO_FILE)
                val savedOk =
                    photoFileMutex.withLock {
                        if (!isActive) return@withLock false
                        StudioBitmapSampler.persistBitmapToFile(bitmap, cachedFile)
                    }
                if (savedOk && isActive) {
                    withContext(Dispatchers.Main) {
                        if (_uiState.value.loadedPhotoBitmap === bitmap) {
                            savedStateHandle[KEY_PHOTO_PATH] = cachedFile.absolutePath
                            savedStateHandle.remove<String>(KEY_PENDING_PHOTO_URI)
                        }
                    }
                }
            }
        samplingJob?.cancel()
        samplingJob =
            viewModelScope.launch {
                val snapshot = _uiState.value
                val (analyzed, resistor) =
                    withContext(Dispatchers.Default) {
                        StudioBitmapSampler.sampleBitmap(bitmap, 0.5f, 0.5f, snapshot)
                    }
                val nowMs = System.currentTimeMillis()
                container.activeColorSession.updateSample(analyzed, nowMs)
                savedStateHandle[KEY_RAW_ARGB] = analyzed.rawArgb
                savedStateHandle[KEY_SAMPLE_EPOCH_MS] = nowMs
                _uiState.update { it.copy(sampledColor = analyzed, resistorResult = resistor ?: it.resistorResult) }
                if (_uiState.value.reticleMode == ReticleMode.SURFACE && _uiState.value.tier == AppTier.PRO) {
                    runSurfaceExtraction(bitmap, 0.5f, 0.5f)
                }
            }
    }

    fun runSurfaceExtraction(
        bitmap: Bitmap,
        normX: Float,
        normY: Float,
    ) {
        val state = _uiState.value
        if (state.tier == AppTier.FREE) {
            _uiState.update {
                it.copy(showProSheetFor = appContext.localizedString(R.string.studio_pro_feature_surface))
            }
            return
        }
        val generation = ++surfaceExtractionGeneration
        surfaceExtractionJob?.cancel()
        surfaceExtractionJob =
            viewModelScope.launch {
                _uiState.update { it.copy(isSegmentingSurface = true) }
                try {
                    val result =
                        container.surfaceSegmenter.extractSurfacePalette(bitmap, normX, normY, state.calibration)
                    if (generation == surfaceExtractionGeneration) {
                        container.activeColorSession.updateSurfaceExtraction(result)
                        savedStateHandle[KEY_RAW_ARGB] = result.trueSurfaceColor.rawArgb
                        savedStateHandle[KEY_SAMPLE_EPOCH_MS] = container.activeColorSession.currentEpochMs()
                        _uiState.update { current ->
                            // Freeze live camera frame analysis after isolating a surface so the next
                            // YUV frame does not overwrite the segmented surface specimen.
                            val freezeLiveFrame = current.loadedPhotoBitmap == null
                            current.copy(
                                isFrozen = current.isFrozen || freezeLiveFrame,
                                sampledColor = result.trueSurfaceColor,
                                surfaceExtraction = result,
                                statusMessage = appContext.localizedString(R.string.studio_msg_surface_isolated),
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: IllegalStateException) {
                    if (generation == surfaceExtractionGeneration) {
                        _uiState.update {
                            it.copy(statusMessage = appContext.localizedString(R.string.studio_msg_surface_unavailable))
                        }
                    }
                } catch (_: IllegalArgumentException) {
                    if (generation == surfaceExtractionGeneration) {
                        _uiState.update {
                            it.copy(
                                statusMessage = appContext.localizedString(R.string.studio_msg_surface_invalid_region),
                            )
                        }
                    }
                } catch (
                    // Guard unexpected TFLite/MediaPipe native extraction errors without swallowing cancellation
                    @Suppress("TooGenericExceptionCaught")
                    _: RuntimeException,
                ) {
                    if (generation == surfaceExtractionGeneration) {
                        _uiState.update {
                            it.copy(statusMessage = appContext.localizedString(R.string.studio_msg_surface_error))
                        }
                    }
                } finally {
                    if (generation == surfaceExtractionGeneration) {
                        _uiState.update { it.copy(isSegmentingSurface = false) }
                    }
                }
            }
    }

    fun setReticleMode(mode: ReticleMode) {
        savedStateHandle[KEY_RETICLE] = mode.name
        _uiState.update { it.copy(reticleMode = mode) }
        if (mode == ReticleMode.RESISTOR) {
            _uiState.value.loadedPhotoBitmap?.let { bmp ->
                samplingJob?.cancel()
                samplingJob =
                    viewModelScope.launch {
                        val cal = _uiState.value.calibration
                        val resistor =
                            withContext(Dispatchers.Default) {
                                StudioBitmapSampler.sampleResistorStrip(bmp, cal)
                            }
                        _uiState.update { it.copy(resistorResult = resistor) }
                    }
            }
        }
    }

    fun setDaltonizationMode(mode: DaltonizationMode) {
        viewModelScope.launch {
            container.preferencesRepository.updateSettings { it.copy(daltonizationMode = mode) }
        }
    }

    fun applyQuickLaunchMode(mode: String?) {
        when (mode) {
            "color_blind_eye" -> {
                viewModelScope.launch {
                    container.preferencesRepository.updateSettings { current ->
                        val nextMode =
                            if (current.daltonizationMode == DaltonizationMode.NONE) {
                                DaltonizationMode.DEUTERANOPIA
                            } else {
                                current.daltonizationMode
                            }
                        current.copy(daltonizationMode = nextMode, ttsAutoSpeak = true)
                    }
                }
            }
            "resistor" -> setReticleMode(ReticleMode.RESISTOR)
            "loupe" -> setReticleMode(ReticleMode.LOUPE)
        }
    }

    fun onAction(action: StudioAction) {
        if (action == StudioAction.CLEAR_PHOTO) {
            photoRestoreJob?.cancel()
            photoDecodeJob?.cancel()
            photoPersistJob?.cancel()
            surfaceExtractionGeneration++
            surfaceExtractionJob?.cancel()
            samplingJob?.cancel()
            savedStateHandle[KEY_TAP_X] = 0.5f
            savedStateHandle[KEY_TAP_Y] = 0.5f
            savedStateHandle[KEY_FROZEN] = false
            savedStateHandle.remove<String>(KEY_PHOTO_PATH)
            savedStateHandle.remove<String>(KEY_PENDING_PHOTO_URI)
            _uiState.update {
                it.copy(
                    loadedPhotoBitmap = null,
                    tapNormX = 0.5f,
                    tapNormY = 0.5f,
                    isFrozen = false,
                    isSegmentingSurface = false,
                )
            }
            container.activeColorSession.updateSurfaceExtraction(null)
            viewModelScope.launch(Dispatchers.IO) {
                photoFileMutex.withLock {
                    runCatching { File(appContext.filesDir, SESSION_PHOTO_FILE).delete() }
                    runCatching { File(appContext.filesDir, "$SESSION_PHOTO_FILE.tmp").delete() }
                }
            }
            return
        }
        val state = _uiState.value
        val handledToggle =
            StudioActionHelpers.handleToggleOrClear(
                action = action,
                uiState = _uiState,
                container = container,
                scope = viewModelScope,
                savedStateHandle = savedStateHandle,
            )
        if (handledToggle) return
        when (action) {
            StudioAction.CALIBRATE_WHITE_PAPER -> {
                val cal = ChromaticAdaptation.computeWhitePaperCalibration(state.sampledColor.rawArgb)
                viewModelScope.launch {
                    container.preferencesRepository.saveCalibration(cal)
                    ChromaWidgetUpdater.refreshAll(appContext)
                    val msg = appContext.localizedString(R.string.studio_msg_calibrated_format, cal.estimatedCctKelvin)
                    _uiState.update { it.copy(statusMessage = msg) }
                }
            }
            StudioAction.CLEAR_CALIBRATION ->
                viewModelScope.launch {
                    container.preferencesRepository.clearCalibration()
                    ChromaWidgetUpdater.refreshAll(appContext)
                    val msg = appContext.localizedString(R.string.studio_msg_cal_reset)
                    _uiState.update { it.copy(statusMessage = msg) }
                }
            StudioAction.CYCLE_APERTURE ->
                StudioActionHelpers.cycleAperture(state, _uiState, container, viewModelScope)
            StudioAction.SAVE_SWATCH ->
                viewModelScope.launch(Dispatchers.IO) {
                    val msg = StudioBitmapSampler.saveSwatch(appContext, container, state)
                    _uiState.update { it.copy(statusMessage = msg) }
                }
            StudioAction.SHOW_PRO_SURFACE ->
                _uiState.update {
                    it.copy(showProSheetFor = appContext.localizedString(R.string.studio_pro_feature_surface))
                }
            StudioAction.UNLOCK_PRO ->
                viewModelScope.launch {
                    container.entitlementRepository.setPreviewTier(AppTier.PRO)
                    val msg = appContext.localizedString(R.string.studio_msg_pro_unlocked)
                    _uiState.update { it.copy(showProSheetFor = null, statusMessage = msg) }
                }
            else -> Unit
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
            return StudioViewModel(appCtx, container, handle) as T
        }
    }

    private companion object {
        const val KEY_RETICLE = "studio_reticle_mode"
        const val KEY_TAP_X = "studio_tap_x"
        const val KEY_TAP_Y = "studio_tap_y"
        const val KEY_FROZEN = "studio_is_frozen"
        const val KEY_RAW_ARGB = "studio_raw_argb"
        const val KEY_SAMPLE_EPOCH_MS = "studio_sample_epoch_ms"
        const val KEY_PHOTO_PATH = "studio_photo_path"
        const val KEY_PENDING_PHOTO_URI = "studio_pending_photo_uri"
        const val SESSION_PHOTO_FILE = "studio_session_photo.png"
    }
}

private object StudioActionHelpers {
    fun handleToggleOrClear(
        action: StudioAction,
        uiState: MutableStateFlow<StudioUiState>,
        container: AppContainer,
        scope: kotlinx.coroutines.CoroutineScope,
        savedStateHandle: SavedStateHandle,
    ): Boolean {
        val state = uiState.value
        when (action) {
            StudioAction.TOGGLE_TORCH -> uiState.update { it.copy(torchEnabled = !it.torchEnabled) }
            StudioAction.TOGGLE_FROZEN -> {
                val nextFrozen = !state.isFrozen
                savedStateHandle["studio_is_frozen"] = nextFrozen && state.loadedPhotoBitmap != null
                uiState.update { it.copy(isFrozen = nextFrozen) }
            }
            StudioAction.TOGGLE_AUTO_TTS -> {
                val target = !state.isTtsAutoSpeak
                scope.launch { container.preferencesRepository.updateSettings { it.copy(ttsAutoSpeak = target) } }
                if (target) container.ttsSpeaker.speakColor(state.sampledColor.spokenCue, state.ttsSpeechRate, true)
            }
            StudioAction.SPEAK_NOW ->
                container.ttsSpeaker.speakColor(state.sampledColor.spokenCue, state.ttsSpeechRate, true)
            StudioAction.TOGGLE_VISION_INTENT -> {
                val next =
                    if (state.filterIntent == VisionFilterIntent.ASSIST) {
                        VisionFilterIntent.SIMULATE
                    } else {
                        VisionFilterIntent.ASSIST
                    }
                scope.launch { container.preferencesRepository.updateSettings { it.copy(visionFilterIntent = next) } }
            }
            StudioAction.CAMERA_UNAVAILABLE -> uiState.update { it.copy(cameraAvailable = false) }
            StudioAction.DISMISS_PRO_SHEET -> uiState.update { it.copy(showProSheetFor = null) }
            StudioAction.CLEAR_STATUS -> uiState.update { it.copy(statusMessage = null) }
            else -> return false
        }
        return true
    }

    fun cycleAperture(
        state: StudioUiState,
        uiState: MutableStateFlow<StudioUiState>,
        container: AppContainer,
        scope: kotlinx.coroutines.CoroutineScope,
    ) {
        val entries = ApertureSize.entries
        val next = entries[(entries.indexOf(state.aperture) + 1) % entries.size]
        scope.launch { container.preferencesRepository.updateSettings { it.copy(aperture = next) } }
        state.loadedPhotoBitmap?.let { bmp ->
            scope.launch {
                val (analyzed, resistor) =
                    withContext(Dispatchers.Default) {
                        StudioBitmapSampler.sampleBitmap(bmp, state.tapNormX, state.tapNormY, state, next)
                    }
                container.activeColorSession.updateSample(analyzed)
                uiState.update { it.copy(sampledColor = analyzed, resistorResult = resistor ?: it.resistorResult) }
            }
        }
    }
}

private object StudioBitmapSampler {
    fun isUsable(bitmap: Bitmap): Boolean = !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0

    suspend fun decodeRestoredPhoto(
        appContext: Context,
        cachedPath: String?,
        pendingUri: String?,
        photoFileMutex: Mutex,
    ): Bitmap? {
        if (!cachedPath.isNullOrBlank()) {
            val fromCache =
                photoFileMutex.withLock {
                    withContext(Dispatchers.IO) {
                        runCatching { BitmapFactory.decodeFile(cachedPath) }.getOrNull()
                    }
                }
            if (fromCache != null) return fromCache
        }
        return if (!pendingUri.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching { Uri.parse(pendingUri) }.getOrNull()?.let { uri ->
                    ChromaShareFileHelper.decodeOrientedBitmap(appContext, uri)
                }
            }
        } else {
            null
        }
    }

    fun sampleBitmap(
        bitmap: Bitmap,
        normX: Float,
        normY: Float,
        state: StudioUiState,
        apertureOverride: ApertureSize? = null,
    ): Pair<SampledColorInfo, ResistorDecodedResult?> {
        if (!isUsable(bitmap)) {
            return ColorCatalogRepository.analyzeColor(ColorScience.argb(128, 128, 128), state.calibration) to null
        }
        val softwareBmp = ensureSoftwareBitmap(bitmap)
        val safeX = if (normX.isFinite()) normX.coerceIn(0f, 1f) else 0.5f
        val safeY = if (normY.isFinite()) normY.coerceIn(0f, 1f) else 0.5f
        val aperture = apertureOverride ?: state.aperture
        val cx = (safeX * (softwareBmp.width - 1)).roundToInt().coerceIn(0, softwareBmp.width - 1)
        val cy = (safeY * (softwareBmp.height - 1)).roundToInt().coerceIn(0, softwareBmp.height - 1)
        val half = aperture.gridPx / 2
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0
        var count = 0
        for (y in (cy - half).coerceAtLeast(0)..(cy + half).coerceAtMost(softwareBmp.height - 1)) {
            for (x in (cx - half).coerceAtLeast(0)..(cx + half).coerceAtMost(softwareBmp.width - 1)) {
                val px = softwareBmp.getPixel(x, y)
                rSum += ColorScience.srgbChannelToLinear(ColorScience.red(px))
                gSum += ColorScience.srgbChannelToLinear(ColorScience.green(px))
                bSum += ColorScience.srgbChannelToLinear(ColorScience.blue(px))
                count++
            }
        }
        val rawArgb =
            if (count > 0) {
                ColorScience.argb(
                    ColorScience.linearToSrgbChannel(rSum / count),
                    ColorScience.linearToSrgbChannel(gSum / count),
                    ColorScience.linearToSrgbChannel(bSum / count),
                )
            } else {
                softwareBmp.getPixel(cx, cy)
            }
        val analyzed = ColorCatalogRepository.analyzeColor(rawArgb, state.calibration)
        val resistor =
            if (state.reticleMode == ReticleMode.RESISTOR) {
                sampleResistorStrip(softwareBmp, state.calibration)
            } else {
                null
            }
        if (softwareBmp !== bitmap) softwareBmp.recycle()
        return analyzed to resistor
    }

    fun sampleResistorStrip(
        bitmap: Bitmap,
        calibration: WhiteBalanceCalibration,
    ): ResistorDecodedResult {
        if (!isUsable(bitmap)) {
            return ResistorColorTable.decodeFourBand(emptyList())
        }
        val softwareBmp = ensureSoftwareBitmap(bitmap)
        val y = (softwareBmp.height * 0.5f).roundToInt().coerceIn(0, softwareBmp.height - 1)
        val samples =
            listOf(0.41f, 0.46f, 0.51f, 0.58f).map { f ->
                val x = (softwareBmp.width * f).roundToInt().coerceIn(0, softwareBmp.width - 1)
                ChromaticAdaptation.applyWhiteBalance(softwareBmp.getPixel(x, y), calibration)
            }
        if (softwareBmp !== bitmap) softwareBmp.recycle()
        return ResistorColorTable.decodeFourBand(samples)
    }

    private fun ensureSoftwareBitmap(bitmap: Bitmap): Bitmap {
        val isHardware =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bitmap.config == Bitmap.Config.HARDWARE
        return if (isHardware) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
    }

    fun persistBitmapToFile(
        bitmap: Bitmap,
        dest: File,
    ): Boolean = try {
        dest.parentFile?.mkdirs()
        val tmpFile = File(dest.parentFile, "${dest.name}.tmp")
        tmpFile.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, out) }
        val renamed =
            if (tmpFile.renameTo(dest)) {
                true
            } else {
                dest.delete()
                tmpFile.renameTo(dest)
            }
        renamed && dest.exists() && dest.length() > 0L
    } catch (_: IOException) {
        false
    } catch (_: IllegalStateException) {
        false
    }

    suspend fun saveSwatch(
        appContext: Context,
        container: AppContainer,
        state: StudioUiState,
    ): String {
        val locCtx = AppLocaleManager.wrapContext(appContext)
        val sample = state.sampledColor
        val best = sample.bestMatch
        val tag = if (state.calibration.isCalibrated) "D65 ${state.calibration.estimatedCctKelvin}K" else "Auto"
        return try {
            container.swatchDao.insertSwatch(
                SwatchEntity(
                    label = sample.plainEnglishName,
                    plainName = sample.plainEnglishName,
                    calibratedArgb = sample.calibratedArgb,
                    rawArgb = sample.rawArgb,
                    hex = sample.hex,
                    labL = sample.lab.l,
                    labA = sample.lab.a,
                    labB = sample.lab.b,
                    ralCode = best?.entry?.code.orEmpty(),
                    ralName = best?.entry?.name.orEmpty(),
                    deltaE = best?.deltaE2000 ?: 0.0,
                    cctKelvin = state.calibration.estimatedCctKelvin,
                    isCalibrated = state.calibration.isCalibrated,
                    lightingTag = tag,
                    createdAtMs = System.currentTimeMillis(),
                ),
            )
            locCtx.getString(R.string.studio_msg_swatch_saved_format, sample.plainEnglishName, sample.hex)
        } catch (e: CancellationException) {
            throw e
        } catch (_: SQLiteException) {
            locCtx.getString(R.string.studio_msg_swatch_save_db_error)
        } catch (_: IllegalStateException) {
            locCtx.getString(R.string.studio_msg_swatch_save_error)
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
