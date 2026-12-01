package io.appfactory.chromatruelab.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

@Composable
fun ChromaTrueTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> ChromaDarkColorScheme
            else -> ChromaLightColorScheme
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChromaTypography,
        shapes = ChromaShapes,
        content = content,
    )
}

/**
 * Locks background and surface neutrals to calibrated 18% grey (dark) or D65 daylight paper (light)
 * inside the live optical Studio even when opt-in Material You dynamic color is active.
 */
@Composable
fun ChromaNeutralStudioScope(content: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val neutral = if (dark) ChromaDarkColorScheme else ChromaLightColorScheme
    val current = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme =
        current.copy(
            background = neutral.background,
            onBackground = neutral.onBackground,
            surface = neutral.surface,
            onSurface = neutral.onSurface,
            surfaceVariant = neutral.surfaceVariant,
            onSurfaceVariant = neutral.onSurfaceVariant,
            surfaceContainerLowest = neutral.surfaceContainerLowest,
            surfaceContainerLow = neutral.surfaceContainerLow,
            surfaceContainer = neutral.surfaceContainer,
            surfaceContainerHigh = neutral.surfaceContainerHigh,
            surfaceContainerHighest = neutral.surfaceContainerHighest,
            outline = neutral.outline,
            outlineVariant = neutral.outlineVariant,
        ),
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}
