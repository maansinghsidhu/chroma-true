package io.appfactory.chromatruelab.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Optical Precision Instrument & High-Contrast Accessibility Studio Tokens
// Neutral D65 daylight proofing paper (Light) & 18% middle-grey darkroom (Dark)
// so surrounding UI chrome never introduces simultaneous-contrast color bias.

val DaylightPaper = Color(0xFFF7F7F5)
val DaylightStage = Color(0xFFEFEFED)
val DaylightCard = Color(0xFFFFFFFF)
val DaylightControl = Color(0xFFE4E4E0)
val DaylightInk = Color(0xFF161618)
val DaylightSecondaryInk = Color(0xFF4D4D52)
val DaylightOutline = Color(0xFFC6C6C1)
val DaylightOutlineVariant = Color(0xFFDDDDD8)

val DarkroomOuter = Color(0xFF141416)
val DarkroomMiddleGrey18 = Color(0xFF1E1E20)
val DarkroomCard = Color(0xFF242427)
val DarkroomControl = Color(0xFF2E2E32)
val DarkroomInk = Color(0xFFF4F4F2)
val DarkroomSecondaryInk = Color(0xFFC2C2C8)
val DarkroomOutline = Color(0xFF434349)
val DarkroomOutlineVariant = Color(0xFF333338)

val CalibratedBlueLight = Color(0xFF0F62FE)
val CalibratedBlueContainerLight = Color(0xFFD8E6FF)
val OnCalibratedBlueContainerLight = Color(0xFF001A4D)

val CalibratedBlueDark = Color(0xFF78A9FF)
val OnCalibratedBlueDark = Color(0xFF001D4A)
val CalibratedBlueContainerDark = Color(0xFF003B99)
val OnCalibratedBlueContainerDark = Color(0xFFD8E6FF)

val SlateControlLight = Color(0xFF475569)
val SlateContainerLight = Color(0xFFE2E8F0)
val SlateControlDark = Color(0xFFB8C0CC)
val SlateContainerDark = Color(0xFF333942)

val AmberPrecisionLight = Color(0xFFB45309)
val AmberContainerLight = Color(0xFFFEF3C7)
val AmberPrecisionDark = Color(0xFFFBBF24)
val OnAmberPrecisionDark = Color(0xFF3B2100)
val AmberContainerDark = Color(0xFF5C3A00)

val AlertRedLight = Color(0xFFB91C1C)
val AlertRedContainerLight = Color(0xFFFEE2E2)
val AlertRedDark = Color(0xFFF87171)
val AlertRedContainerDark = Color(0xFF681414)

val ExactGreenLight = Color(0xFF15803D)
val ExactGreenDark = Color(0xFF4ADE80)

val ChromaLightColorScheme =
    lightColorScheme(
        primary = CalibratedBlueLight,
        onPrimary = Color.White,
        primaryContainer = CalibratedBlueContainerLight,
        onPrimaryContainer = OnCalibratedBlueContainerLight,
        secondary = SlateControlLight,
        onSecondary = Color.White,
        secondaryContainer = SlateContainerLight,
        onSecondaryContainer = DaylightInk,
        tertiary = AmberPrecisionLight,
        onTertiary = Color.White,
        tertiaryContainer = AmberContainerLight,
        onTertiaryContainer = Color(0xFF3A1D00),
        error = AlertRedLight,
        onError = Color.White,
        errorContainer = AlertRedContainerLight,
        onErrorContainer = Color(0xFF450A0A),
        background = DaylightPaper,
        onBackground = DaylightInk,
        surface = DaylightStage,
        onSurface = DaylightInk,
        surfaceVariant = DaylightControl,
        onSurfaceVariant = DaylightSecondaryInk,
        surfaceContainerLowest = DaylightCard,
        surfaceContainerLow = DaylightCard,
        surfaceContainer = DaylightStage,
        surfaceContainerHigh = DaylightControl,
        surfaceContainerHighest = Color(0xFFD9D9D4),
        outline = DaylightOutline,
        outlineVariant = DaylightOutlineVariant,
    )

val ChromaDarkColorScheme =
    darkColorScheme(
        primary = CalibratedBlueDark,
        onPrimary = OnCalibratedBlueDark,
        primaryContainer = CalibratedBlueContainerDark,
        onPrimaryContainer = OnCalibratedBlueContainerDark,
        secondary = SlateControlDark,
        onSecondary = Color(0xFF1A1D22),
        secondaryContainer = SlateContainerDark,
        onSecondaryContainer = DarkroomInk,
        tertiary = AmberPrecisionDark,
        onTertiary = OnAmberPrecisionDark,
        tertiaryContainer = AmberContainerDark,
        onTertiaryContainer = Color(0xFFFDE68A),
        error = AlertRedDark,
        onError = Color(0xFF450A0A),
        errorContainer = AlertRedContainerDark,
        onErrorContainer = Color(0xFFFEE2E2),
        background = DarkroomOuter,
        onBackground = DarkroomInk,
        surface = DarkroomMiddleGrey18,
        onSurface = DarkroomInk,
        surfaceVariant = DarkroomControl,
        onSurfaceVariant = DarkroomSecondaryInk,
        surfaceContainerLowest = DarkroomOuter,
        surfaceContainerLow = DarkroomCard,
        surfaceContainer = DarkroomMiddleGrey18,
        surfaceContainerHigh = DarkroomControl,
        surfaceContainerHighest = Color(0xFF3A3A40),
        outline = DarkroomOutline,
        outlineVariant = DarkroomOutlineVariant,
    )
