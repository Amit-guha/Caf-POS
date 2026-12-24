package com.devstream.cafepos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Colors = lightColorScheme(
    primary = Color(0xFF1F3FBF),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFE6EBFB),
    tertiary = Color(0xFFFFD23F),
    onTertiary = Color(0xFF14161F),
    background = Color(0xFFF3F4F1),
    surface = Color(0xFFF3F4F1),
    onSurface = Color(0xFF14161F),
    error = Color(0xFFA31621),
)

@Composable
fun CafePosTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
