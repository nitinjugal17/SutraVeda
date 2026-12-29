package com.nitinjugal.sutraveda.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SutraDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = MidnightObsidian,
    primaryContainer = GoldContainer,
    onPrimaryContainer = SoftChampagne,
    secondary = CelestialTeal,
    onSecondary = MidnightObsidian,
    secondaryContainer = DeepTealContainer,
    onSecondaryContainer = Color(0xFFB4F3EE),
    tertiary = TerracottaLotus,
    onTertiary = MidnightObsidian,
    tertiaryContainer = LotusContainer,
    onTertiaryContainer = Color(0xFFFFD6CA),
    background = MidnightObsidian,
    onBackground = WarmIvory,
    surface = DeepIndigoSurface,
    onSurface = WarmIvory,
    surfaceVariant = SlateNavyVariant,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = MidnightObsidian,
    surfaceContainerLow = Color(0xFF10172A),
    surfaceContainer = DeepIndigoSurface,
    surfaceContainerHigh = SlateNavyVariant,
    surfaceContainerHighest = ElevatedCosmicCard,
    outline = HairlineIndigo,
    outlineVariant = Color(0xFF222D4E),
    error = ErrorCrimson,
    onError = Color(0xFF3E0A08),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val SutraLightColorScheme = lightColorScheme(
    primary = TempleBrassLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6E6C0),
    onPrimaryContainer = Color(0xFF2D1E00),
    secondary = TealDeepLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFF0EE),
    onSecondaryContainer = Color(0xFF00201E),
    tertiary = LotusDeepLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFCDFD7),
    onTertiaryContainer = Color(0xFF3A0A00),
    background = ParchmentCanvas,
    onBackground = InkMidnight,
    surface = ParchmentSurface,
    onSurface = InkMidnight,
    surfaceVariant = ParchmentElevated,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFC7BCA6),
    outlineVariant = Color(0xFFDDD4C1)
)

val SutraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SutraVedaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SutraDarkColorScheme else SutraLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = SutraShapes,
        content = content
    )
}
