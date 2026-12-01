package io.appfactory.chromatruelab.domain.vision

import io.appfactory.chromatruelab.domain.color.ColorCatalogRepository
import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.color.ColorSpaceFormats
import io.appfactory.chromatruelab.domain.colors.IsccNbsColorNamer
import io.appfactory.chromatruelab.domain.model.ColorCatalogSource
import io.appfactory.chromatruelab.domain.model.HarmonySuggestion
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.domain.model.OklchColor
import io.appfactory.chromatruelab.domain.model.PaletteSwatchItem
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Deterministic CIELAB K-Means++ palette extractor and OKLCH paint harmony generator.
 */
object LabKMeansExtractor {
    fun averageLinearRgb(
        pixels: IntArray,
        indices: List<Int>,
    ): Int {
        if (indices.isEmpty()) return ColorScience.argb(128, 128, 128)
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0
        for (idx in indices) {
            val c = pixels[idx]
            rSum += ColorScience.srgbChannelToLinear(ColorScience.red(c))
            gSum += ColorScience.srgbChannelToLinear(ColorScience.green(c))
            bSum += ColorScience.srgbChannelToLinear(ColorScience.blue(c))
        }
        val n = indices.size.toDouble()
        return ColorScience.argb(
            ColorScience.linearToSrgbChannel(rSum / n),
            ColorScience.linearToSrgbChannel(gSum / n),
            ColorScience.linearToSrgbChannel(bSum / n),
        )
    }

    fun runLabKMeans(
        pixels: IntArray,
        labs: Array<LabColor>,
        indices: List<Int>,
        k: Int = 5,
    ): List<PaletteSwatchItem> {
        if (indices.isEmpty()) return emptyList()
        val clusterCount = min(k, indices.size)
        val centroids = initKMeansPlusPlus(labs, indices, clusterCount)
        val assignments = IntArray(indices.size)
        iterateClusters(labs, indices, centroids, assignments, clusterCount)

        val grouped = Array(clusterCount) { ArrayList<Int>() }
        for (p in indices.indices) {
            grouped[assignments[p]].add(indices[p])
        }
        val total = indices.size.toFloat()
        return grouped
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.size }
            .map { clusterIndices ->
                val repArgb = averageLinearRgb(pixels, clusterIndices)
                val repLab = ColorScience.argbToLab(repArgb)
                val (plainName, _) = IsccNbsColorNamer.describeColor(repArgb, repLab)
                val nearest = ColorCatalogRepository.findTopMatches(repLab, limit = 1).firstOrNull()
                PaletteSwatchItem(
                    argb = repArgb,
                    hex = ColorScience.formatHex(repArgb),
                    lab = repLab,
                    plainName = plainName,
                    proportion = clusterIndices.size.toFloat() / total,
                    nearestMatch = nearest,
                )
            }
    }

    private fun iterateClusters(
        labs: Array<LabColor>,
        indices: List<Int>,
        centroids: Array<LabColor>,
        assignments: IntArray,
        clusterCount: Int,
    ) {
        var step = 0
        var changed = true
        while (step < 12 && changed) {
            changed = assignNearest(labs, indices, centroids, assignments, clusterCount)
            if (changed) {
                recomputeCentroids(labs, indices, centroids, assignments, clusterCount)
            }
            step++
        }
    }

    private fun assignNearest(
        labs: Array<LabColor>,
        indices: List<Int>,
        centroids: Array<LabColor>,
        assignments: IntArray,
        clusterCount: Int,
    ): Boolean {
        var changed = false
        for (p in indices.indices) {
            val lab = labs[indices[p]]
            var bestC = 0
            var bestDist = Double.MAX_VALUE
            for (c in 0 until clusterCount) {
                val d = labDistSq(lab, centroids[c])
                if (d < bestDist) {
                    bestDist = d
                    bestC = c
                }
            }
            if (assignments[p] != bestC) {
                assignments[p] = bestC
                changed = true
            }
        }
        return changed
    }

    private fun recomputeCentroids(
        labs: Array<LabColor>,
        indices: List<Int>,
        centroids: Array<LabColor>,
        assignments: IntArray,
        clusterCount: Int,
    ) {
        val sumL = DoubleArray(clusterCount)
        val sumA = DoubleArray(clusterCount)
        val sumB = DoubleArray(clusterCount)
        val counts = IntArray(clusterCount)
        for (p in indices.indices) {
            val c = assignments[p]
            val lab = labs[indices[p]]
            sumL[c] += lab.l
            sumA[c] += lab.a
            sumB[c] += lab.b
            counts[c]++
        }
        for (c in 0 until clusterCount) {
            if (counts[c] > 0) {
                centroids[c] = LabColor(sumL[c] / counts[c], sumA[c] / counts[c], sumB[c] / counts[c])
            }
        }
    }

    private fun initKMeansPlusPlus(
        labs: Array<LabColor>,
        indices: List<Int>,
        k: Int,
    ): Array<LabColor> {
        val centers = ArrayList<LabColor>(k)
        centers.add(labs[indices[indices.size / 2]])
        val minDists = DoubleArray(indices.size) { Double.MAX_VALUE }
        while (centers.size < k) {
            val lastCenter = centers.last()
            var farthestIdx = 0
            var farthestDist = -1.0
            for (i in indices.indices) {
                val d = labDistSq(labs[indices[i]], lastCenter)
                if (d < minDists[i]) minDists[i] = d
                if (minDists[i] > farthestDist) {
                    farthestDist = minDists[i]
                    farthestIdx = i
                }
            }
            centers.add(labs[indices[farthestIdx]])
        }
        return centers.toTypedArray()
    }

    fun buildHarmonies(baseOklch: OklchColor): List<HarmonySuggestion> {
        val accentChroma = baseOklch.c.coerceIn(0.06, 0.19)
        val midL = baseOklch.l.coerceIn(0.38, 0.72)
        val trimOklch =
            if (baseOklch.l < 0.62) {
                OklchColor(l = 0.93, c = 0.015, h = baseOklch.h)
            } else {
                OklchColor(l = 0.28, c = 0.02, h = baseOklch.h)
            }
        val specs =
            listOf(
                "Complementary" to OklchColor(midL, accentChroma, (baseOklch.h + 180.0) % 360.0),
                "Split Accent" to OklchColor(midL, accentChroma, (baseOklch.h + 150.0) % 360.0),
                "Triadic" to OklchColor(midL, accentChroma, (baseOklch.h + 120.0) % 360.0),
                "Analogous" to OklchColor(midL, accentChroma, (baseOklch.h + 30.0) % 360.0),
                "Trim Paint" to trimOklch,
            )
        return specs.map { (role, oklch) ->
            val argb = ColorSpaceFormats.oklchToArgb(oklch)
            val lab = ColorScience.argbToLab(argb)
            val (name, _) = IsccNbsColorNamer.describeColor(argb, lab)
            val paintMatch =
                ColorCatalogRepository
                    .findTopMatches(lab, limit = 1, sourceFilter = ColorCatalogSource.PAINT_FAMILY)
                    .firstOrNull()
                    ?: ColorCatalogRepository.findTopMatches(lab, limit = 1).firstOrNull()
            HarmonySuggestion(
                role = role,
                argb = argb,
                hex = ColorScience.formatHex(argb),
                plainName = name,
                nearestPaint = paintMatch,
            )
        }
    }

    fun buildMaskPreview(
        calibratedPixels: IntArray,
        regionMask: BooleanArray,
        inliers: List<Int>,
    ): IntArray {
        val inlierSet = inliers.toHashSet()
        return IntArray(calibratedPixels.size) { i ->
            val base = calibratedPixels[i]
            val r = ColorScience.red(base)
            val g = ColorScience.green(base)
            val b = ColorScience.blue(base)
            when {
                i in inlierSet -> ColorScience.argb(r, g, b, 255)
                regionMask[i] -> ColorScience.argb(255, 191, 36, 220)
                else ->
                    ColorScience.argb(
                        (r * 0.32).roundToInt(),
                        (g * 0.32).roundToInt(),
                        (b * 0.32).roundToInt(),
                        255,
                    )
            }
        }
    }

    fun labDistSq(
        a: LabColor,
        b: LabColor,
    ): Double {
        val dl = a.l - b.l
        val da = a.a - b.a
        val db = a.b - b.b
        return dl * dl + da * da + db * db
    }
}
