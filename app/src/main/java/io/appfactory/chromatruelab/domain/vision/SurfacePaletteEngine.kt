package io.appfactory.chromatruelab.domain.vision

import android.graphics.Bitmap
import io.appfactory.chromatruelab.domain.color.ChromaticAdaptation
import io.appfactory.chromatruelab.domain.color.ColorCatalogRepository
import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.model.HarmonySuggestion
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.domain.model.OklchColor
import io.appfactory.chromatruelab.domain.model.SurfaceExtractionResult
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class SurfaceTapConfig(
    val tapNormX: Float,
    val tapNormY: Float,
    val calibration: WhiteBalanceCalibration,
    val engineLabel: String,
)

data class SemanticMaskInput(
    val mask: IntArray? = null,
    val width: Int = 0,
    val height: Int = 0,
)

/**
 * Perceptual CIELAB surface region-growing and specular/shadow outlier filtering.
 */
object SurfacePaletteEngine {
    private const val WORKING_MAX_DIM = 84

    fun extractFromBitmap(
        bitmap: Bitmap,
        config: SurfaceTapConfig,
        semanticInput: SemanticMaskInput = SemanticMaskInput(),
    ): SurfaceExtractionResult {
        val scaled = scaleForAnalysis(bitmap)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== bitmap) scaled.recycle()

        val remappedMask =
            if (semanticInput.mask != null && semanticInput.width > 0 && semanticInput.height > 0) {
                resampleMask(semanticInput.mask, semanticInput.width, semanticInput.height, w, h)
            } else {
                null
            }

        return extractFromPixels(
            pixels = pixels,
            width = w,
            height = h,
            tapNormX = config.tapNormX,
            tapNormY = config.tapNormY,
            calibration = config.calibration,
            engineLabel = config.engineLabel,
            semanticMask = remappedMask,
        )
    }

    @Suppress("LongParameterList")
    fun extractFromPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        tapNormX: Float,
        tapNormY: Float,
        calibration: WhiteBalanceCalibration,
        engineLabel: String,
        semanticMask: IntArray? = null,
    ): SurfaceExtractionResult {
        if (!hasValidPixelBuffer(pixels, width, height)) {
            val fallback = ColorCatalogRepository.analyzeColor(ColorScience.argb(128, 128, 128), calibration)
            return SurfaceExtractionResult(
                engineUsed = engineLabel,
                trueSurfaceColor = fallback,
                dominantPalette = emptyList(),
                harmonies = buildHarmonies(fallback.oklch),
                rejectedOutlierFraction = 0f,
                maskPreviewArgb = null,
                maskWidth = 0,
                maskHeight = 0,
            )
        }

        val calibratedPixels =
            IntArray(pixels.size) { i -> ChromaticAdaptation.applyWhiteBalance(pixels[i], calibration) }
        val labs = Array(pixels.size) { i -> ColorScience.argbToLab(calibratedPixels[i]) }
        val safeX = if (tapNormX.isFinite()) tapNormX.coerceIn(0f, 1f) else 0.5f
        val safeY = if (tapNormY.isFinite()) tapNormY.coerceIn(0f, 1f) else 0.5f
        val sx = (safeX * (width - 1)).roundToInt().coerceIn(0, width - 1)
        val sy = (safeY * (height - 1)).roundToInt().coerceIn(0, height - 1)

        val regionMask = growSurfaceMask(labs, width, height, sy * width + sx, semanticMask)
        val (inliers, rejectedFraction) = filterOutliers(calibratedPixels, labs, regionMask)
        val surfaceArgb = LabKMeansExtractor.averageLinearRgb(calibratedPixels, inliers)
        val trueSurfaceInfo = ColorCatalogRepository.analyzeColor(surfaceArgb, WhiteBalanceCalibration())
        val kMeansSource = if (inliers.size >= 18) inliers else calibratedPixels.indices.toList()

        return SurfaceExtractionResult(
            engineUsed = engineLabel,
            trueSurfaceColor = trueSurfaceInfo,
            dominantPalette = LabKMeansExtractor.runLabKMeans(calibratedPixels, labs, kMeansSource, k = 5),
            harmonies = buildHarmonies(trueSurfaceInfo.oklch),
            rejectedOutlierFraction = rejectedFraction,
            maskPreviewArgb = LabKMeansExtractor.buildMaskPreview(calibratedPixels, regionMask, inliers),
            maskWidth = width,
            maskHeight = height,
        )
    }

    fun buildHarmonies(baseOklch: OklchColor): List<HarmonySuggestion> = LabKMeansExtractor.buildHarmonies(baseOklch)

    private fun scaleForAnalysis(bitmap: Bitmap): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= WORKING_MAX_DIM) return bitmap
        val ratio = WORKING_MAX_DIM.toFloat() / maxSide.toFloat()
        val tw = max(1, (bitmap.width * ratio).roundToInt())
        val th = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, tw, th, true)
    }

    private fun resampleMask(
        src: IntArray,
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int,
    ): IntArray {
        val out = IntArray(dstW * dstH)
        for (y in 0 until dstH) {
            val sy = (y * srcH / dstH).coerceIn(0, srcH - 1)
            for (x in 0 until dstW) {
                val sx = (x * srcW / dstW).coerceIn(0, srcW - 1)
                out[y * dstW + x] = src[sy * srcW + sx]
            }
        }
        return out
    }

    private fun growSurfaceMask(
        labs: Array<LabColor>,
        width: Int,
        height: Int,
        seedIdx: Int,
        semanticMask: IntArray?,
    ): BooleanArray {
        val selected = BooleanArray(labs.size)
        val seedLab = labs[seedIdx]
        val seedClass = semanticMask?.getOrNull(seedIdx)
        val queue = IntArray(labs.size)
        var head = 0
        var tail = 0
        selected[seedIdx] = true
        queue[tail++] = seedIdx
        val maxDeltaLab = if (semanticMask != null) 28.0 else 23.0

        while (head < tail) {
            val idx = queue[head++]
            tail =
                expandMaskNeighbors(
                    idx = idx,
                    width = width,
                    labs = labs,
                    seedLab = seedLab,
                    seedClass = seedClass,
                    semanticMask = semanticMask,
                    maxDeltaLab = maxDeltaLab,
                    selected = selected,
                    queue = queue,
                    tail = tail,
                )
        }
        if (tail < 12) fillSeedPatch(selected, width, height, seedIdx)
        return selected
    }

    @Suppress("LongParameterList")
    private fun expandMaskNeighbors(
        idx: Int,
        width: Int,
        labs: Array<LabColor>,
        seedLab: LabColor,
        seedClass: Int?,
        semanticMask: IntArray?,
        maxDeltaLab: Double,
        selected: BooleanArray,
        queue: IntArray,
        tail: Int,
    ): Int {
        var nextTail = tail
        val x = idx % width
        val y = idx / width
        for (nb in intArrayOf(idx - 1, idx + 1, idx - width, idx + width)) {
            val withinBounds =
                nb in labs.indices && !selected[nb] && abs((nb % width) - x) + abs((nb / width) - y) == 1
            val matchesSemantic = seedClass == null || (withinBounds && semanticMask?.getOrNull(nb) == seedClass)
            if (withinBounds && matchesSemantic && isNeighborWithinLab(seedLab, labs[idx], labs[nb], maxDeltaLab)) {
                selected[nb] = true
                queue[nextTail++] = nb
            }
        }
        return nextTail
    }

    private fun isNeighborWithinLab(
        seedLab: LabColor,
        curLab: LabColor,
        nbLab: LabColor,
        maxDeltaLab: Double,
    ): Boolean {
        val dSeed = sqrt(LabKMeansExtractor.labDistSq(seedLab, nbLab))
        val dLocal = sqrt(LabKMeansExtractor.labDistSq(curLab, nbLab))
        return dSeed <= maxDeltaLab && dLocal <= 14.0
    }

    private fun fillSeedPatch(
        selected: BooleanArray,
        width: Int,
        height: Int,
        seedIdx: Int,
    ) {
        val sx = seedIdx % width
        val sy = seedIdx / width
        for (dy in -4..4) {
            for (dx in -4..4) {
                val nx = (sx + dx).coerceIn(0, width - 1)
                val ny = (sy + dy).coerceIn(0, height - 1)
                selected[ny * width + nx] = true
            }
        }
    }

    private fun filterOutliers(
        pixels: IntArray,
        labs: Array<LabColor>,
        regionMask: BooleanArray,
    ): Pair<List<Int>, Float> {
        val candidates = regionMask.indices.filter { regionMask[it] }
        if (candidates.size < 8) return candidates to 0f

        val sortedL = candidates.map { labs[it].l }.sorted()
        val medianL = sortedL[sortedL.size / 2]
        val inliers = ArrayList<Int>(candidates.size)
        var rejected = 0

        for (idx in candidates) {
            val lab = labs[idx]
            val chroma = hypot(lab.a, lab.b)
            val argb = pixels[idx]
            val maxChan = max(ColorScience.red(argb), max(ColorScience.green(argb), ColorScience.blue(argb)))
            val isGlare =
                (lab.l > 92.5 && chroma < 10.0 && medianL < 85.0) ||
                    (maxChan >= 252 && chroma < 8.0 && medianL < 82.0)
            val isDeepShadow = lab.l < 13.0 && medianL > 26.0
            if (isGlare || isDeepShadow) rejected++ else inliers.add(idx)
        }
        val finalInliers = if (inliers.size >= 4) inliers else candidates
        return finalInliers to (rejected.toFloat() / candidates.size.toFloat())
    }
}

private fun hasValidPixelBuffer(
    pixels: IntArray,
    width: Int,
    height: Int,
): Boolean = width > 0 && height > 0 && width.toLong() * height.toLong() <= pixels.size.toLong()
