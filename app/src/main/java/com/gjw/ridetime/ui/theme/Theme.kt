package com.gjw.ridetime.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Gold = Color(0xFFF5C842)
private val ink = Color(0xFF202124)
private val cream = Color(0xFFFFFBF2)
private val light = lightColorScheme(
    primary = Color(0xFF705600), onPrimary = Color.White,
    background = cream, onBackground = ink, surface = cream, onSurface = ink,
    primaryContainer = Gold, onPrimaryContainer = ink
)
private val dark = darkColorScheme(
    primary = Gold, onPrimary = ink, surface = ink, onSurface = cream,
    background = ink, onBackground = cream, primaryContainer = Gold, onPrimaryContainer = ink
)

@Composable
fun RideTheme(isDark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isDark) dark else light, content = content)
}
