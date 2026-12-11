package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = MandiGreen,
    onPrimary = CrispWhite,
    primaryContainer = MintContainer,
    onPrimaryContainer = ForestGreen,
    secondary = FreshLeaf,
    onSecondary = CrispWhite,
    secondaryContainer = SoftMintCard,
    onSecondaryContainer = ForestGreen,
    tertiary = CarrotOrange,
    onTertiary = CrispWhite,
    tertiaryContainer = CarrotOrangeContainer,
    onTertiaryContainer = CarrotOrange,
    background = MintSurface,
    onBackground = DeepInk,
    surface = CrispWhite,
    onSurface = DeepInk,
    surfaceVariant = SoftMintCard,
    onSurfaceVariant = MutedOlive,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
    error = CrimsonError,
    onError = CrispWhite,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = CrimsonError
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = MintContainer,
    secondary = FreshLeaf,
    onSecondary = CrispWhite,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = CarrotOrangeContainer,
    onTertiary = CarrotOrange,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = SubtleBorder,
    outline = DarkSurfaceVariant,
    error = CrimsonErrorContainer,
    onError = CrimsonError
)

val FreshSabjiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FreshSabjiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FreshSabjiShapes,
        content = content
    )
}
