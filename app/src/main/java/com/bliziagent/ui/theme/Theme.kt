package com.bliziagent.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Deep = Color(0xFF05121F)
private val Panel = Color(0xFF0C1E30)
private val Cyan = Color(0xFF38E1FF)
private val CyanDim = Color(0xFF1B8FA8)
private val TextMain = Color(0xFFE6F4FA)
private val TextDim = Color(0xFF8FA9BA)

private val Ocean = darkColorScheme(
    primary = Cyan,
    onPrimary = Deep,
    primaryContainer = CyanDim,
    onPrimaryContainer = TextMain,
    secondary = CyanDim,
    background = Deep,
    onBackground = TextMain,
    surface = Panel,
    onSurface = TextMain,
    surfaceVariant = Panel,
    onSurfaceVariant = TextDim,
    error = Color(0xFFFF6B6B)
)

@Composable
fun BliziTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Ocean else Ocean,
        content = content
    )
}
