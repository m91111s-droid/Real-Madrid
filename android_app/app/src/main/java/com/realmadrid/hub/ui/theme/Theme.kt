package com.realmadrid.hub.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val RoyalNavy = Color(0xFF0A1128)
val CardNavy = Color(0xFF131C38)
val SurfaceNavy = Color(0xFF1B264B)
val RoyalGold = Color(0xFFFEBE10)
val RoyalBlue = Color(0xFF00529F)
val LiveRed = Color(0xFFE63946)
val WinGreen = Color(0xFF2EC4B6)
val TextPrimary = Color(0xFFF8F9FA)
val TextSecondary = Color(0xFFA0AEC0)

private val MadridDarkScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = RoyalNavy,
    secondary = RoyalBlue,
    background = RoyalNavy,
    surface = CardNavy,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = LiveRed
)

@Composable
fun MadridHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MadridDarkScheme,
        content = content
    )
}
