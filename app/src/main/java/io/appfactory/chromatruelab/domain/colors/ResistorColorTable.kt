package io.appfactory.chromatruelab.domain.colors

import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.color.DeltaE2000
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.domain.model.ResistorBandColor
import io.appfactory.chromatruelab.domain.model.ResistorDecodedResult
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Standard 12-color EIA resistor band table with CIEDE2000 matching and 25-pair / TIA-568 hints.
 */
object ResistorColorTable {
    val bands: List<ResistorBandColor> by lazy {
        listOf(
            createBand("black" to "Black", 0 to 1.0, null, 0xFF1A1A1A.toInt()),
            createBand("brown" to "Brown", 1 to 10.0, 1.0, 0xFF6B3E26.toInt()),
            createBand("red" to "Red", 2 to 100.0, 2.0, 0xFFC62828.toInt()),
            createBand("orange" to "Orange", 3 to 1_000.0, null, 0xFFEF6C00.toInt()),
            createBand("yellow" to "Yellow", 4 to 10_000.0, null, 0xFFFBC02D.toInt()),
            createBand("green" to "Green", 5 to 100_000.0, 0.5, 0xFF2E7D32.toInt()),
            createBand("blue" to "Blue", 6 to 1_000_000.0, 0.25, 0xFF1565C0.toInt()),
            createBand("violet" to "Violet", 7 to 10_000_000.0, 0.1, 0xFF6A1B9A.toInt()),
            createBand("grey" to "Grey", 8 to 100_000_000.0, 0.05, 0xFF787C82.toInt()),
            createBand("white" to "White", 9 to 1_000_000_000.0, null, 0xFFF0F0EC.toInt()),
            createBand("gold" to "Gold", null to 0.1, 5.0, 0xFFC59B27.toInt()),
            createBand("silver" to "Silver", null to 0.01, 10.0, 0xFFB0B7BD.toInt()),
        )
    }

    private val tipColors = listOf("White", "Red", "Black", "Yellow", "Violet")
    private val ringColors = listOf("Blue", "Orange", "Green", "Brown", "Grey")

    private fun createBand(
        idAndLabel: Pair<String, String>,
        digitAndMultiplier: Pair<Int?, Double>,
        tolerancePercent: Double?,
        argb: Int,
    ): ResistorBandColor = ResistorBandColor(
        id = idAndLabel.first,
        label = idAndLabel.second,
        digit = digitAndMultiplier.first,
        multiplier = digitAndMultiplier.second,
        tolerancePercent = tolerancePercent,
        argb = argb,
        lab = ColorScience.argbToLab(argb),
    )

    fun decodeFourBand(sampledBands: List<Int>): ResistorDecodedResult {
        if (sampledBands.size < 4) {
            return ResistorDecodedResult(
                bands = emptyList(),
                formattedOhms = "—",
                toleranceText = "—",
                wirePairLabel = "Sample 4 bands to decode",
            )
        }

        val digitCandidates = bands.filter { it.digit != null }
        val multiplierCandidates = bands.filter { it.multiplier != null }
        val toleranceCandidates = bands.filter { it.tolerancePercent != null }

        val band1 = nearestBand(ColorScience.argbToLab(sampledBands[0]), digitCandidates)
        val band2 = nearestBand(ColorScience.argbToLab(sampledBands[1]), digitCandidates)
        val band3 = nearestBand(ColorScience.argbToLab(sampledBands[2]), multiplierCandidates)
        val band4 = nearestBand(ColorScience.argbToLab(sampledBands[3]), toleranceCandidates)

        val significant = ((band1.digit ?: 0) * 10) + (band2.digit ?: 0)
        val ohms = significant * (band3.multiplier ?: 1.0)
        val toleranceText = band4.tolerancePercent?.let { "±${formatCleanDecimal(it)}%" } ?: "±20%"

        return ResistorDecodedResult(
            bands = listOf(band1, band2, band3, band4),
            formattedOhms = formatOhms(ohms),
            toleranceText = toleranceText,
            wirePairLabel = identifyWirePair(band1.label, band2.label),
        )
    }

    private fun nearestBand(
        sampleLab: LabColor,
        candidates: List<ResistorBandColor>,
    ): ResistorBandColor = candidates.minBy { candidate -> DeltaE2000.compute(sampleLab, candidate.lab) }

    private fun formatOhms(ohms: Double): String = when {
        ohms >= 1_000_000_000.0 -> "${formatCleanDecimal(ohms / 1_000_000_000.0)} GΩ"
        ohms >= 1_000_000.0 -> "${formatCleanDecimal(ohms / 1_000_000.0)} MΩ"
        ohms >= 1_000.0 -> "${formatCleanDecimal(ohms / 1_000.0)} kΩ"
        else -> "${formatCleanDecimal(ohms)} Ω"
    }

    private fun formatCleanDecimal(value: Double): String {
        val rounded = (value * 100.0).roundToInt() / 100.0
        val asInt = rounded.toInt()
        return if (rounded == asInt.toDouble()) {
            asInt.toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    private fun identifyWirePair(
        firstLabel: String,
        secondLabel: String,
    ): String {
        val resolved = resolveTipRing(firstLabel, secondLabel)
        return if (resolved != null) {
            val (tipIndex, ringIndex) = resolved
            val pairNumber = (tipIndex * 5) + ringIndex + 1
            val tipName = tipColors[tipIndex]
            val ringName = ringColors[ringIndex]
            val tiaNote = if (pairNumber in 1..4) " · TIA-568 Pair $pairNumber" else ""
            "25-Pair: Pair $pairNumber ($tipName / $ringName)$tiaNote"
        } else {
            "Wire check: $firstLabel / $secondLabel"
        }
    }

    private fun resolveTipRing(
        first: String,
        second: String,
    ): Pair<Int, Int>? {
        val t1 = tipColors.indexOf(first)
        val r1 = ringColors.indexOf(second)
        val t2 = tipColors.indexOf(second)
        val r2 = ringColors.indexOf(first)
        return when {
            t1 >= 0 && r1 >= 0 -> t1 to r1
            t2 >= 0 && r2 >= 0 -> t2 to r2
            else -> null
        }
    }
}
