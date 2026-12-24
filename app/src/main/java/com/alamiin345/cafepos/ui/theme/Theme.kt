package com.alamiin345.cafepos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Colors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = GreenTint,
    onPrimaryContainer = Green,
    secondaryContainer = GreenSelected,
    onSecondaryContainer = Green,
    background = Background,
    onBackground = Ink,
    surface = Background,
    onSurface = Ink,
    surfaceVariant = Line,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Line,
    outline = Outline,
    outlineVariant = Line,
    error = Red,
    errorContainer = RedTint,
    onErrorContainer = Red,
)

@Composable
fun CafePosTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Typography) {
        ProvideTextStyle(Typography.bodyMedium, content)
    }
}
