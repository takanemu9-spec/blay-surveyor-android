package com.blay.surveyor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BlayColors = darkColorScheme(
    primary = Color(0xFFB7F34A),
    onPrimary = Color(0xFF18220D),
    primaryContainer = Color(0xFF34451C),
    onPrimaryContainer = Color(0xFFE4FFB2),
    secondary = Color(0xFF9BCB42),
    background = Color(0xFF0D1518),
    onBackground = Color(0xFFEAF2E7),
    surface = Color(0xFF172329),
    onSurface = Color(0xFFEAF2E7),
    surfaceVariant = Color(0xFF1D2B32),
    onSurfaceVariant = Color(0xFFCAD6CF),
    outline = Color(0xFF52636A)
)

@Composable
fun BlaySurveyorTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlayColors,
        content = content
    )
}
