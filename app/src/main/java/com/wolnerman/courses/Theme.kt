package com.wolnerman.courses

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFF1B5E20)
val GreenLight = Color(0xFFE8F5E9)
val Orange = Color(0xFFEF6C00)
val Paper = Color(0xFFF7F4EE)
val CheapBg = Color(0xFFC8E6C9)

private val colors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    secondary = Orange,
    onSecondary = Color.White,
    background = Paper,
    surface = Color.White,
    onBackground = Color(0xFF1A1A1A),
    onSurface = Color(0xFF1A1A1A),
    error = Color(0xFFC62828),
)

@Composable
fun CoursesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
