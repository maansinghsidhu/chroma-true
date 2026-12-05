package io.appfactory.chromatruelab.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.appfactory.chromatruelab.R
import io.appfactory.chromatruelab.domain.model.MatchGrade
import io.appfactory.chromatruelab.ui.theme.ChromaTabularMetricStyle

/**
 * Shape-coded perceptual ΔE2000 match badge so color-deficient users never rely on hue alone.
 */
@Composable
fun DeltaEBadge(
    deltaE: Double,
    grade: MatchGrade,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val (containerColor, contentColor) = badgePaletteFor(grade, dark)
    val gradeLabel = stringResource(grade.labelRes)
    val formattedDeltaE = "%.1f".format(deltaE)
    val text = stringResource(R.string.delta_e_badge_format, grade.glyph, gradeLabel, formattedDeltaE)
    val semanticsDesc = stringResource(R.string.cd_delta_e_badge_format, gradeLabel, formattedDeltaE)
    Surface(
        modifier = modifier.semantics { contentDescription = semanticsDesc },
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.55f)),
    ) {
        Text(
            text = text,
            style = ChromaTabularMetricStyle.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun badgePaletteFor(
    grade: MatchGrade,
    dark: Boolean,
): Pair<Color, Color> = when (grade) {
    MatchGrade.EXACT ->
        if (dark) {
            Color(0xFF14532D) to Color(0xFF86EFAC)
        } else {
            Color(0xFFDCFCE7) to Color(0xFF14532D)
        }
    MatchGrade.CLOSE ->
        if (dark) {
            Color(0xFF1E3A8A) to Color(0xFFBFDBFE)
        } else {
            Color(0xFFDBEAFE) to Color(0xFF1E3A8A)
        }
    MatchGrade.SHIFT ->
        if (dark) {
            Color(0xFF78350F) to Color(0xFFFDE68A)
        } else {
            Color(0xFFFEF3C7) to Color(0xFF78350F)
        }
    MatchGrade.DISTANT ->
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
}

/**
 * Shape-prefixed RGB/Lab channel meter with accessible numeric readout.
 */
@Composable
fun ChannelMeterRow(
    symbol: String,
    label: String,
    valueText: String,
    fraction: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$label: $valueText"
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
            },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$symbol $label",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics {},
            )
            Text(
                text = valueText,
                style = ChromaTabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(4.dp),
                ),
        ) {
            Box(
                modifier =
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
fun ProInstrumentBadge(
    isProActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(if (isProActive) R.string.pro_badge_active else R.string.pro_badge_free)
    val bg =
        if (isProActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        }
    val fg =
        if (isProActive) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            text = label,
            style = ChromaTabularMetricStyle.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun SwatchChipSquare(
    argb: Int,
    modifier: Modifier = Modifier,
    sizeDp: Int = 36,
) {
    Box(
        modifier =
        modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(argb))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
    )
}
