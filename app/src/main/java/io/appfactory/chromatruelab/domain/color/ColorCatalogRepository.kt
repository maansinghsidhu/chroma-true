package io.appfactory.chromatruelab.domain.color

import io.appfactory.chromatruelab.domain.colors.CssWebColorsCatalog
import io.appfactory.chromatruelab.domain.colors.IsccNbsColorNamer
import io.appfactory.chromatruelab.domain.colors.PaintFamilyCatalog
import io.appfactory.chromatruelab.domain.colors.RalClassicCatalog
import io.appfactory.chromatruelab.domain.model.CatalogColorEntry
import io.appfactory.chromatruelab.domain.model.ColorCatalogSource
import io.appfactory.chromatruelab.domain.model.ColorMatchResult
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.domain.model.MatchGrade
import io.appfactory.chromatruelab.domain.model.SampledColorInfo
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration

/**
 * Provides fast perceptual CIEDE2000 lookup across bundled RAL Classic, CSS/Web, and Paint Family catalogs.
 */
object ColorCatalogRepository {
    val allEntries: List<CatalogColorEntry> by lazy {
        RalClassicCatalog.entries + PaintFamilyCatalog.entries + CssWebColorsCatalog.entries
    }

    fun findTopMatches(
        lab: LabColor,
        limit: Int = 5,
        sourceFilter: ColorCatalogSource? = null,
    ): List<ColorMatchResult> {
        val pool = if (sourceFilter == null) allEntries else allEntries.filter { it.source == sourceFilter }
        return pool
            .map { entry ->
                val de = DeltaE2000.compute(lab, entry.lab)
                ColorMatchResult(
                    entry = entry,
                    deltaE2000 = de,
                    grade = MatchGrade.fromDeltaE(de),
                )
            }.sortedBy { it.deltaE2000 }
            .take(limit)
    }

    fun analyzeColor(
        rawArgb: Int,
        calibration: WhiteBalanceCalibration = WhiteBalanceCalibration(),
        sourceFilter: ColorCatalogSource? = null,
    ): SampledColorInfo {
        val calibrated = ChromaticAdaptation.applyWhiteBalance(rawArgb, calibration)
        val lab = ColorScience.argbToLab(calibrated)
        val oklch = ColorSpaceFormats.argbToOklch(calibrated)
        val hsl = ColorSpaceFormats.argbToHsl(calibrated)
        val cmyk = ColorSpaceFormats.argbToCmyk(calibrated)
        val (plainName, spokenCue) = IsccNbsColorNamer.describeColor(calibrated, lab)
        val matches = findTopMatches(lab, limit = 5, sourceFilter = sourceFilter)
        return SampledColorInfo(
            rawArgb = rawArgb,
            calibratedArgb = calibrated,
            hex = ColorScience.formatHex(calibrated),
            red = ColorScience.red(calibrated),
            green = ColorScience.green(calibrated),
            blue = ColorScience.blue(calibrated),
            lab = lab,
            oklch = oklch,
            hsl = hsl,
            cmyk = cmyk,
            plainEnglishName = plainName,
            spokenCue = spokenCue,
            topMatches = matches,
        )
    }
}
