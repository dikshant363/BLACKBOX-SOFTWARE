package com.blackbox.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BbBackground = Color(0xFF0C0D0E)
val BbSurface = Color(0xFF16181B)
val BbSurfaceVariant = Color(0xFF1F2227)
val BbInk = Color(0xFFF1F3F5)
val BbMuted = Color(0xFF9AA1AB)
val BbSafe = Color(0xFF4ADE80)
val BbWarn = Color(0xFFFBBF24)
val BbDanger = Color(0xFFF87171)

private val BlackboxColorScheme = darkColorScheme(
    primary = BbInk,
    onPrimary = Color(0xFF0F1113),
    background = BbBackground,
    onBackground = BbInk,
    surface = BbSurface,
    onSurface = BbInk,
    surfaceVariant = BbSurfaceVariant,
    onSurfaceVariant = BbMuted,
    error = BbDanger,
)

@Composable
fun BlackboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlackboxColorScheme,
        content = content,
    )
}
