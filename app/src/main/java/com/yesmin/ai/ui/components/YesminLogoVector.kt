package com.yesmin.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yesmin.ai.ui.theme.DeepNavyBg
import com.yesmin.ai.ui.theme.ElectricBlue
import com.yesmin.ai.ui.theme.GoldAccent
import com.yesmin.ai.ui.theme.NeonPurple

/**
 * Original AI Yesmin AI geometric A-shaped star emblem drawn natively in Compose Canvas.
 */
@Composable
fun YesminLogoVector(size: Dp = 56.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawRoundRect(
            color = DeepNavyBg,
            cornerRadius = CornerRadius(w * 0.25f, w * 0.25f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(ElectricBlue, NeonPurple)),
            cornerRadius = CornerRadius(w * 0.25f, w * 0.25f),
            style = Stroke(width = w * 0.035f)
        )

        val aPath = Path().apply {
            moveTo(w * 0.26f, h * 0.78f)
            lineTo(w * 0.50f, h * 0.28f)
            lineTo(w * 0.74f, h * 0.78f)
        }
        drawPath(
            path = aPath,
            brush = Brush.linearGradient(listOf(ElectricBlue, NeonPurple)),
            style = Stroke(
                width = w * 0.068f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        drawLine(
            color = GoldAccent,
            start = Offset(w * 0.36f, h * 0.61f),
            end = Offset(w * 0.64f, h * 0.61f),
            strokeWidth = w * 0.048f,
            cap = StrokeCap.Round
        )

        val starPath = Path().apply {
            moveTo(w * 0.50f, h * 0.11f)
            lineTo(w * 0.54f, h * 0.21f)
            lineTo(w * 0.64f, h * 0.25f)
            lineTo(w * 0.54f, h * 0.29f)
            lineTo(w * 0.50f, h * 0.39f)
            lineTo(w * 0.46f, h * 0.29f)
            lineTo(w * 0.36f, h * 0.25f)
            lineTo(w * 0.46f, h * 0.21f)
            close()
        }
        drawPath(path = starPath, color = Color(0xFFFDE047))
    }
}
