package com.coc.th18ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF080712)
val MidnightSurface = Color(0xFF121024)
val CardElevated = Color(0xFF1A1635)
val CardBorder = Color(0xFF2E265B)
val PurpleGlow = Color(0xFF8B5CF6)
val PurpleSoft = Color(0xFFA78BFA)
val BlueGlow = Color(0xFF38BDF8)
val CyanBright = Color(0xFF22D3EE)
val GoldAccent = Color(0xFFFBBF24)
val GoldBright = Color(0xFFFDE68A)
val EmeraldSuccess = Color(0xFF34D399)
val CrimsonDanger = Color(0xFFF43F5E)
val TextPrimary = Color(0xFFF8FAFC)
val TextMuted = Color(0xFF94A3B8)

private val Th18DarkScheme = darkColorScheme(
    primary = PurpleGlow,
    onPrimary = Color.White,
    secondary = BlueGlow,
    onSecondary = Color(0xFF04101C),
    tertiary = GoldAccent,
    onTertiary = Color(0xFF1B1200),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextMuted,
    error = CrimsonDanger,
    onError = Color.White
)

@Composable
fun Th18Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Th18DarkScheme,
        content = content
    )
}
