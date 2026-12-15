package com.geminibaton.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF4B6EDC),
    onPrimary = Color.White,
    secondary = Color(0xFF6D78A6),
    background = Color(0xFFF8F9FC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F3FA),
    outline = Color(0xFFD7DDEA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FB0FF),
    onPrimary = Color(0xFF14275C),
    background = Color(0xFF111318),
    surface = Color(0xFF191C22),
    surfaceVariant = Color(0xFF242832),
    outline = Color(0xFF3A3F4B),
)

@Composable
fun BatonTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
