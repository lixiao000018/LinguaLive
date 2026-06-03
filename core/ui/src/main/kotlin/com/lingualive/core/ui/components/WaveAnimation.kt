package com.lingualive.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.lingualive.core.ui.theme.GradientEnd
import com.lingualive.core.ui.theme.GradientStart
import kotlin.math.sin

@Composable
fun WaveAnimation(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 40,
    activeColor: Color = GradientStart,
    activeColorEnd: Color = GradientEnd,
    inactiveColor: Color = Color.White.copy(alpha = 0.2f)
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
    ) {
        val barWidth = size.width / (barCount * 2f)
        val centerY = size.height / 2f
        val maxAmplitude = size.height * 0.4f

        for (i in 0 until barCount) {
            val x = (i * 2f + 1f) * barWidth
            val normalizedPos = i.toFloat() / barCount

            val amplitude = if (isActive) {
                val wave = sin(phase + normalizedPos * 4f * Math.PI.toFloat())
                maxAmplitude * (0.3f + 0.7f * ((wave + 1f) / 2f))
            } else {
                maxAmplitude * 0.1f
            }

            val color = if (isActive) {
                lerp(activeColor, activeColorEnd, normalizedPos)
            } else {
                inactiveColor
            }

            drawLine(
                color = color,
                start = Offset(x, centerY - amplitude / 2),
                end = Offset(x, centerY + amplitude / 2),
                strokeWidth = barWidth * 0.6f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun lerp(start: Color, end: Color, fraction: Float): Color {
    return Color(
        red = start.red + (end.red - start.red) * fraction,
        green = start.green + (end.green - start.green) * fraction,
        blue = start.blue + (end.blue - start.blue) * fraction,
        alpha = start.alpha + (end.alpha - start.alpha) * fraction
    )
}
