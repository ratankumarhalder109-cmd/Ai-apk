package com.yesmin.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DeepNavyBg = Color(0xFF050917)
val DeepNavySurface = Color(0xFF0A1124)
val ElectricBlue = Color(0xFF38BDF8)
val NeonPurple = Color(0xFFA855F7)
val GoldAccent = Color(0xFFF59E0B)
val CrimsonAlert = Color(0xFFEF4444)

private val YesminColorScheme = darkColorScheme(
    primary = ElectricBlue,
    secondary = NeonPurple,
    tertiary = GoldAccent,
    background = DeepNavyBg,
    surface = DeepNavySurface,
    onPrimary = DeepNavyBg,
    onBackground = Color(0xFFE2E8F0),
    onSurface = Color(0xFFE2E8F0),
    error = CrimsonAlert
)

@Composable
fun YesminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = YesminColorScheme,
        content = content
    )
}
