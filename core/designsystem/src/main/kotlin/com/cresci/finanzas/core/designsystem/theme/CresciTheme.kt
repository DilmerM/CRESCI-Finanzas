package com.cresci.finanzas.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ── Paleta CRESCI ─────────────────────────────────────────────────────────────
private val GreenPrimary      = Color(0xFF2CA547)
private val GreenContainer    = Color(0xFFD4F5DC)
private val OnGreenContainer  = Color(0xFF003811)

private val LightColorScheme = lightColorScheme(
    primary          = GreenPrimary,
    primaryContainer = GreenContainer,
    onPrimaryContainer = OnGreenContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary          = GreenContainer,
    primaryContainer = GreenPrimary,
    onPrimaryContainer = Color.White,
)

@Composable
fun CresciTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content     = content,
    )
}
