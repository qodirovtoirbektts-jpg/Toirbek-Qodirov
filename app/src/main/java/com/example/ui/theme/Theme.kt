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
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = GoldSecondary,
    onSecondary = OnGold,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = LagoonTertiary,
    onTertiary = OnLagoon,
    tertiaryContainer = LagoonContainer,
    onTertiaryContainer = OnLagoonContainer,
    background = ParchmentBackground,
    onBackground = OnParchment,
    surface = ParchmentSurface,
    onSurface = OnParchment,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = OnParchmentVariant,
    outline = ParchmentOutline,
    error = RubyError,
    onError = OnRubyError,
    errorContainer = RubyErrorContainer,
    onErrorContainer = OnRubyErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkOnEmerald,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkOnEmeraldContainer,
    secondary = DarkGoldSecondary,
    onSecondary = DarkOnGold,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = DarkOnGoldContainer,
    tertiary = DarkLagoonTertiary,
    onTertiary = DarkOnLagoon,
    tertiaryContainer = DarkLagoonContainer,
    onTertiaryContainer = DarkOnLagoonContainer,
    background = AbyssBackground,
    onBackground = OnAbyss,
    surface = AbyssSurface,
    onSurface = OnAbyss,
    surfaceVariant = AbyssSurfaceVariant,
    onSurfaceVariant = OnAbyssVariant,
    outline = AbyssOutline,
    error = RubyError,
    onError = OnRubyError,
    errorContainer = RubyErrorContainer,
    onErrorContainer = OnRubyErrorContainer
)

val XazinaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun XazinaLabirintiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = XazinaTypography,
        shapes = XazinaShapes,
        content = content
    )
}
