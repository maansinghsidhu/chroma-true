package io.appfactory.chromatruelab

import io.appfactory.chromatruelab.domain.color.ChromaticAdaptation
import io.appfactory.chromatruelab.domain.color.ColorCatalogRepository
import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.color.ColorSpaceFormats
import io.appfactory.chromatruelab.domain.color.DaltonizationShaders
import io.appfactory.chromatruelab.domain.color.DeltaE2000
import io.appfactory.chromatruelab.domain.colors.ResistorColorTable
import io.appfactory.chromatruelab.domain.model.ColorCatalogSource
import io.appfactory.chromatruelab.domain.model.DaltonizationMode
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.domain.model.MatchGrade
import io.appfactory.chromatruelab.domain.model.VisionFilterIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ColorScienceUnitTest {
    @Test
    fun deltaE2000_matchesPublishedSharmaBenchmarks() {
        val sampleA = LabColor(l = 50.0, a = 2.6772, b = -79.7751)
        val sampleB = LabColor(l = 50.0, a = 0.0, b = -82.7485)

        assertEquals(0.0, DeltaE2000.compute(sampleA, sampleA), 1e-9)
        assertEquals(
            DeltaE2000.compute(sampleA, sampleB),
            DeltaE2000.compute(sampleB, sampleA),
            1e-9,
        )
        assertEquals(2.0425, DeltaE2000.compute(sampleA, sampleB), 0.002)
    }

    @Test
    fun colorSpaces_roundTripOklchHslCmyk() {
        val red = 0xFFFF0000.toInt()
        val olive = 0xFF4B573E.toInt()
        val white = 0xFFFFFFFF.toInt()
        val black = 0xFF000000.toInt()

        for (argb in listOf(red, olive, white, black)) {
            val roundTripped = ColorSpaceFormats.oklchToArgb(ColorSpaceFormats.argbToOklch(argb))
            assertTrue(abs(ColorScience.red(argb) - ColorScience.red(roundTripped)) <= 2)
            assertTrue(abs(ColorScience.green(argb) - ColorScience.green(roundTripped)) <= 2)
            assertTrue(abs(ColorScience.blue(argb) - ColorScience.blue(roundTripped)) <= 2)
        }

        val redHsl = ColorSpaceFormats.argbToHsl(red)
        assertEquals(0, redHsl.h)
        assertEquals(100, redHsl.s)
        assertEquals(50, redHsl.l)

        val whiteHsl = ColorSpaceFormats.argbToHsl(white)
        assertEquals(0, whiteHsl.s)
        assertEquals(100, whiteHsl.l)

        val blackHsl = ColorSpaceFormats.argbToHsl(black)
        assertEquals(0, blackHsl.s)
        assertEquals(0, blackHsl.l)

        val redCmyk = ColorSpaceFormats.argbToCmyk(red)
        assertEquals(0, redCmyk.c)
        assertEquals(100, redCmyk.m)
        assertEquals(100, redCmyk.y)
        assertEquals(0, redCmyk.k)

        val whiteCmyk = ColorSpaceFormats.argbToCmyk(white)
        assertEquals(0, whiteCmyk.k)
        val blackCmyk = ColorSpaceFormats.argbToCmyk(black)
        assertEquals(100, blackCmyk.k)
    }

    @Test
    fun chromaticAdaptation_correctsWarmTungstenPaperCast() {
        val warmBulbPaper = ColorScience.argb(255, 198, 138)
        val calibration = ChromaticAdaptation.computeWhitePaperCalibration(warmBulbPaper, timestampMs = 1_000L)

        assertTrue(calibration.isCalibrated)
        assertTrue(
            "Expected tungsten CCT in 2200..3600 but got ${calibration.estimatedCctKelvin}",
            calibration.estimatedCctKelvin in 2200..3600,
        )

        val corrected = ChromaticAdaptation.applyWhiteBalance(warmBulbPaper, calibration)
        val r = ColorScience.red(corrected)
        val g = ColorScience.green(corrected)
        val b = ColorScience.blue(corrected)
        val spread = maxOf(r, g, b) - minOf(r, g, b)
        assertTrue("Expected R/G/B pulled close to neutral D65, got ($r, $g, $b)", spread <= 6)
    }

    @Test
    fun daltonizationShaders_assistDistinguishesRedAndGreen() {
        val signalRed = 0xFFC62828.toInt()
        val leafGreen = 0xFF2E7D32.toInt()

        assertEquals(
            signalRed,
            DaltonizationShaders.applyToArgb(signalRed, DaltonizationMode.NONE, VisionFilterIntent.ASSIST),
        )
        assertEquals(
            leafGreen,
            DaltonizationShaders.applyToArgb(leafGreen, DaltonizationMode.NONE, VisionFilterIntent.SIMULATE),
        )

        for (mode in listOf(DaltonizationMode.PROTANOPIA, DaltonizationMode.DEUTERANOPIA)) {
            val assistedRed = DaltonizationShaders.applyToArgb(signalRed, mode, VisionFilterIntent.ASSIST)
            val assistedGreen = DaltonizationShaders.applyToArgb(leafGreen, mode, VisionFilterIntent.ASSIST)
            assertNotEquals(signalRed, assistedRed)
            assertNotEquals(leafGreen, assistedGreen)
            assertNotEquals(assistedRed, assistedGreen)
        }
    }

    @Test
    fun catalogRepository_findsExactRalAndCssMatches() {
        val ral6003Info = ColorCatalogRepository.analyzeColor(0xFF4B573E.toInt())
        val ralBest = ral6003Info.bestMatch!!
        assertEquals("RAL 6003", ralBest.entry.code)
        assertEquals(MatchGrade.EXACT, ralBest.grade)
        assertTrue(ralBest.deltaE2000 < 0.5)

        ral6003Info.topMatches.zipWithNext { first, second ->
            assertTrue(first.deltaE2000 <= second.deltaE2000)
        }

        val cssCrimson =
            ColorCatalogRepository.findTopMatches(
                lab = ColorScience.argbToLab(0xFFDC143C.toInt()),
                limit = 5,
                sourceFilter = ColorCatalogSource.CSS_WEB,
            )
        assertEquals("Crimson", cssCrimson.first().entry.name)
        assertTrue(cssCrimson.first().deltaE2000 < 0.5)
        cssCrimson.zipWithNext { first, second ->
            assertTrue(first.deltaE2000 <= second.deltaE2000)
        }
    }

    @Test
    fun resistorColorTable_decodesFourBandAndHandlesShortInput() {
        val yellow = 0xFFFBC02D.toInt()
        val violet = 0xFF6A1B9A.toInt()
        val red = 0xFFC62828.toInt()
        val gold = 0xFFC59B27.toInt()
        val brown = 0xFF6B3E26.toInt()
        val black = 0xFF1A1A1A.toInt()
        val orange = 0xFFEF6C00.toInt()

        val fourSevenK = ResistorColorTable.decodeFourBand(listOf(yellow, violet, red, gold))
        assertEquals("4.7 kΩ", fourSevenK.formattedOhms)
        assertEquals("±5%", fourSevenK.toleranceText)

        val tenK = ResistorColorTable.decodeFourBand(listOf(brown, black, orange, gold))
        assertEquals("10 kΩ", tenK.formattedOhms)
        assertEquals("±5%", tenK.toleranceText)

        val shortResult = ResistorColorTable.decodeFourBand(listOf(brown, black, orange))
        assertEquals("—", shortResult.formattedOhms)
        assertEquals("—", shortResult.toleranceText)
        assertTrue(shortResult.bands.isEmpty())
    }

    @Test
    fun chromaticAdaptationAndMatchGrade_guardSingularitiesAndNonFiniteInputs() {
        val singularities =
            listOf(
                0xFFFF00FF.toInt(),
                0xFF0000FF.toInt(),
                0xFF000000.toInt(),
                0xFFFFFFFF.toInt(),
                0xFFE633FF.toInt(),
            )
        singularities.forEach { argb ->
            val cct = ChromaticAdaptation.estimateCctKelvin(argb)
            assertTrue("Expected finite CCT in 1800..15000, got $cct", cct in 1800..15000)
        }
        assertEquals(MatchGrade.DISTANT, MatchGrade.fromDeltaE(Double.NaN))
        assertEquals(MatchGrade.DISTANT, MatchGrade.fromDeltaE(Double.POSITIVE_INFINITY))
    }
}
