package io.appfactory.chromatruelab.domain.colors

import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.model.LabColor
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Perceptual ISCC-NBS-inspired plain-English color namer and accessibility cue generator.
 */
object IsccNbsColorNamer {
    fun describeColor(
        argb: Int,
        lab: LabColor,
    ): Pair<String, String> {
        val r = ColorScience.red(argb)
        val g = ColorScience.green(argb)
        val b = ColorScience.blue(argb)
        val channelSpread = maxOf(r, g, b) - minOf(r, g, b)
        val chroma = hypot(lab.a, lab.b)
        val deg = Math.toDegrees(atan2(lab.b, lab.a))
        val hueDeg = ((deg % 360.0) + 360.0) % 360.0

        return when {
            chroma < 5.0 || channelSpread <= 3 -> describeAchromatic(lab)
            chroma < 16.0 -> describeLowChromaNeutral(lab.l, hueDeg)
            else -> ChromaticHueRules.describeChromatic(lab.l, chroma, hueDeg)
        }
    }

    private fun describeAchromatic(lab: LabColor): Pair<String, String> {
        val (name, tone) =
            when {
                lab.l >= 95.0 -> "Pure White" to "neutral bright tone"
                lab.l >= 83.0 && lab.b > 2.5 -> "Warm Off-White" to "warm light neutral"
                lab.l >= 83.0 -> "Cool Off-White" to "cool light neutral"
                lab.l >= 63.0 -> "Silver Grey" to "neutral light tone"
                lab.l >= 40.0 -> "Medium Grey" to "neutral midtone"
                lab.l >= 18.0 -> "Charcoal Grey" to "neutral dark tone"
                else -> "Jet Black" to "neutral dark tone"
            }
        return name to "$name, $tone"
    }

    private fun describeLowChromaNeutral(
        lightness: Double,
        hueDeg: Double,
    ): Pair<String, String> {
        val (name, cueDetail) =
            when {
                hueDeg in 25.0..110.0 -> warmNeutralLabel(lightness)
                hueDeg in 180.0..295.0 -> coolNeutralLabel(lightness)
                hueDeg in 110.0..180.0 ->
                    if (lightness >= 60.0) {
                        "Muted Sage" to "cool-green light tone"
                    } else {
                        "Olive Grey" to "muted dark tone"
                    }
                else ->
                    if (lightness >= 60.0) {
                        "Dusty Mauve" to "muted rose tone"
                    } else {
                        "Plum Grey" to "muted dark tone"
                    }
            }
        return name to "$name, $cueDetail"
    }

    private fun warmNeutralLabel(lightness: Double): Pair<String, String> = when {
        lightness >= 80.0 -> "Warm Cream" to "warm light tone"
        lightness >= 60.0 -> "Warm Beige" to "warm muted tone"
        lightness >= 38.0 -> "Warm Taupe" to "warm midtone"
        else -> "Dark Umber" to "warm dark tone"
    }

    private fun coolNeutralLabel(lightness: Double): Pair<String, String> = when {
        lightness >= 72.0 -> "Pale Slate" to "cool light tone"
        lightness >= 42.0 -> "Cool Slate Grey" to "cool midtone"
        else -> "Deep Slate" to "cool dark tone"
    }
}

private object ChromaticHueRules {
    fun describeChromatic(
        lightness: Double,
        chroma: Double,
        hueDeg: Double,
    ): Pair<String, String> {
        val baseName = baseChromaticName(lightness, chroma, hueDeg)
        val modifier = toneModifier(lightness, chroma)
        val fullName = if (modifier.isEmpty() || baseName.startsWith(modifier)) baseName else "$modifier $baseName"
        val temperature = if (hueDeg < 130.0 || hueDeg >= 310.0) "warm" else "cool"
        val character =
            when {
                chroma >= 70.0 -> "high chroma"
                lightness < 38.0 -> "$temperature dark tone"
                lightness >= 72.0 -> "$temperature light tone"
                else -> "$temperature midtone"
            }
        return fullName to "$fullName, $character"
    }

    private fun baseChromaticName(
        lightness: Double,
        chroma: Double,
        hueDeg: Double,
    ): String = when {
        hueDeg < 45.0 || hueDeg >= 342.0 -> warmRedOrangeBase(lightness, chroma, hueDeg)
        hueDeg < 96.0 -> orangeAmberBase(lightness, chroma, hueDeg)
        hueDeg < 120.0 -> yellowOliveBase(lightness, chroma, hueDeg)
        hueDeg < 162.0 -> greenBase(lightness, chroma)
        hueDeg < 308.0 -> coolHueBase(lightness, hueDeg)
        else -> violetMagentaBase(lightness, chroma)
    }

    private fun warmRedOrangeBase(
        lightness: Double,
        chroma: Double,
        hueDeg: Double,
    ): String = when {
        hueDeg in 22.0..45.0 && lightness < 38.0 -> "Mahogany Brown"
        hueDeg in 22.0..45.0 && chroma < 45.0 && lightness < 58.0 -> "Terracotta"
        hueDeg in 32.0..45.0 -> "Red-Orange"
        hueDeg in 22.0..32.0 -> "Scarlet Red"
        lightness >= 72.0 && chroma < 55.0 -> "Rose Pink"
        lightness >= 58.0 && hueDeg >= 342.0 -> "Magenta Pink"
        lightness < 35.0 -> "Burgundy Red"
        else -> "Crimson Red"
    }

    private fun orangeAmberBase(
        lightness: Double,
        chroma: Double,
        hueDeg: Double,
    ): String = if (hueDeg < 72.0) {
        when {
            lightness < 44.0 -> "Warm Brown"
            lightness >= 75.0 && chroma < 48.0 -> "Warm Peach"
            else -> "Tangerine Orange"
        }
    } else {
        when {
            lightness < 48.0 -> "Ochre Brown"
            chroma >= 62.0 -> "Amber Yellow"
            else -> "Warm Gold"
        }
    }

    private fun yellowOliveBase(
        lightness: Double,
        chroma: Double,
        hueDeg: Double,
    ): String = when {
        lightness < 58.0 -> "Olive Green"
        hueDeg >= 106.0 && chroma >= 65.0 -> "Lime Yellow"
        else -> "Lemon Yellow"
    }

    private fun greenBase(
        lightness: Double,
        chroma: Double,
    ): String = when {
        lightness < 42.0 -> "Forest Green"
        lightness >= 75.0 && chroma < 48.0 -> "Mint Green"
        chroma < 38.0 -> "Sage Green"
        else -> "Emerald Green"
    }

    private fun coolHueBase(
        lightness: Double,
        hueDeg: Double,
    ): String = when {
        hueDeg < 208.0 && lightness < 52.0 -> "Teal"
        hueDeg < 208.0 && lightness >= 72.0 -> "Aqua Cyan"
        hueDeg < 208.0 -> "Turquoise"
        hueDeg < 258.0 && lightness < 40.0 -> "Deep Cerulean"
        hueDeg < 258.0 && lightness >= 66.0 -> "Sky Blue"
        hueDeg < 258.0 -> "Cobalt Blue"
        lightness < 34.0 -> "Navy Blue"
        lightness >= 68.0 -> "Periwinkle Blue"
        else -> "Royal Blue"
    }

    private fun violetMagentaBase(
        lightness: Double,
        chroma: Double,
    ): String = when {
        lightness < 36.0 -> "Deep Plum"
        lightness >= 68.0 && chroma < 55.0 -> "Soft Lavender"
        chroma >= 72.0 -> "Magenta Pink"
        else -> "Violet"
    }

    private fun toneModifier(
        lightness: Double,
        chroma: Double,
    ): String = when {
        lightness < 24.0 -> "Very Dark"
        lightness < 42.0 -> if (chroma >= 28.0) "Deep" else "Dark"
        lightness >= 76.0 -> if (chroma < 38.0) "Pastel" else "Pale"
        chroma >= 72.0 -> "Vivid"
        chroma >= 55.0 -> "Bright"
        chroma < 30.0 -> "Dusty"
        chroma < 45.0 -> "Muted"
        else -> ""
    }
}
