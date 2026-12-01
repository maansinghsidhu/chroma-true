package io.appfactory.chromatruelab.domain.vision

import io.appfactory.chromatruelab.domain.color.ColorScience
import io.appfactory.chromatruelab.domain.model.ApertureSize
import kotlin.math.roundToInt

/**
 * Zero-allocation YUV_420_888 center-aperture color sampler and 4-band resistor strip sampler.
 */
object CameraPixelMath {
    fun yuvToArgb(
        y: Int,
        u: Int,
        v: Int,
    ): Int {
        val yf = y.coerceIn(0, 255)
        val uf = u.coerceIn(0, 255) - 128
        val vf = v.coerceIn(0, 255) - 128
        val r = (yf + 1.402 * vf).roundToInt().coerceIn(0, 255)
        val g = (yf - 0.344136 * uf - 0.714136 * vf).roundToInt().coerceIn(0, 255)
        val b = (yf + 1.772 * uf).roundToInt().coerceIn(0, 255)
        return ColorScience.argb(r, g, b)
    }

    @Suppress("LongParameterList")
    fun sampleYuvAperture(
        yBytes: ByteArray,
        uBytes: ByteArray,
        vBytes: ByteArray,
        width: Int,
        height: Int,
        yRowStride: Int,
        uvRowStride: Int,
        uvPixelStride: Int,
        normX: Float,
        normY: Float,
        aperture: ApertureSize,
    ): Int {
        if (width <= 0 || height <= 0 || yBytes.isEmpty()) return ColorScience.argb(128, 128, 128)
        val safeX = if (normX.isFinite()) normX.coerceIn(0f, 1f) else 0.5f
        val safeY = if (normY.isFinite()) normY.coerceIn(0f, 1f) else 0.5f
        val cx = (safeX * (width - 1)).roundToInt()
        val cy = (safeY * (height - 1)).roundToInt()
        val side = aperture.gridPx.coerceAtLeast(1)
        val half = side / 2
        val startX = (cx - half).coerceIn(0, width - 1)
        val endX = (startX + side - 1).coerceIn(0, width - 1)
        val startY = (cy - half).coerceIn(0, height - 1)
        val endY = (startY + side - 1).coerceIn(0, height - 1)

        var sumLinR = 0.0
        var sumLinG = 0.0
        var sumLinB = 0.0
        var count = 0

        for (py in startY..endY) {
            val yRowOffset = py * yRowStride
            val uvRowOffset = (py / 2) * uvRowStride
            for (px in startX..endX) {
                val yIdx = yRowOffset + px
                val uvIdx = uvRowOffset + (px / 2) * uvPixelStride
                if (yIdx in yBytes.indices && uvIdx in uBytes.indices && uvIdx in vBytes.indices) {
                    val pixel =
                        yuvToArgb(
                            y = yBytes[yIdx].toInt() and 0xFF,
                            u = uBytes[uvIdx].toInt() and 0xFF,
                            v = vBytes[uvIdx].toInt() and 0xFF,
                        )
                    sumLinR += ColorScience.srgbChannelToLinear(ColorScience.red(pixel))
                    sumLinG += ColorScience.srgbChannelToLinear(ColorScience.green(pixel))
                    sumLinB += ColorScience.srgbChannelToLinear(ColorScience.blue(pixel))
                    count++
                }
            }
        }
        return if (count == 0) {
            ColorScience.argb(128, 128, 128)
        } else {
            ColorScience.argb(
                ColorScience.linearToSrgbChannel(sumLinR / count),
                ColorScience.linearToSrgbChannel(sumLinG / count),
                ColorScience.linearToSrgbChannel(sumLinB / count),
            )
        }
    }

    fun mapDisplayNormToSensor(
        nx: Float,
        ny: Float,
        rotationDegrees: Int,
    ): Pair<Float, Float> {
        val safeX = if (nx.isFinite()) nx.coerceIn(0f, 1f) else 0.5f
        val safeY = if (ny.isFinite()) ny.coerceIn(0f, 1f) else 0.5f
        return when (((rotationDegrees % 360) + 360) % 360) {
            90 -> safeY to (1f - safeX)
            180 -> (1f - safeX) to (1f - safeY)
            270 -> (1f - safeY) to safeX
            else -> safeX to safeY
        }
    }

    fun compensateFillCenterCrop(
        normPoint: Pair<Float, Float>,
        viewSize: Pair<Int, Int>,
        imageSize: Pair<Int, Int>,
        rotationDegrees: Int,
    ): Pair<Float, Float> {
        val (nx, ny) = normPoint
        val (viewWidth, viewHeight) = viewSize
        val (imageWidth, imageHeight) = imageSize
        val safeX = if (nx.isFinite()) nx.coerceIn(0f, 1f) else 0.5f
        val safeY = if (ny.isFinite()) ny.coerceIn(0f, 1f) else 0.5f
        val hasValidView = viewWidth > 0 && viewHeight > 0
        val hasValidImage = imageWidth > 0 && imageHeight > 0
        if (!hasValidView || !hasValidImage) {
            return safeX to safeY
        }
        val rot = ((rotationDegrees % 360) + 360) % 360
        val rotW = if (rot == 90 || rot == 270) imageHeight.toFloat() else imageWidth.toFloat()
        val rotH = if (rot == 90 || rot == 270) imageWidth.toFloat() else imageHeight.toFloat()
        val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
        val rotAspect = rotW / rotH
        val adjustedX =
            if (viewAspect < rotAspect) {
                (0.5f + (safeX - 0.5f) * (viewAspect / rotAspect)).coerceIn(0f, 1f)
            } else {
                safeX
            }
        val adjustedY =
            if (viewAspect > rotAspect) {
                (0.5f + (safeY - 0.5f) * (rotAspect / viewAspect)).coerceIn(0f, 1f)
            } else {
                safeY
            }
        return adjustedX to adjustedY
    }

    @Suppress("LongParameterList")
    fun sampleResistorStripYuv(
        yBytes: ByteArray,
        uBytes: ByteArray,
        vBytes: ByteArray,
        width: Int,
        height: Int,
        yRowStride: Int,
        uvRowStride: Int,
        uvPixelStride: Int,
        rotationDegrees: Int,
        viewWidth: Int = 0,
        viewHeight: Int = 0,
    ): List<Int> {
        val offsets = listOf(0.41f, 0.46f, 0.51f, 0.58f)
        return offsets.map { frac ->
            val (cropX, cropY) =
                compensateFillCenterCrop(
                    normPoint = frac to 0.5f,
                    viewSize = viewWidth to viewHeight,
                    imageSize = width to height,
                    rotationDegrees = rotationDegrees,
                )
            val (nx, ny) = mapDisplayNormToSensor(cropX, cropY, rotationDegrees)
            sampleYuvAperture(
                yBytes = yBytes,
                uBytes = uBytes,
                vBytes = vBytes,
                width = width,
                height = height,
                yRowStride = yRowStride,
                uvRowStride = uvRowStride,
                uvPixelStride = uvPixelStride,
                normX = nx,
                normY = ny,
                aperture = ApertureSize.PX_9,
            )
        }
    }
}
