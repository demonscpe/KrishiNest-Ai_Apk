package com.krishinest_ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightScheme = lightColorScheme(
    primary = Emerald800,
    onPrimary = Surface,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald900,
    secondary = Emerald600,
    onSecondary = Surface,
    background = Canvas,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Emerald50,
    onSurfaceVariant = InkSoft,
    outline = Outline,
    error = ErrorRed,
)

@Composable
fun KrishiNest_AiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightScheme,
        typography = AppTypography,
        content = content,
    )
}
