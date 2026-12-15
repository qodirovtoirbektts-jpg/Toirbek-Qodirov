package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GameColorScheme = darkColorScheme(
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
    background = GameAbyssDeep,
    onBackground = OnGameText,
    surface = GameAbyssSurface,
    onSurface = OnGameText,
    surfaceVariant = GameSurfaceVariant,
    onSurfaceVariant = OnGameMuted,
    outline = GameBorderSubtle,
    error = RubyError,
    onError = OnRubyError,
    errorContainer = RubyErrorContainer,
    onErrorContainer = OnRubyErrorContainer
)

val XazinaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun XazinaLabirintiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GameColorScheme,
        typography = XazinaTypography,
        shapes = XazinaShapes,
        content = content
    )
}
