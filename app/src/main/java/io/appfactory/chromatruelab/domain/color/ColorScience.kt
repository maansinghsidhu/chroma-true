package io.appfactory.chromatruelab.domain.color

import io.appfactory.chromatruelab.domain.model.LabColor
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure-Kotlin sRGB, Linear RGB, CIE XYZ (D65), and CIE L*a*b* conversions.
 */
object ColorScience {
    private const val D65_X = 0.95047
    private const val D65_Y = 1.00000
    private const val D65_Z = 1.08883
    private const val LAB_EPSILON = 216.0 / 24389.0
    private const val LAB_KAPPA = 24389.0 / 27.0

    fun argb(
        r: Int,
        g: Int,
        b: Int,
        a: Int = 255,
    ): Int = ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    fun red(argb: Int): Int = (argb ushr 16) and 0xFF

    fun green(argb: Int): Int = (argb ushr 8) and 0xFF

    fun blue(argb: Int): Int = argb and 0xFF

    fun formatHex(argb: Int): String = "#%02X%02X%02X".format(red(argb), green(argb), blue(argb))

    fun srgbChannelToLinear(channel255: Int): Double {
        val c = channel255.coerceIn(0, 255) / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    fun linearToSrgbChannel(linear: Double): Int {
        val c = linear.coerceIn(0.0, 1.0)
        val srgb = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055
        return (srgb * 255.0).roundToInt().coerceIn(0, 255)
    }

    fun argbToXyz(argb: Int): DoubleArray {
        val r = srgbChannelToLinear(red(argb))
        val g = srgbChannelToLinear(green(argb))
        val b = srgbChannelToLinear(blue(argb))
        val x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b
        val y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        val z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b
        return doubleArrayOf(x, y, z)
    }

    fun argbToLab(argb: Int): LabColor {
        val xyz = argbToXyz(argb)
        val fx = labF(xyz[0] / D65_X)
        val fy = labF(xyz[1] / D65_Y)
        val fz = labF(xyz[2] / D65_Z)
        return LabColor(
            l = 116.0 * fy - 16.0,
            a = 500.0 * (fx - fy),
            b = 200.0 * (fy - fz),
        )
    }

    private fun labF(t: Double): Double = if (t > LAB_EPSILON) cbrt(t) else (LAB_KAPPA * t + 16.0) / 116.0
}
