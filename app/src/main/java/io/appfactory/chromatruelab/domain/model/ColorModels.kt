package io.appfactory.chromatruelab.domain.model

import androidx.annotation.StringRes
import io.appfactory.chromatruelab.R
import kotlinx.serialization.Serializable

/**
 * Perceptual CIE L*a*b* (D65/2-degree) color representation.
 */
@Serializable
data class LabColor(
    val l: Double,
    val a: Double,
    val b: Double,
)

/**
 * Cylindrical perceptual OKLCH representation (L in 0..1, C >= 0, H in 0..360).
 */
@Serializable
data class OklchColor(
    val l: Double,
    val c: Double,
    val h: Double,
)

@Serializable
data class HslColor(
    val h: Int,
    val s: Int,
    val l: Int,
)

@Serializable
data class CmykColor(
    val c: Int,
    val m: Int,
    val y: Int,
    val k: Int,
)

enum class ColorCatalogSource(val label: String) {
    RAL_CLASSIC("RAL Classic"),
    CSS_WEB("CSS / Web"),
    PAINT_FAMILY("Paint Family"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                RAL_CLASSIC -> R.string.catalog_ral_classic
                CSS_WEB -> R.string.catalog_css_web
                PAINT_FAMILY -> R.string.catalog_paint_family
            }
}

data class CatalogColorEntry(
    val code: String,
    val name: String,
    val argb: Int,
    val source: ColorCatalogSource,
    val familyTag: String,
    val lab: LabColor,
)

enum class MatchGrade(
    val glyph: String,
    val label: String,
    val maxDeltaE: Double,
) {
    EXACT("●", "EXACT", 1.5),
    CLOSE("◆", "CLOSE", 3.5),
    SHIFT("▲", "SHIFT", 7.0),
    DISTANT("✖", "DISTANT", Double.MAX_VALUE),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                EXACT -> R.string.grade_exact
                CLOSE -> R.string.grade_close
                SHIFT -> R.string.grade_shift
                DISTANT -> R.string.grade_distant
            }

    companion object {
        fun fromDeltaE(deltaE2000: Double): MatchGrade {
            if (!deltaE2000.isFinite()) return DISTANT
            return entries.firstOrNull { deltaE2000 < it.maxDeltaE } ?: DISTANT
        }
    }
}

data class ColorMatchResult(
    val entry: CatalogColorEntry,
    val deltaE2000: Double,
    val grade: MatchGrade,
)

enum class ApertureSize(
    val gridPx: Int,
    val label: String,
    val description: String,
) {
    PX_1(1, "1px", "Pinpoint 1×1"),
    PX_9(3, "9px", "Fine 3×3"),
    PX_25(5, "25px", "Standard 5×5"),
    PX_64(8, "64px", "Textured 8×8"),
    ;

    @get:StringRes
    val descriptionRes: Int
        get() =
            when (this) {
                PX_1 -> R.string.aperture_1px_desc
                PX_9 -> R.string.aperture_9px_desc
                PX_25 -> R.string.aperture_25px_desc
                PX_64 -> R.string.aperture_64px_desc
            }
}

enum class DaltonizationMode(
    val shortCode: String,
    val glyph: String,
    val title: String,
) {
    NONE("OFF", "○", "Natural"),
    PROTANOPIA("PROTAN", "◐", "Protanopia (Red-Weak)"),
    DEUTERANOPIA("DEUTAN", "◑", "Deuteranopia (Green-Weak)"),
    TRITANOPIA("TRITAN", "◒", "Tritanopia (Blue-Yellow)"),
    ;

    @get:StringRes
    val shortCodeRes: Int
        get() =
            when (this) {
                NONE -> R.string.dalton_off_short
                PROTANOPIA -> R.string.dalton_protan_short
                DEUTERANOPIA -> R.string.dalton_deutan_short
                TRITANOPIA -> R.string.dalton_tritan_short
            }

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                NONE -> R.string.dalton_none_title
                PROTANOPIA -> R.string.dalton_protan_title
                DEUTERANOPIA -> R.string.dalton_deutan_title
                TRITANOPIA -> R.string.dalton_tritan_title
            }
}

enum class VisionFilterIntent(val label: String) {
    ASSIST("Assist (Daltonize)"),
    SIMULATE("Simulate CVD"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                ASSIST -> R.string.vision_intent_assist
                SIMULATE -> R.string.vision_intent_simulate
            }
}

enum class ReticleMode(val label: String) {
    LOUPE("Loupe"),
    SURFACE("Surface AI"),
    RESISTOR("Resistor & Wire"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                LOUPE -> R.string.reticle_loupe
                SURFACE -> R.string.reticle_surface
                RESISTOR -> R.string.reticle_resistor
            }
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }
}

/**
 * Chromatic adaptation white-point calibration derived from a white-paper reference tap.
 * Multipliers convert sensor linear RGB toward D65 neutral balance via von Kries / Bradford transform.
 */
@Serializable
data class WhiteBalanceCalibration(
    val isCalibrated: Boolean = false,
    val gainR: Double = 1.0,
    val gainG: Double = 1.0,
    val gainB: Double = 1.0,
    val estimatedCctKelvin: Int = 6500,
    val referenceHex: String = "#FFFFFF",
    val calibratedAtEpochMs: Long = 0L,
) {
    val label: String
        get() = if (isCalibrated) "D65 CAL (${estimatedCctKelvin}K)" else "AUTO AWB"
}

data class SampledColorInfo(
    val rawArgb: Int,
    val calibratedArgb: Int,
    val hex: String,
    val red: Int,
    val green: Int,
    val blue: Int,
    val lab: LabColor,
    val oklch: OklchColor,
    val hsl: HslColor,
    val cmyk: CmykColor,
    val plainEnglishName: String,
    val spokenCue: String,
    val topMatches: List<ColorMatchResult>,
) {
    val bestMatch: ColorMatchResult?
        get() = topMatches.firstOrNull()
}

data class PaletteSwatchItem(
    val argb: Int,
    val hex: String,
    val lab: LabColor,
    val plainName: String,
    val proportion: Float,
    val nearestMatch: ColorMatchResult?,
)

data class HarmonySuggestion(
    val role: String,
    val argb: Int,
    val hex: String,
    val plainName: String,
    val nearestPaint: ColorMatchResult?,
)

data class SurfaceExtractionResult(
    val engineUsed: String,
    val trueSurfaceColor: SampledColorInfo,
    val dominantPalette: List<PaletteSwatchItem>,
    val harmonies: List<HarmonySuggestion>,
    val rejectedOutlierFraction: Float,
    val maskPreviewArgb: IntArray?,
    val maskWidth: Int,
    val maskHeight: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SurfaceExtractionResult) return false
        return engineUsed == other.engineUsed &&
            trueSurfaceColor == other.trueSurfaceColor &&
            dominantPalette == other.dominantPalette &&
            harmonies == other.harmonies &&
            rejectedOutlierFraction == other.rejectedOutlierFraction &&
            maskWidth == other.maskWidth &&
            maskHeight == other.maskHeight &&
            maskPreviewArgb.contentEquals(other.maskPreviewArgb)
    }

    override fun hashCode(): Int {
        var result = engineUsed.hashCode()
        result = 31 * result + trueSurfaceColor.hashCode()
        result = 31 * result + dominantPalette.hashCode()
        result = 31 * result + harmonies.hashCode()
        result = 31 * result + rejectedOutlierFraction.hashCode()
        result = 31 * result + (maskPreviewArgb?.contentHashCode() ?: 0)
        result = 31 * result + maskWidth
        result = 31 * result + maskHeight
        return result
    }
}

data class ResistorBandColor(
    val id: String,
    val label: String,
    val digit: Int?,
    val multiplier: Double?,
    val tolerancePercent: Double?,
    val argb: Int,
    val lab: LabColor,
)

data class ResistorDecodedResult(
    val bands: List<ResistorBandColor>,
    val formattedOhms: String,
    val toleranceText: String,
    val wirePairLabel: String,
)
