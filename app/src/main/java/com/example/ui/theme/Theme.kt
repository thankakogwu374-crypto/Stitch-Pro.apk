package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val goldAccent: Color,
    val goldAccentContainer: Color
)

private val LightSemanticColors = SemanticColors(
    success = StatusEmerald,
    onSuccess = Color.White,
    successContainer = StatusEmeraldContainer,
    warning = StatusAmber,
    onWarning = Color.White,
    warningContainer = StatusAmberContainer,
    info = StatusInfo,
    infoContainer = StatusInfoContainer,
    goldAccent = MutedGold,
    goldAccentContainer = SoftGoldTint
)

private val DarkSemanticColors = SemanticColors(
    success = StatusEmeraldDark,
    onSuccess = MidnightCharcoal,
    successContainer = StatusEmeraldContainerDark,
    warning = StatusAmberDark,
    onWarning = MidnightCharcoal,
    warningContainer = StatusAmberContainerDark,
    info = StatusInfoDark,
    infoContainer = StatusInfoContainerDark,
    goldAccent = BrightChampagne,
    goldAccentContainer = DarkGoldContainer
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = CharcoalBlack,
    onPrimary = AtelierCream,
    primaryContainer = ChampagneGold,
    onPrimaryContainer = DeepGoldText,
    secondary = MutedGold,
    onSecondary = Color.White,
    secondaryContainer = SoftGoldTint,
    onSecondaryContainer = Color(0xFF332409),
    tertiary = EspressoBronze,
    onTertiary = Color.White,
    tertiaryContainer = BronzeTint,
    onTertiaryContainer = DeepBronzeText,
    background = AtelierCream,
    onBackground = CharcoalBlack,
    surface = LinenWhite,
    onSurface = CharcoalBlack,
    surfaceVariant = SoftCashmere,
    onSurfaceVariant = EspressoSlate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamSurfaceLow,
    surfaceContainer = CreamSurfaceMid,
    surfaceContainerHigh = CreamSurfaceHigh,
    surfaceContainerHighest = SoftCashmere,
    outline = WarmOutline,
    outlineVariant = SubtleOutline,
    error = StatusCrimson,
    onError = Color.White,
    errorContainer = StatusCrimsonContainer,
    onErrorContainer = Color(0xFF5C1414)
)

private val DarkColorScheme = darkColorScheme(
    primary = BrightChampagne,
    onPrimary = CharcoalBlack,
    primaryContainer = DarkGoldContainer,
    onPrimaryContainer = Color(0xFFF5E6C4),
    secondary = Color(0xFFE2D6C2),
    onSecondary = CharcoalBlack,
    secondaryContainer = Color(0xFF332E27),
    onSecondaryContainer = SoftCashmere,
    tertiary = DarkBronze,
    onTertiary = Color(0xFF24170F),
    tertiaryContainer = Color(0xFF3A291F),
    onTertiaryContainer = Color(0xFFF4E5DC),
    background = MidnightCharcoal,
    onBackground = WarmIvoryText,
    surface = DarkAtelierSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = Color(0xFF2A2622),
    onSurfaceVariant = MutedIvorySubtext,
    surfaceContainerLowest = Color(0xFF11100F),
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceMid,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF342F2B),
    outline = DarkOutline,
    outlineVariant = DarkSubtleOutline,
    error = StatusCrimsonDark,
    onError = Color(0xFF3E0B0B),
    errorContainer = StatusCrimsonContainerDark,
    onErrorContainer = Color(0xFFFADADA)
)

object StitchProTheme {
    val semanticColors: SemanticColors
        @Composable get() = LocalSemanticColors.current
}

@Composable
fun StitchProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StitchProTypography,
            shapes = StitchProShapes,
            content = content
        )
    }
}
