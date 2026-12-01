package io.appfactory.chromatruelab.domain.vision

import android.graphics.Bitmap
import io.appfactory.chromatruelab.domain.model.SurfaceExtractionResult
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration

/**
 * Flavor-isolated on-device semantic surface segmenter & palette extractor.
 * - `foss`: Apache-2.0 LiteRT (`CompiledModel`) + CIELAB connected-surface refinement.
 * - `play`: Google MediaPipe Tasks `ImageSegmenter` + CIELAB connected-surface refinement.
 */
interface SurfaceSegmenter {
    val engineName: String

    suspend fun extractSurfacePalette(
        bitmap: Bitmap,
        tapNormX: Float,
        tapNormY: Float,
        calibration: WhiteBalanceCalibration,
    ): SurfaceExtractionResult

    fun close() = Unit
}
