package com.gakgol.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val scheme = darkColorScheme(
    primary = Color(0xFFFF6B3D),
    onPrimary = Color(0xFF0F1115),
    background = Color(0xFF0F1115),
    onBackground = Color(0xFFE9EBF0),
    surface = Color(0xFF1A1E26),
    onSurface = Color(0xFFE9EBF0),
    surfaceVariant = Color(0xFF222732),
    onSurfaceVariant = Color(0xFF8B92A0),
)

fun levelColor(level: Int): Color = when (level) {
    1 -> Color(0xFFFF6B3D)
    2 -> Color(0xFFF2953C)
    3 -> Color(0xFFD9B24A)
    4 -> Color(0xFF5FA9A0)
    else -> Color(0xFF4A8FB8)
}

@Composable
fun GakgolTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
