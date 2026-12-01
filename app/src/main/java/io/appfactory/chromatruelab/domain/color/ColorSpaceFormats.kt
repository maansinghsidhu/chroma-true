package io.appfactory.chromatruelab.domain.color

import io.appfactory.chromatruelab.domain.model.CmykColor
import io.appfactory.chromatruelab.domain.model.HslColor
import io.appfactory.chromatruelab.domain.model.OklchColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * OKLCH, HSL, and CMYK color-space conversions.
 */
object ColorSpaceFormats {
    fun argbToOklch(argb: Int): OklchColor {
        val r = ColorScience.srgbChannelToLinear(ColorScience.red(argb))
        val g = ColorScience.srgbChannelToLinear(ColorScience.green(argb))
        val b = ColorScience.srgbChannelToLinear(ColorScience.blue(argb))
        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        val okL = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
        val okA = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
        val okB = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        val chroma = sqrt(okA * okA + okB * okB)
        var hueDeg = Math.toDegrees(atan2(okB, okA))
        if (hueDeg < 0.0) hueDeg += 360.0
        if (chroma < 1e-4) hueDeg = 0.0
        return OklchColor(l = okL.coerceIn(0.0, 1.0), c = chroma, h = hueDeg)
    }

    fun oklchToArgb(oklch: OklchColor): Int {
        val hRad = oklch.h * PI / 180.0
        val okA = oklch.c * cos(hRad)
        val okB = oklch.c * sin(hRad)
        val l = (oklch.l + 0.3963377774 * okA + 0.2158037573 * okB).pow(3)
        val m = (oklch.l - 0.1055613458 * okA - 0.0638541728 * okB).pow(3)
        val s = (oklch.l - 0.0894841775 * okA - 1.2914855480 * okB).pow(3)
        val linR = +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s
        val linG = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s
        val linB = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
        return ColorScience.argb(
            ColorScience.linearToSrgbChannel(linR),
            ColorScience.linearToSrgbChannel(linG),
            ColorScience.linearToSrgbChannel(linB),
        )
    }

    fun argbToHsl(argb: Int): HslColor {
        val r = ColorScience.red(argb) / 255.0
        val g = ColorScience.green(argb) / 255.0
        val b = ColorScience.blue(argb) / 255.0
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        val l = (maxC + minC) / 2.0
        val s = if (delta < 1e-6) 0.0 else delta / (1.0 - kotlin.math.abs(2.0 * l - 1.0))
        val h =
            when {
                delta < 1e-6 -> 0.0
                maxC == r -> 60.0 * (((g - b) / delta) % 6.0)
                maxC == g -> 60.0 * (((b - r) / delta) + 2.0)
                else -> 60.0 * (((r - g) / delta) + 4.0)
            }
        val normalizedHue = ((h % 360.0) + 360.0) % 360.0
        return HslColor(
            h = normalizedHue.roundToInt() % 360,
            s = (s * 100.0).roundToInt().coerceIn(0, 100),
            l = (l * 100.0).roundToInt().coerceIn(0, 100),
        )
    }

    fun argbToCmyk(argb: Int): CmykColor {
        val r = ColorScience.red(argb) / 255.0
        val g = ColorScience.green(argb) / 255.0
        val b = ColorScience.blue(argb) / 255.0
        val k = 1.0 - max(r, max(g, b))
        if (k >= 0.999) return CmykColor(0, 0, 0, 100)
        val inv = 1.0 - k
        return CmykColor(
            c = (((1.0 - r - k) / inv) * 100.0).roundToInt().coerceIn(0, 100),
            m = (((1.0 - g - k) / inv) * 100.0).roundToInt().coerceIn(0, 100),
            y = (((1.0 - b - k) / inv) * 100.0).roundToInt().coerceIn(0, 100),
            k = (k * 100.0).roundToInt().coerceIn(0, 100),
        )
    }
}
