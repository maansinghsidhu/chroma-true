package io.appfactory.chromatruelab.domain.session

import io.appfactory.chromatruelab.domain.color.ChromaticAdaptation
import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.color.ColorSpaceFormats
import io.appfactory.chromatruelab.domain.colors.IsccNbsColorNamer
import io.appfactory.chromatruelab.domain.model.SampledColorInfo
import io.appfactory.chromatruelab.domain.model.SurfaceExtractionResult
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared in-memory active optical specimen session bridging Studio, Inspector, and Boards.
 */
class ActiveColorSession {
    private val initialSample: SampledColorInfo =
        createPlaceholderSample(ColorScience.argb(66, 102, 74))

    private val _currentSample = MutableStateFlow(initialSample)
    val currentSample: StateFlow<SampledColorInfo> = _currentSample.asStateFlow()

    private val _surfaceExtraction = MutableStateFlow<SurfaceExtractionResult?>(null)
    val surfaceExtraction: StateFlow<SurfaceExtractionResult?> = _surfaceExtraction.asStateFlow()

    @Volatile
    private var hasAuthoritativeSample: Boolean = false

    @Volatile
    private var latestSampleEpochMs: Long = 0L

    @Synchronized
    fun currentEpochMs(): Long = latestSampleEpochMs

    @Synchronized
    fun updateSample(
        sample: SampledColorInfo,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        hasAuthoritativeSample = true
        latestSampleEpochMs = maxOf(latestSampleEpochMs, timestampMs)
        _currentSample.value = sample
    }

    @Synchronized
    fun restoreSampleIfNewer(
        sample: SampledColorInfo,
        savedTimestampMs: Long,
        preferOnTie: Boolean = false,
    ): Boolean {
        val accept =
            when {
                !hasAuthoritativeSample -> true
                preferOnTie -> savedTimestampMs >= latestSampleEpochMs
                else -> savedTimestampMs > latestSampleEpochMs
            }
        if (accept) {
            hasAuthoritativeSample = true
            latestSampleEpochMs = maxOf(latestSampleEpochMs, savedTimestampMs)
            _currentSample.value = sample
        }
        return accept
    }

    @Synchronized
    fun updateSurfaceExtraction(result: SurfaceExtractionResult?) {
        _surfaceExtraction.value = result
        if (result != null) {
            hasAuthoritativeSample = true
            latestSampleEpochMs = maxOf(latestSampleEpochMs, System.currentTimeMillis())
            _currentSample.value = result.trueSurfaceColor
        }
    }
}

fun createPlaceholderSample(
    rawArgb: Int,
    calibration: WhiteBalanceCalibration = WhiteBalanceCalibration(),
): SampledColorInfo {
    val calibrated = ChromaticAdaptation.applyWhiteBalance(rawArgb, calibration)
    val lab = ColorScience.argbToLab(calibrated)
    val (plainName, spokenCue) = IsccNbsColorNamer.describeColor(calibrated, lab)
    return SampledColorInfo(
        rawArgb = rawArgb,
        calibratedArgb = calibrated,
        hex = ColorScience.formatHex(calibrated),
        red = ColorScience.red(calibrated),
        green = ColorScience.green(calibrated),
        blue = ColorScience.blue(calibrated),
        lab = lab,
        oklch = ColorSpaceFormats.argbToOklch(calibrated),
        hsl = ColorSpaceFormats.argbToHsl(calibrated),
        cmyk = ColorSpaceFormats.argbToCmyk(calibrated),
        plainEnglishName = plainName,
        spokenCue = spokenCue,
        topMatches = emptyList(),
    )
}
