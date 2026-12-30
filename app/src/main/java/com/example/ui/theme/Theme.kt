package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldLight,
    onPrimary = OnEmeraldLight,
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = OnEmeraldDarkContainer,
    secondary = AmberSoft,
    onSecondary = OnAmberSoft,
    secondaryContainer = AmberDarkContainer,
    onSecondaryContainer = OnAmberDarkContainer,
    tertiary = SandSoft,
    onTertiary = OnSandSoft,
    tertiaryContainer = SandDarkContainer,
    onTertiaryContainer = OnSandDarkContainer,
    background = SlateForestBackground,
    onBackground = DarkOnSurface,
    surface = SlateForestSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = SlateForestSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = SlateForestBackground,
    surfaceContainerLow = SlateForestSurfaceContainerLow,
    surfaceContainer = SlateForestSurface,
    surfaceContainerHigh = SlateForestSurfaceContainerHigh,
    surfaceContainerHighest = SlateForestSurfaceVariant,
    outline = SlateForestOutline,
    outlineVariant = SlateForestOutlineVariant,
    error = ErrorCrimsonLight,
    onError = Color(0xFF4A0E0A),
    errorContainer = Color(0xFF6B1E18),
    onErrorContainer = ErrorCrimsonBg
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = SandTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SandContainer,
    onTertiaryContainer = OnSandContainer,
    background = IvoryBackground,
    onBackground = InkCharcoal,
    surface = IvorySurface,
    onSurface = InkCharcoal,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = IvorySurfaceContainerLow,
    surfaceContainer = IvorySurface,
    surfaceContainerHigh = IvorySurfaceContainerHigh,
    surfaceContainerHighest = IvorySurfaceVariant,
    outline = IvoryOutline,
    outlineVariant = IvoryOutlineVariant,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorCrimsonBg,
    onErrorContainer = Color(0xFF4A0F0A)
)

val BoutiqShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BoutiqTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = BoutiqShapes,
        content = content
    )
}
