package com.dannylr.presupuesto.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    secondary = Color(0xFF4ADE80),
    background = Color(0xFF0F1419),
    surface = Color(0xFF1A2129),
    surfaceVariant = Color(0xFF212A34),
    onBackground = Color(0xFFEEF2F5),
    onSurface = Color(0xFFEEF2F5),
    error = Color(0xFFF87171)
)

@Composable
fun PresupuestoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
