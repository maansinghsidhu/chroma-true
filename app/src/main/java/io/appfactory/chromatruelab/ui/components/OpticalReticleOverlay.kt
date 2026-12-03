package io.appfactory.chromatruelab.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.domain.model.ApertureSize
import io.appfactory.chromatruelab.domain.model.ResistorBandColor
import io.appfactory.chromatruelab.domain.model.ReticleMode
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Canvas optical reticle overlay:
 * - Standard Loupe: dual-ring split comparison (left = calibrated live sample, right = nearest catalog match)
 * - Surface AI: movable target reticle at normalized tap point
 * - Resistor & Wire: 4-band alignment strip matching CameraPixelMath sample coordinates
 */
@Composable
fun OpticalReticleOverlay(
    mode: ReticleMode,
    aperture: ApertureSize,
    sampledArgb: Int,
    matchedArgb: Int,
    tapNormX: Float,
    tapNormY: Float,
    resistorBands: List<ResistorBandColor>,
    modifier: Modifier = Modifier,
    resistorSpanLeftNorm: Float = 0.33f,
    resistorSpanWidthNorm: Float = 0.34f,
    resistorCenterYNorm: Float = 0.5f,
    resistorBandFracs: List<Float> = listOf(0.41f, 0.46f, 0.51f, 0.58f),
) {
    val liveColor by animateColorAsState(
        targetValue = Color(sampledArgb),
        animationSpec = tween(durationMillis = 120),
        label = "reticle_live_color",
    )
    val matchColor by animateColorAsState(
        targetValue = Color(matchedArgb),
        animationSpec = tween(durationMillis = 120),
        label = "reticle_match_color",
    )

    val surfaceRingColor = MaterialTheme.colorScheme.primary
    val modeLabel = stringResource(mode.labelRes)
    val reticleDesc =
        stringResource(
            R.string.cd_optical_reticle,
            modeLabel,
            (tapNormX * 100).toInt(),
            (tapNormY * 100).toInt(),
        )
    Canvas(modifier = modifier.fillMaxSize().semantics { contentDescription = reticleDesc }) {
        val safeX = if (tapNormX.isFinite()) tapNormX.coerceIn(0.08f, 0.92f) else 0.5f
        val safeY = if (tapNormY.isFinite()) tapNormY.coerceIn(0.08f, 0.92f) else 0.5f
        val cx = size.width * safeX
        val cy = size.height * safeY
        when (mode) {
            ReticleMode.LOUPE -> drawLoupeReticle(cx, cy, aperture, liveColor, matchColor)
            ReticleMode.SURFACE -> drawSurfaceReticle(cx, cy, liveColor, surfaceRingColor)
            ReticleMode.RESISTOR ->
                drawResistorReticle(
                    resistorBands = resistorBands,
                    spanLeftNorm = resistorSpanLeftNorm,
                    spanWidthNorm = resistorSpanWidthNorm,
                    centerYNorm = resistorCenterYNorm,
                    bandFracs = resistorBandFracs,
                )
        }
    }
}

private fun DrawScope.drawLoupeReticle(
    cx: Float,
    cy: Float,
    aperture: ApertureSize,
    liveColor: Color,
    matchColor: Color,
) {
    val outerR = 46.dp.toPx()
    val ringWidth = 10.dp.toPx()
    val arcTopLeft = Offset(cx - outerR, cy - outerR)
    val arcSize = Size(outerR * 2f, outerR * 2f)

    drawCircle(
        color = Color.Black.copy(alpha = 0.55f),
        radius = outerR + ringWidth * 0.65f,
        center = Offset(cx, cy),
        style = Stroke(width = 3.dp.toPx()),
    )
    drawArc(
        color = liveColor,
        startAngle = 90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = ringWidth, cap = StrokeCap.Butt),
    )
    drawArc(
        color = matchColor,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(width = ringWidth, cap = StrokeCap.Butt),
    )
    for (deg in 0 until 360 step 45) {
        val rad = Math.toRadians(deg.toDouble())
        val rIn = outerR + ringWidth * 0.55f
        val rOut = rIn + 6.dp.toPx()
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(cx + (rIn * cos(rad)).toFloat(), cy + (rIn * sin(rad)).toFloat()),
            end = Offset(cx + (rOut * cos(rad)).toFloat(), cy + (rOut * sin(rad)).toFloat()),
            strokeWidth = 1.5.dp.toPx(),
        )
    }
    val aperturePx =
        when (aperture) {
            ApertureSize.PX_1 -> 4.dp.toPx()
            ApertureSize.PX_9 -> 9.dp.toPx()
            ApertureSize.PX_25 -> 14.dp.toPx()
            ApertureSize.PX_64 -> 20.dp.toPx()
        }
    drawCircle(
        color = Color.Black.copy(alpha = 0.8f),
        radius = aperturePx + 1.5.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 2.dp.toPx()),
    )
    drawCircle(
        color = Color.White,
        radius = aperturePx,
        center = Offset(cx, cy),
        style = Stroke(width = 1.5.dp.toPx()),
    )
}

private fun DrawScope.drawSurfaceReticle(
    cx: Float,
    cy: Float,
    liveColor: Color,
    ringColor: Color,
) {
    val r = 24.dp.toPx()
    drawCircle(
        color = Color.Black.copy(alpha = 0.6f),
        radius = r + 2.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 3.dp.toPx()),
    )
    drawCircle(
        color = ringColor,
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = 2.dp.toPx()),
    )
    drawCircle(color = liveColor, radius = 7.dp.toPx(), center = Offset(cx, cy))
}

private fun DrawScope.drawResistorReticle(
    resistorBands: List<ResistorBandColor>,
    spanLeftNorm: Float,
    spanWidthNorm: Float,
    centerYNorm: Float,
    bandFracs: List<Float>,
) {
    val stripW = size.width * spanWidthNorm
    val stripH = 54.dp.toPx()
    val left = size.width * spanLeftNorm
    val centerY = size.height * centerYNorm
    val top = centerY - stripH / 2f
    drawRect(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(left - 6.dp.toPx(), top - 6.dp.toPx()),
        size = Size(stripW + 12.dp.toPx(), stripH + 12.dp.toPx()),
        style = Stroke(width = 2.dp.toPx()),
    )
    drawRect(
        color = Color.White.copy(alpha = 0.9f),
        topLeft = Offset(left, top),
        size = Size(stripW, stripH),
        style = Stroke(width = 1.5.dp.toPx()),
    )
    bandFracs.forEachIndexed { idx, frac ->
        val bx = size.width * frac
        drawLine(
            color = Color.White.copy(alpha = 0.85f),
            start = Offset(bx, top),
            end = Offset(bx, top + stripH),
            strokeWidth = 1.5.dp.toPx(),
        )
        val bandColor = resistorBands.getOrNull(idx)?.let { Color(it.argb) } ?: Color.Gray
        drawCircle(color = Color.Black, radius = 8.dp.toPx(), center = Offset(bx, top - 14.dp.toPx()))
        drawCircle(color = bandColor, radius = 6.5.dp.toPx(), center = Offset(bx, top - 14.dp.toPx()))
        drawCircle(
            color = Color.White,
            radius = 3.dp.toPx(),
            center = Offset(bx, centerY),
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}
