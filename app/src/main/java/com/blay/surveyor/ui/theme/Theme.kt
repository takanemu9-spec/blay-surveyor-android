package com.blay.surveyor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BlayColors = darkColorScheme(
    primary = Color(0xFFB7F34A),
    onPrimary = Color(0xFF1A2410),
    background = Color(0xFF101820),
    surface = Color(0xFF1B2833),
    secondary = Color(0xFF8FA7B7)
)

@Composable
fun BlaySurveyorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = BlayColors, content = content)
}
