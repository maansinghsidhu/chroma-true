package io.appfactory.chromatruelab.domain.color

import io.appfactory.chromatruelab.domain.model.LabColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Exact CIEDE2000 perceptual color difference (Sharma, Wu, Dalal 2005) with kL = kC = kH = 1.0.
 */
object DeltaE2000 {
    private const val POW_25_7 = 6103515625.0

    fun compute(first: LabColor, second: LabColor): Double {
        val c1 = sqrt(first.a * first.a + first.b * first.b)
        val c2 = sqrt(second.a * second.a + second.b * second.b)
        val cBar = (c1 + c2) / 2.0
        val cBar7 = cBar.pow(7)
        val g = 0.5 * (1.0 - sqrt(cBar7 / (cBar7 + POW_25_7)))

        val a1Prime = (1.0 + g) * first.a
        val a2Prime = (1.0 + g) * second.a
        val c1Prime = sqrt(a1Prime * a1Prime + first.b * first.b)
        val c2Prime = sqrt(a2Prime * a2Prime + second.b * second.b)

        val h1Prime = hueAngleDeg(first.b, a1Prime, c1Prime)
        val h2Prime = hueAngleDeg(second.b, a2Prime, c2Prime)

        val deltaLPrime = second.l - first.l
        val deltaCPrime = c2Prime - c1Prime
        val deltaHPrime = computeDeltaHPrime(c1Prime, c2Prime, h1Prime, h2Prime)
        val deltaBigHPrime = 2.0 * sqrt(c1Prime * c2Prime) * sin(degToRad(deltaHPrime / 2.0))

        val lBarPrime = (first.l + second.l) / 2.0
        val cBarPrime = (c1Prime + c2Prime) / 2.0
        val hBarPrime = computeHBarPrime(c1Prime, c2Prime, h1Prime, h2Prime)

        val t =
            1.0 -
                0.17 * cos(degToRad(hBarPrime - 30.0)) +
                0.24 * cos(degToRad(2.0 * hBarPrime)) +
                0.32 * cos(degToRad(3.0 * hBarPrime + 6.0)) -
                0.20 * cos(degToRad(4.0 * hBarPrime - 63.0))

        val deltaTheta = 30.0 * exp(-((hBarPrime - 275.0) / 25.0).pow(2))
        val cBarPrime7 = cBarPrime.pow(7)
        val rc = 2.0 * sqrt(cBarPrime7 / (cBarPrime7 + POW_25_7))

        val lTerm = (lBarPrime - 50.0).pow(2)
        val sl = 1.0 + (0.015 * lTerm) / sqrt(20.0 + lTerm)
        val sc = 1.0 + 0.045 * cBarPrime
        val sh = 1.0 + 0.015 * cBarPrime * t
        val rt = -sin(degToRad(2.0 * deltaTheta)) * rc

        val lRatio = deltaLPrime / sl
        val cRatio = deltaCPrime / sc
        val hRatio = deltaBigHPrime / sh

        return sqrt(lRatio * lRatio + cRatio * cRatio + hRatio * hRatio + rt * cRatio * hRatio)
    }

    private fun hueAngleDeg(b: Double, aPrime: Double, cPrime: Double): Double {
        if (cPrime < 1e-10) return 0.0
        val deg = Math.toDegrees(atan2(b, aPrime))
        return if (deg >= 0.0) deg else deg + 360.0
    }

    private fun computeDeltaHPrime(
        c1Prime: Double,
        c2Prime: Double,
        h1Prime: Double,
        h2Prime: Double,
    ): Double {
        if (c1Prime * c2Prime < 1e-10) return 0.0
        val diff = h2Prime - h1Prime
        return when {
            abs(diff) <= 180.0 -> diff
            diff > 180.0 -> diff - 360.0
            else -> diff + 360.0
        }
    }

    private fun computeHBarPrime(
        c1Prime: Double,
        c2Prime: Double,
        h1Prime: Double,
        h2Prime: Double,
    ): Double {
        if (c1Prime * c2Prime < 1e-10) return h1Prime + h2Prime
        val sum = h1Prime + h2Prime
        return when {
            abs(h1Prime - h2Prime) <= 180.0 -> sum / 2.0
            sum < 360.0 -> (sum + 360.0) / 2.0
            else -> (sum - 360.0) / 2.0
        }
    }

    private fun degToRad(deg: Double): Double = deg * PI / 180.0
}
