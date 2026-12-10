package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class Atto3SemanticColors(
    val ceruleanContainer: Color,
    val onCeruleanContainer: Color,
    val ceruleanAccent: Color,
    val emeraldContainer: Color,
    val onEmeraldContainer: Color,
    val emeraldAccent: Color,
    val amberContainer: Color,
    val onAmberContainer: Color,
    val amberAccent: Color,
    val roseContainer: Color,
    val onRoseContainer: Color,
    val roseAccent: Color
)

private val LightSemanticColors = Atto3SemanticColors(
    ceruleanContainer = CeruleanContainer,
    onCeruleanContainer = OnCeruleanContainer,
    ceruleanAccent = ElectricCerulean,
    emeraldContainer = EmeraldContainer,
    onEmeraldContainer = OnEmeraldContainer,
    emeraldAccent = EmeraldActive,
    amberContainer = AmberContainer,
    onAmberContainer = OnAmberContainer,
    amberAccent = AmberWarning,
    roseContainer = RoseContainer,
    onRoseContainer = OnRoseContainer,
    roseAccent = RoseError
)

private val DarkSemanticColors = Atto3SemanticColors(
    ceruleanContainer = DarkCeruleanContainer,
    onCeruleanContainer = DarkOnCeruleanContainer,
    ceruleanAccent = SkyGlow,
    emeraldContainer = DarkEmeraldContainer,
    onEmeraldContainer = DarkOnEmeraldContainer,
    emeraldAccent = DarkEmeraldActive,
    amberContainer = DarkAmberContainer,
    onAmberContainer = DarkOnAmberContainer,
    amberAccent = DarkAmberWarning,
    roseContainer = DarkRoseContainer,
    onRoseContainer = DarkOnRoseContainer,
    roseAccent = DarkRoseError
)

private val LocalAtto3SemanticColors = staticCompositionLocalOf { LightSemanticColors }

object Atto3Theme {
    val semanticColors: Atto3SemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAtto3SemanticColors.current
}

private val LightColorScheme = lightColorScheme(
    primary = ElectricCerulean,
    onPrimary = PureWhite,
    primaryContainer = CeruleanContainer,
    onPrimaryContainer = OnCeruleanContainer,
    secondary = SteelTeal,
    onSecondary = PureWhite,
    secondaryContainer = TealContainer,
    onSecondaryContainer = OnTealContainer,
    tertiary = EmeraldActive,
    onTertiary = PureWhite,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = AlabasterMist,
    onBackground = DeepInk,
    surface = PureWhite,
    onSurface = DeepInk,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = SoftSlateSurface,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = SlateBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = RoseError,
    onError = PureWhite,
    errorContainer = RoseContainer,
    onErrorContainer = OnRoseContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = SkyGlow,
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF075985),
    onPrimaryContainer = DarkOnCeruleanContainer,
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = DarkEmeraldActive,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = DarkEmeraldContainer,
    onTertiaryContainer = DarkOnEmeraldContainer,
    background = DarkCockpitBg,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkCockpitSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkCockpitElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = DarkCockpitBg,
    surfaceContainerLow = DarkCockpitSurfaceLow,
    surfaceContainer = DarkCockpitElevated,
    surfaceContainerHigh = Color(0xFF273549),
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DarkRoseError,
    onError = Color(0xFF450A0A),
    errorContainer = DarkRoseContainer,
    onErrorContainer = DarkOnRoseContainer
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Atto3LinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalAtto3SemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
