package com.worldtv.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** TV jaisa dark theme. */
private val TvColors = darkColorScheme(
    primary = Color(0xFFFF5252),
    onPrimary = Color.White,
    secondary = Color(0xFFFFB74D),
    background = Color(0xFF0E0F13),
    surface = Color(0xFF15171C),
    surfaceVariant = Color(0xFF22252D),
    onBackground = Color(0xFFECECEC),
    onSurface = Color(0xFFECECEC),
    onSurfaceVariant = Color(0xFFA9ADB8),
    secondaryContainer = Color(0xFF3A1F22),
    onSecondaryContainer = Color(0xFFFFDAD6)
)

@Composable
fun WorldTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TvColors, content = content)
}
