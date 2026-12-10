package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DrlCyberDarkColorScheme = darkColorScheme(
    primary = DrlElectricCyan,
    onPrimary = Color(0xFF04141C),
    primaryContainer = Color(0xFF072B3A),
    onPrimaryContainer = DrlElectricCyan,
    secondary = DrlVirtualIndigo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E1B4B),
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = DrlStatusOnline,
    onTertiary = Color(0xFF032218),
    background = DrlObsidianCanvas,
    onBackground = DrlTextPrimary,
    surface = DrlSurfaceCard,
    onSurface = DrlTextPrimary,
    surfaceVariant = DrlSurfaceElevated,
    onSurfaceVariant = DrlTextSecondary,
    outline = DrlBorderSubtle,
    outlineVariant = DrlBorderGlow,
    error = DrlStatusDanger,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DrlCyberDarkColorScheme,
        typography = Typography,
        content = content
    )
}
