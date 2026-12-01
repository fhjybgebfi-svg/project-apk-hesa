package com.xhsa.forever.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(
    primary = Color(0xFFB388FF),
    onPrimary = Color.Black,
    secondary = Color(0xFF80D8FF),
    background = Color(0xFF0B0B10),
    surface = Color(0xFF141420),
    onSurface = Color(0xFFEDEDF2),
)

private val Light = lightColorScheme(
    primary = Color(0xFF6C3EFF),
    secondary = Color(0xFF0088CC),
    background = Color(0xFFF7F7FB),
    surface = Color(0xFFFFFFFF),
)

@Composable
fun XhsaTheme(content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme()) Dark else Light
    MaterialTheme(colorScheme = scheme, content = content)
}