package com.gradproject.routery.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BrandTeal = Color(0xFF00796B)
val BrandTealLight = Color(0xFF26A69A)
val BrandSlate = Color(0xFF0F172A)
val BrandSurfaceDark = Color(0xFF1E293B)
val StatusGreen = Color(0xFF10B981)
val StatusAmber = Color(0xFFF59E0B)
val StatusRed = Color(0xFFEF4444)

private val LightColors = lightColorScheme(
    primary = BrandTeal,
    onPrimary = Color.White,
    secondary = BrandTealLight,
    background = Color(0xFFF4F7F9),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    error = StatusRed
)

private val DarkColors = darkColorScheme(
    primary = BrandTealLight,
    onPrimary = BrandSlate,
    secondary = BrandTeal,
    background = BrandSlate,
    surface = BrandSurfaceDark,
    onSurface = Color(0xFFF8FAFC),
    error = StatusRed
)

@Composable
fun RouteryTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
