package com.toolhub.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF00FF9C),
    primaryContainer = Color(0xFF065F46),
    secondary = Color(0xFF36C5FF),
    secondaryContainer = Color(0xFF1E3A8A),
    tertiary = Color(0xFF00E5FF),
    tertiaryContainer = Color(0xFF0E7490),
    surface = Color(0xFF0C1320),
    surfaceVariant = Color(0xFF162235),
    background = Color(0xFF04070C),
    error = Color(0xFFEF4444),
    onPrimary = Color(0xFF03140C),
    onPrimaryContainer = Color(0xFFCFFAFF),
    onSecondary = Color(0xFF0A0E17),
    onSecondaryContainer = Color(0xFFE9D5FF),
    onTertiary = Color(0xFF0A0E17),
    onTertiaryContainer = Color(0xFFCFFAFF),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF94A3B8),
    onBackground = Color(0xFFF8FAFC),
    onError = Color(0xFFF8FAFC),
    outline = Color(0xFF1E293B),
    outlineVariant = Color(0xFF334155),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFF8FAFC),
    inverseOnSurface = Color(0xFF0A0E17),
    inversePrimary = Color(0xFF006E8C)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF006E8C),
    primaryContainer = Color(0xFFCFFAFF),
    secondary = Color(0xFF6B21A8),
    secondaryContainer = Color(0xFFE9D5FF),
    tertiary = Color(0xFF0E7490),
    tertiaryContainer = Color(0xFFCFFAFF),
    surface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFFE2E8F0),
    background = Color(0xFFFFFFFF),
    error = Color(0xFFEF4444),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF002033),
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFF21005D),
    onTertiary = Color(0xFFFFFFFF),
    onTertiaryContainer = Color(0xFF002033),
    onSurface = Color(0xFF0A0E17),
    onSurfaceVariant = Color(0xFF475569),
    onBackground = Color(0xFF0A0E17),
    onError = Color(0xFFFFFFFF),
    outline = Color(0xFF7C8A9B),
    outlineVariant = Color(0xFFCBD5E1),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF0A0E17),
    inverseOnSurface = Color(0xFFF8FAFC),
    inversePrimary = Color(0xFF00D4FF)
)

@Composable
fun ToolHubTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        shapes = Shapes(),
        content = content
    )
}
