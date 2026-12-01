package io.appfactory.chromatruelab.domain.color

import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Von Kries diagonal chromatic-adaptation white-paper calibration and McCamy CCT estimator.
 */
object ChromaticAdaptation {
    fun computeWhitePaperCalibration(
        paperSampleArgb: Int,
        timestampMs: Long = System.currentTimeMillis(),
    ): WhiteBalanceCalibration {
        val linR = max(0.04, ColorScience.srgbChannelToLinear(ColorScience.red(paperSampleArgb)))
        val linG = max(0.04, ColorScience.srgbChannelToLinear(ColorScience.green(paperSampleArgb)))
        val linB = max(0.04, ColorScience.srgbChannelToLinear(ColorScience.blue(paperSampleArgb)))
        val lum = 0.2126729 * linR + 0.7151522 * linG + 0.0721750 * linB
        val normR = linR / lum
        val normG = linG / lum
        val normB = linB / lum

        val rawGainR = (1.0 / normR).coerceIn(0.42, 2.35)
        val rawGainG = (1.0 / normG).coerceIn(0.55, 1.85)
        val rawGainB = (1.0 / normB).coerceIn(0.42, 2.65)
        val meanGain = 0.2126729 * rawGainR + 0.7151522 * rawGainG + 0.0721750 * rawGainB

        return WhiteBalanceCalibration(
            isCalibrated = true,
            gainR = (rawGainR / meanGain).coerceIn(0.40, 2.60),
            gainG = (rawGainG / meanGain).coerceIn(0.45, 2.10),
            gainB = (rawGainB / meanGain).coerceIn(0.40, 2.80),
            estimatedCctKelvin = estimateCctKelvin(paperSampleArgb),
            referenceHex = ColorScience.formatHex(paperSampleArgb),
            calibratedAtEpochMs = timestampMs,
        )
    }

    fun applyWhiteBalance(
        rawArgb: Int,
        calibration: WhiteBalanceCalibration,
    ): Int {
        if (!calibration.isCalibrated) return rawArgb
        val linR = ColorScience.srgbChannelToLinear(ColorScience.red(rawArgb)) * calibration.gainR
        val linG = ColorScience.srgbChannelToLinear(ColorScience.green(rawArgb)) * calibration.gainG
        val linB = ColorScience.srgbChannelToLinear(ColorScience.blue(rawArgb)) * calibration.gainB
        return ColorScience.argb(
            ColorScience.linearToSrgbChannel(linR),
            ColorScience.linearToSrgbChannel(linG),
            ColorScience.linearToSrgbChannel(linB),
        )
    }

    fun estimateCctKelvin(argb: Int): Int {
        val xyz = ColorScience.argbToXyz(argb)
        val sum = xyz[0] + xyz[1] + xyz[2]
        var result = 6500
        if (sum.isFinite() && sum >= 1e-6) {
            val x = xyz[0] / sum
            val y = xyz[1] / sum
            val denom = 0.1858 - y
            if (denom.isFinite() && abs(denom) >= 1e-4) {
                val n = (x - 0.3320) / denom
                val cct = 449.0 * n * n * n + 3525.0 * n * n + 6823.3 * n + 5520.33
                if (cct.isFinite()) result = cct.roundToInt().coerceIn(1800, 15000)
            }
        }
        return result
    }
}
