package io.appfactory.chromatruelab

import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.color.DeltaE2000
import io.appfactory.chromatruelab.domain.export.ExportStudioEngine
import io.appfactory.chromatruelab.domain.export.ExportSwatchItem
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.domain.model.LabColor
import io.appfactory.chromatruelab.domain.model.WhiteBalanceCalibration
import io.appfactory.chromatruelab.domain.vision.CameraPixelMath
import io.appfactory.chromatruelab.domain.vision.SurfacePaletteEngine
import io.appfactory.chromatruelab.ui.screens.studio.computeFitImageBounds
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.abs

class VisionAndExportUnitTest {
    @Test
    fun cameraPixelMath_averagesApertures() {
        val emptyArgb =
            CameraPixelMath.sampleYuvAperture(
                yBytes = ByteArray(0),
                uBytes = ByteArray(0),
                vBytes = ByteArray(0),
                width = 0,
                height = 0,
                yRowStride = 0,
                uvRowStride = 0,
                uvPixelStride = 1,
                normX = 0.5f,
                normY = 0.5f,
                aperture = ApertureSize.PX_25,
            )
        assertEquals(ColorScience.argb(128, 128, 128), emptyArgb)

        val w = 20
        val h = 20
        val yBytes = ByteArray(w * h)
        val uBytes = ByteArray((w / 2) * (h / 2)) { 128.toByte() }
        val vBytes = ByteArray((w / 2) * (h / 2)) { 128.toByte() }
        for (py in 0 until h) {
            for (px in 0 until w) {
                yBytes[py * w + px] = (40 + px * 8).coerceIn(0, 255).toByte()
            }
        }

        for (aperture in ApertureSize.entries) {
            val sampled =
                CameraPixelMath.sampleYuvAperture(
                    yBytes = yBytes,
                    uBytes = uBytes,
                    vBytes = vBytes,
                    width = w,
                    height = h,
                    yRowStride = w,
                    uvRowStride = w / 2,
                    uvPixelStride = 1,
                    normX = 0.5f,
                    normY = 0.5f,
                    aperture = aperture,
                )
            assertTrue(ColorScience.red(sampled) in 90..140)
            assertTrue(abs(ColorScience.red(sampled) - ColorScience.green(sampled)) <= 2)
        }
    }

    @Test
    fun cameraPixelMath_samplesResistorStripAndFillCenterCrop() {
        val w = 20
        val h = 20
        val yBytes = ByteArray(w * h)
        val yBytesVertical = ByteArray(w * h)
        val uBytes = ByteArray((w / 2) * (h / 2)) { 128.toByte() }
        val vBytes = ByteArray((w / 2) * (h / 2)) { 128.toByte() }
        for (py in 0 until h) {
            for (px in 0 until w) {
                yBytes[py * w + px] = (40 + px * 8).coerceIn(0, 255).toByte()
                yBytesVertical[py * w + px] = (40 + py * 8).coerceIn(0, 255).toByte()
            }
        }
        val strip0 = sampleStripForRotation(yBytes, uBytes, vBytes, w, 0)
        val strip90 = sampleStripForRotation(yBytesVertical, uBytes, vBytes, w, 90)
        val strip180 = sampleStripForRotation(yBytes, uBytes, vBytes, w, 180)
        val strip270 = sampleStripForRotation(yBytesVertical, uBytes, vBytes, w, 270)

        assertTrue(ColorScience.red(strip0.first()) < ColorScience.red(strip0.last()))
        assertTrue(ColorScience.red(strip180.first()) > ColorScience.red(strip180.last()))
        // Portrait 90 CW: screen left-to-right (sx ascending) maps to sensor y descending (1 - sx).
        assertTrue(ColorScience.red(strip90.first()) > ColorScience.red(strip90.last()))
        // Portrait 270 CW: screen left-to-right (sx ascending) maps to sensor y ascending (sx).
        assertTrue(ColorScience.red(strip270.first()) < ColorScience.red(strip270.last()))

        val (cropX, cropY) =
            CameraPixelMath.compensateFillCenterCrop(
                normPoint = 0f to 0.5f,
                viewSize = 1080 to 1920,
                imageSize = 640 to 480,
                rotationDegrees = 90,
            )
        assertEquals(0.125f, cropX, 0.01f)
        assertEquals(0.5f, cropY, 0.01f)

        val imgW = 640
        val imgH = 480
        val cropYPlane = ByteArray(imgW * imgH) { 30.toByte() }
        val cropUPlane = ByteArray((imgW / 2) * (imgH / 2)) { 128.toByte() }
        val cropVPlane = ByteArray((imgW / 2) * (imgH / 2)) { 128.toByte() }
        for (py in 270..274) {
            for (px in 0 until imgW) cropYPlane[py * imgW + px] = 220.toByte()
        }
        for (py in 209..213) {
            for (px in 0 until imgW) cropYPlane[py * imgW + px] = 160.toByte()
        }
        val stripWithCrop =
            CameraPixelMath.sampleResistorStripYuv(
                yBytes = cropYPlane,
                uBytes = cropUPlane,
                vBytes = cropVPlane,
                width = imgW,
                height = imgH,
                yRowStride = imgW,
                uvRowStride = imgW / 2,
                uvPixelStride = 1,
                rotationDegrees = 90,
                viewWidth = 1080,
                viewHeight = 1920,
            )
        val stripWithoutCrop =
            CameraPixelMath.sampleResistorStripYuv(
                yBytes = cropYPlane,
                uBytes = cropUPlane,
                vBytes = cropVPlane,
                width = imgW,
                height = imgH,
                yRowStride = imgW,
                uvRowStride = imgW / 2,
                uvPixelStride = 1,
                rotationDegrees = 90,
            )
        assertEquals(4, stripWithCrop.size)
        assertTrue(ColorScience.red(stripWithCrop[0]) >= 210)
        assertTrue(ColorScience.red(stripWithCrop[3]) in 150..170)
        assertTrue(ColorScience.red(stripWithoutCrop[0]) <= 40)
        assertTrue(ColorScience.red(stripWithoutCrop[3]) <= 40)
    }

    private fun sampleStripForRotation(
        yBytes: ByteArray,
        uBytes: ByteArray,
        vBytes: ByteArray,
        squareSize: Int,
        rotation: Int,
    ): List<Int> = CameraPixelMath.sampleResistorStripYuv(
        yBytes = yBytes,
        uBytes = uBytes,
        vBytes = vBytes,
        width = squareSize,
        height = squareSize,
        yRowStride = squareSize,
        uvRowStride = squareSize / 2,
        uvPixelStride = 1,
        rotationDegrees = rotation,
    )

    @Test
    fun surfacePaletteEngine_filtersSpecularGlareAndDeepShadow() {
        val size = 24
        val sage = ColorScience.argb(110, 138, 114)
        val glare = ColorScience.argb(255, 255, 255)
        val shadow = ColorScience.argb(5, 5, 5)
        val pixels = buildGlareShadowGrid(size = size, sage = sage, glare = glare, shadow = shadow)

        val result =
            SurfacePaletteEngine.extractFromPixels(
                pixels = pixels,
                width = size,
                height = size,
                tapNormX = 0.5f,
                tapNormY = 0.5f,
                calibration = WhiteBalanceCalibration(),
                engineLabel = "CIELAB Test",
            )

        assertTrue(result.rejectedOutlierFraction > 0f)
        val sageLab = ColorScience.argbToLab(sage)
        val distanceFromSage = DeltaE2000.compute(sageLab, result.trueSurfaceColor.lab)
        assertTrue("Expected trueSurfaceColor close to sage, deltaE=$distanceFromSage", distanceFromSage < 4.0)
        assertTrue(result.dominantPalette.size in 1..5)
        assertEquals(5, result.harmonies.size)
    }

    @Test
    fun exportStudioEngine_generatesSvgTokensAndAse() {
        val oliveHex = "#4B573E"
        val items =
            listOf(
                ExportSwatchItem(
                    name = "Olive Green",
                    hex = oliveHex,
                    argb = 0xFF4B573E.toInt(),
                    ralCode = "RAL 6003",
                    ralName = "Olive Green",
                    deltaE = 0.2,
                    lab = LabColor(35.0, -7.0, 11.0),
                ),
            )

        val svg = ExportStudioEngine.toSvgBoard("Kitchen Trim", items)
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("</svg>"))
        assertTrue(svg.contains(oliveHex))

        val tokens = ExportStudioEngine.toCssAndComposeTokens("Kitchen Trim", items)
        assertTrue(tokens.contains(":root"))
        assertTrue(tokens.contains("Color(0xFF4B573E)"))

        val duplicateAndUnsafeItems =
            listOf(
                ExportSwatchItem(
                    name = "Olive Green",
                    hex = oliveHex,
                    argb = 0xFF4B573E.toInt(),
                    ralCode = "RAL 6003\n*/ evil",
                    lab = LabColor(35.0, -7.0, 11.0),
                    lightingTag = "D65\n// injected",
                ),
                ExportSwatchItem(
                    name = "Olive Green",
                    hex = "#6E8A72",
                    argb = 0xFF6E8A72.toInt(),
                    ralCode = "",
                    lab = LabColor(54.0, -10.0, 9.0),
                    lightingTag = "D65\r\n*/ break-comment",
                ),
            )
        val dedupedTokens = ExportStudioEngine.toCssAndComposeTokens("Trim\n*/ evil", duplicateAndUnsafeItems)
        assertTrue(dedupedTokens.contains("--trim-evil-olive-green: #4B573E; /* RAL 6003 * / evil */"))
        assertTrue(dedupedTokens.contains("--trim-evil-olive-green_2: #6E8A72; /* D65  * / break-comment */"))
        assertTrue(dedupedTokens.contains("val OliveGreen = Color(0xFF4B573E) // Olive Green (RAL 6003 * / evil)"))
        assertTrue(dedupedTokens.contains("val OliveGreen_2 = Color(0xFF6E8A72) // Olive Green ()"))
        assertFalse(dedupedTokens.contains("\n*/ evil"))
        assertFalse(dedupedTokens.contains("\n// injected"))
        assertFalse(dedupedTokens.contains("\r"))

        val aseBytes = ExportStudioEngine.toAdobeAseBytes(items)
        assertEquals("ASEF", String(aseBytes.copyOfRange(0, 4), Charsets.US_ASCII))
    }

    @Test
    fun exportStudioEngine_roundTripsJsonAndRejectsAbuse() {
        val oliveHex = "#4B573E"
        val items =
            listOf(
                ExportSwatchItem(
                    name = "Olive Green",
                    hex = oliveHex,
                    argb = 0xFF4B573E.toInt(),
                    ralCode = "RAL 6003",
                    ralName = "Olive Green",
                    deltaE = 0.2,
                    lab = LabColor(35.0, -7.0, 11.0),
                ),
            )
        val json = ExportStudioEngine.toBackupJson(items, boardName = "Kitchen Trim", exportedAtMs = 42_000L)
        val parsed = ExportStudioEngine.parseBackupJson(json)
        assertEquals("Kitchen Trim", parsed.boardName)
        assertEquals(1, parsed.swatches.size)
        assertEquals(oliveHex, parsed.swatches.first().hex)

        var threwSerialization = false
        try {
            ExportStudioEngine.parseBackupJson("{not-valid-json")
        } catch (_: SerializationException) {
            threwSerialization = true
        }
        assertTrue(threwSerialization)

        val unsafe =
            ExportSwatchItem(
                name = "Wall <A&B>",
                hex = "\" onclick=\"evil()",
                argb = 0xFF4B573E.toInt(),
                lab = LabColor(35.0, -7.0, 11.0),
            )
        val escapedSvg = ExportStudioEngine.toSvgBoard("Test <Board>", listOf(unsafe))
        assertTrue(escapedSvg.contains("&lt;A&amp;B&gt;"))
        assertTrue(escapedSvg.contains("#4B573E"))
        assertEquals(false, escapedSvg.contains("onclick="))

        val nestedResult = runCatching { ExportStudioEngine.parseBackupJson("[".repeat(48) + "]".repeat(48)) }
        assertTrue(nestedResult.exceptionOrNull() is SerializationException)

        val giantResult = runCatching {
            ExportStudioEngine.parseBackupJson("[" + List(2_600) { "{}" }.joinToString(",") + "]")
        }
        assertTrue(giantResult.exceptionOrNull() is SerializationException)

        val fit = computeFitImageBounds(400f, 400f, 800, 400)
        assertEquals(0f, fit.left, 0.01f)
        assertEquals(100f, fit.top, 0.01f)
        assertEquals(400f, fit.width, 0.01f)
        assertEquals(200f, fit.height, 0.01f)
    }

    @Test
    fun visionMath_handlesEmptyDimensionsAndNaNCoordinatesSafely() {
        val emptyResult =
            SurfacePaletteEngine.extractFromPixels(
                pixels = intArrayOf(),
                width = 0,
                height = 0,
                tapNormX = Float.NaN,
                tapNormY = Float.POSITIVE_INFINITY,
                calibration = WhiteBalanceCalibration(),
                engineLabel = "Fallback",
            )
        assertEquals("Fallback", emptyResult.engineUsed)

        val tinyYuv = CameraPixelMath.sampleYuvAperture(
            yBytes = byteArrayOf(),
            uBytes = byteArrayOf(),
            vBytes = byteArrayOf(),
            width = 0,
            height = 0,
            yRowStride = 0,
            uvRowStride = 0,
            uvPixelStride = 1,
            normX = Float.NaN,
            normY = Float.NaN,
            aperture = ApertureSize.PX_25,
        )
        assertEquals(ColorScience.argb(128, 128, 128), tinyYuv)
    }

    @Test
    fun backupEngine_enforcesPayloadBoundsAndLocaleSafeSvgFormatting() {
        val prevLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            val svg =
                ExportStudioEngine.toSvgBoard(
                    boardTitle = "Atelier",
                    swatches =
                    listOf(
                        ExportSwatchItem(
                            name = "Sample",
                            hex = "#336699",
                            argb = 0xFF336699.toInt(),
                            ralCode = "RAL 5000",
                            lab = LabColor(42.0, -5.0, -28.0),
                        ),
                    ),
                )
            assertTrue(svg.contains("<svg "))
            assertTrue(svg.contains("0."))

            val oversized = " ".repeat(2 * 1024 * 1024 + 8)
            var thrown = false
            try {
                ExportStudioEngine.parseBackupJson(oversized)
            } catch (_: IllegalArgumentException) {
                thrown = true
            }
            assertTrue(thrown)
        } finally {
            Locale.setDefault(prevLocale)
        }
    }

    private fun buildGlareShadowGrid(
        size: Int,
        sage: Int,
        glare: Int,
        shadow: Int,
    ): IntArray {
        val pixels = IntArray(size * size) { sage }
        val center = size / 2
        for (offset in 0 until 25) {
            val dx = (offset % 5) - 2
            val dy = (offset / 5) - 2
            if (abs(dx) == 2 || abs(dy) == 2) {
                pixels[(center + dy) * size + (center + dx)] = if (dy < 0) glare else shadow
            }
        }
        return pixels
    }
}
