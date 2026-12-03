package io.appfactory.chromatruelab.ui.screens.inspector

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.chromatruelab.AppContainer
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.data.local.MultiLightComparisonEntity
import io.appfactory.chromatruelab.domain.color.ChromaticAdaptation
import io.appfactory.chromatruelab.domain.color.ColorCatalogRepository
import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.color.DeltaE2000
import io.appfactory.chromatruelab.domain.model.ColorCatalogSource
import io.appfactory.chromatruelab.domain.model.ColorMatchResult
import io.appfactory.chromatruelab.domain.model.HarmonySuggestion
import io.appfactory.chromatruelab.domain.model.PaletteSwatchItem
import io.appfactory.chromatruelab.domain.model.SampledColorInfo
import io.appfactory.chromatruelab.domain.model.SurfaceExtractionResult
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import io.appfactory.chromatruelab.domain.vision.SurfacePaletteEngine
import io.appfactory.chromatruelab.platform.AppLocaleManager
import io.appfactory.chromatruelab.platform.AppTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MultiLightEndpoint(
    val label: String,
    val argb: Int,
    val hex: String,
    val cctKelvin: Int,
)

data class InspectorUiState(
    val sample: SampledColorInfo,
    val sourceFilter: ColorCatalogSource? = null,
    val filteredMatches: List<ColorMatchResult> = emptyList(),
    val harmonies: List<HarmonySuggestion> = emptyList(),
    val surfaceExtraction: SurfaceExtractionResult? = null,
    val lightA: MultiLightEndpoint? = null,
    val lightB: MultiLightEndpoint? = null,
    val liveShiftDeltaE: Double? = null,
    val deltaEAlertThreshold: Double = 3.5,
    val savedComparisons: List<MultiLightComparisonEntity> = emptyList(),
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val showProSheetFor: String? = null,
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class InspectorViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val initialFilter =
        savedStateHandle.get<String>(KEY_SOURCE_FILTER)?.let { raw ->
            runCatching { ColorCatalogSource.valueOf(raw) }.getOrNull()
        }
    private val sourceFilterFlow = MutableStateFlow(initialFilter)
    private val initialLightA = InspectorStatePersistence.restoreEndpoint(savedStateHandle, KEY_LIGHT_A)
    private val initialLightB = InspectorStatePersistence.restoreEndpoint(savedStateHandle, KEY_LIGHT_B)
    private val initialShift =
        if (initialLightA != null && initialLightB != null) {
            DeltaE2000.compute(ColorScience.argbToLab(initialLightA.argb), ColorScience.argbToLab(initialLightB.argb))
        } else {
            null
        }
    private val _uiState =
        MutableStateFlow(
            InspectorUiState(
                sample = container.activeColorSession.currentSample.value,
                sourceFilter = initialFilter,
                filteredMatches = emptyList(),
                harmonies = emptyList(),
                lightA = initialLightA,
                lightB = initialLightB,
                liveShiftDeltaE = initialShift,
                isBillingLive = container.entitlementRepository.isBillingLive,
            ),
        )
    val uiState: StateFlow<InspectorUiState> = _uiState.asStateFlow()
    private var latestCalibration: WhiteBalanceCalibration = WhiteBalanceCalibration()
    private var lastCctKelvin: Int = 6500

    init {
        val sampleTriggerFlow =
            container.activeColorSession.currentSample
                .distinctUntilChanged { a, b ->
                    a.rawArgb == b.rawArgb &&
                        a.calibratedArgb == b.calibratedArgb &&
                        a.topMatches.size == b.topMatches.size
                }
        val calibrationFlow =
            container.preferencesRepository.settingsFlow
                .map { it.calibration }
                .distinctUntilChanged()
        viewModelScope.launch {
            val savedRaw = savedStateHandle.get<Int>(KEY_ACTIVE_ARGB)
            if (savedRaw != null) {
                val savedEpoch = savedStateHandle.get<Long>(KEY_SAMPLE_EPOCH_MS) ?: 1L
                val initCal = container.preferencesRepository.settingsFlow.first().calibration
                val restored =
                    withContext(Dispatchers.Default) {
                        ColorCatalogRepository.analyzeColor(savedRaw, initCal)
                    }
                container.activeColorSession.restoreSampleIfNewer(restored, savedEpoch, preferOnTie = true)
            }
            combine(sampleTriggerFlow, calibrationFlow, sourceFilterFlow) { sample, calibration, filter ->
                Triple(sample, calibration, filter)
            }.conflate()
                .mapLatest { (sample, calibration, filter) ->
                    val expectedArgb = ChromaticAdaptation.applyWhiteBalance(sample.rawArgb, calibration)
                    val calibratedSample =
                        if (sample.calibratedArgb == expectedArgb && sample.topMatches.isNotEmpty()) {
                            sample
                        } else {
                            ColorCatalogRepository.analyzeColor(sample.rawArgb, calibration)
                        }
                    val matches =
                        ColorCatalogRepository.findTopMatches(
                            lab = calibratedSample.lab,
                            limit = 6,
                            sourceFilter = filter,
                        )
                    val harmonies = SurfacePaletteEngine.buildHarmonies(calibratedSample.oklch)
                    InspectorComputedState(calibratedSample, calibration, matches, harmonies)
                }.flowOn(Dispatchers.Default)
                .collect { computed ->
                    latestCalibration = computed.calibration
                    lastCctKelvin = computed.calibration.estimatedCctKelvin
                    savedStateHandle[KEY_ACTIVE_ARGB] = computed.sample.rawArgb
                    savedStateHandle[KEY_SAMPLE_EPOCH_MS] = container.activeColorSession.currentEpochMs()
                    _uiState.update { state ->
                        state.copy(
                            sample = computed.sample,
                            filteredMatches = computed.matches,
                            harmonies = computed.harmonies,
                        )
                    }
                }
        }
        viewModelScope.launch {
            container.activeColorSession.surfaceExtraction.collect { extraction ->
                _uiState.update { it.copy(surfaceExtraction = extraction) }
            }
        }
        viewModelScope.launch {
            container.entitlementRepository.tier.collect { tier ->
                _uiState.update { it.copy(tier = tier) }
            }
        }
        viewModelScope.launch {
            container.preferencesRepository.settingsFlow
                .map { it.deltaEAlertThreshold }
                .distinctUntilChanged()
                .collect { threshold ->
                    _uiState.update { it.copy(deltaEAlertThreshold = threshold) }
                }
        }
        viewModelScope.launch {
            container.comparisonDao.observeComparisons().collect { list ->
                _uiState.update { it.copy(savedComparisons = list) }
            }
        }
    }

    fun setSourceFilter(source: ColorCatalogSource?) {
        savedStateHandle[KEY_SOURCE_FILTER] = source?.name
        sourceFilterFlow.value = source
        _uiState.update { state ->
            val quickMatches =
                ColorCatalogRepository.findTopMatches(
                    lab = state.sample.lab,
                    limit = 6,
                    sourceFilter = source,
                )
            state.copy(
                sourceFilter = source,
                filteredMatches = quickMatches,
            )
        }
    }

    fun selectPaletteSwatch(item: PaletteSwatchItem) {
        val nowMs = System.currentTimeMillis()
        savedStateHandle[KEY_ACTIVE_ARGB] = item.argb
        savedStateHandle[KEY_SAMPLE_EPOCH_MS] = nowMs
        viewModelScope.launch {
            val analyzed =
                withContext(Dispatchers.Default) {
                    ColorCatalogRepository.analyzeColor(item.argb, latestCalibration)
                }
            container.activeColorSession.updateSample(analyzed, nowMs)
        }
    }

    fun lockLight(isLightA: Boolean) {
        if (!requirePro(localizedString(R.string.inspector_pro_feature_multilight))) return
        val s = _uiState.value.sample
        val label =
            localizedString(
                if (isLightA) R.string.inspector_light_daylight_format else R.string.inspector_light_warm_bulb_format,
                lastCctKelvin,
            )
        val endpoint = MultiLightEndpoint(label, s.calibratedArgb, s.hex, lastCctKelvin)
        val nextA = if (isLightA) endpoint else _uiState.value.lightA
        val nextB = if (isLightA) _uiState.value.lightB else endpoint
        InspectorStatePersistence.saveEndpoint(savedStateHandle, if (isLightA) KEY_LIGHT_A else KEY_LIGHT_B, endpoint)
        val shift =
            if (nextA != null && nextB != null) {
                DeltaE2000.compute(ColorScience.argbToLab(nextA.argb), ColorScience.argbToLab(nextB.argb))
            } else {
                null
            }
        _uiState.update { it.copy(lightA = nextA, lightB = nextB, liveShiftDeltaE = shift) }
    }

    fun saveMultiLightPair(title: String) {
        val state = _uiState.value
        val a = state.lightA
        val b = state.lightB
        if (requirePro(localizedString(R.string.inspector_pro_feature_multilight)) && a != null && b != null) {
            val de =
                state.liveShiftDeltaE
                    ?: DeltaE2000.compute(ColorScience.argbToLab(a.argb), ColorScience.argbToLab(b.argb))
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    container.comparisonDao.insertComparison(
                        MultiLightComparisonEntity(
                            title = title.ifBlank { state.sample.plainEnglishName },
                            lightALabel = a.label,
                            lightAArgb = a.argb,
                            lightACct = a.cctKelvin,
                            lightBLabel = b.label,
                            lightBArgb = b.argb,
                            lightBCct = b.cctKelvin,
                            deltaE2000 = de,
                            createdAtMs = System.currentTimeMillis(),
                        ),
                    )
                    _uiState.update {
                        it.copy(
                            statusMessage =
                            localizedString(R.string.inspector_msg_saved_pair_format, "%.1f".format(de)),
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: SQLiteException) {
                    _uiState.update {
                        it.copy(statusMessage = localizedString(R.string.inspector_msg_save_pair_db_error))
                    }
                } catch (_: IllegalStateException) {
                    _uiState.update {
                        it.copy(statusMessage = localizedString(R.string.inspector_msg_save_pair_error))
                    }
                }
            }
        }
    }

    fun deleteComparison(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                container.comparisonDao.deleteComparisonById(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                _uiState.update { it.copy(statusMessage = localizedString(R.string.inspector_msg_delete_db_error)) }
            } catch (_: IllegalStateException) {
                _uiState.update { it.copy(statusMessage = localizedString(R.string.inspector_msg_delete_error)) }
            }
        }
    }

    fun unlockProPreview() {
        viewModelScope.launch {
            container.entitlementRepository.setPreviewTier(AppTier.PRO)
            _uiState.update {
                it.copy(showProSheetFor = null, statusMessage = localizedString(R.string.inspector_msg_pro_active))
            }
        }
    }

    private fun localizedString(
        resId: Int,
        vararg args: Any,
    ): String {
        val ctx = AppLocaleManager.wrapContext(container.appContext)
        return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
    }

    fun setProSheet(featureTitle: String?) {
        _uiState.update { it.copy(showProSheetFor = featureTitle) }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun requirePro(featureTitle: String): Boolean {
        if (_uiState.value.tier == AppTier.PRO) return true
        _uiState.update { it.copy(showProSheetFor = featureTitle) }
        return false
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>,
            extras: CreationExtras,
        ): T {
            val handle = runCatching { extras.createSavedStateHandle() }.getOrDefault(SavedStateHandle())
            return InspectorViewModel(container, handle) as T
        }
    }

    private companion object {
        const val KEY_ACTIVE_ARGB = "inspector_active_argb"
        const val KEY_SAMPLE_EPOCH_MS = "inspector_sample_epoch_ms"
        const val KEY_SOURCE_FILTER = "inspector_source_filter"
        const val KEY_LIGHT_A = "inspector_light_a"
        const val KEY_LIGHT_B = "inspector_light_b"
    }
}

private data class InspectorComputedState(
    val sample: SampledColorInfo,
    val calibration: WhiteBalanceCalibration,
    val matches: List<ColorMatchResult>,
    val harmonies: List<HarmonySuggestion>,
)

private object InspectorStatePersistence {
    fun saveEndpoint(
        savedStateHandle: SavedStateHandle,
        prefix: String,
        endpoint: MultiLightEndpoint,
    ) {
        savedStateHandle["${prefix}_label"] = endpoint.label
        savedStateHandle["${prefix}_argb"] = endpoint.argb
        savedStateHandle["${prefix}_cct"] = endpoint.cctKelvin
    }

    fun restoreEndpoint(
        savedStateHandle: SavedStateHandle,
        prefix: String,
    ): MultiLightEndpoint? {
        val label = savedStateHandle.get<String>("${prefix}_label")
        val argb = savedStateHandle.get<Int>("${prefix}_argb")
        val cct = savedStateHandle.get<Int>("${prefix}_cct") ?: 6500
        return if (label != null && argb != null) {
            MultiLightEndpoint(label, argb, ColorScience.formatHex(argb), cct)
        } else {
            null
        }
    }
}
