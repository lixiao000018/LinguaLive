package com.lingualive.core.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lingualive.core.ui.theme.GradientEnd
import com.lingualive.core.ui.theme.GradientStart

@Composable
fun PulseIndicator(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    pulseColor: Color = GradientStart,
    pulseColorEnd: Color = GradientEnd
) {
    val transition = rememberInfiniteTransition(label = "pulse")

    val scale1 by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.6f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale_1"
    )

    val scale2 by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 2.0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale_2"
    )

    val alpha1 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = if (isActive) 0f else 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha_1"
    )

    val alpha2 by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = if (isActive) 0f else 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha_2"
    )

    Box(
        modifier = modifier.size(size * 2.5f),
        contentAlignment = Alignment.Center
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .size(size)
                    .scale(scale2)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                pulseColor.copy(alpha = alpha2),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .size(size)
                    .scale(scale1)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                pulseColorEnd.copy(alpha = alpha1),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .background(
                    Brush.linearGradient(listOf(pulseColor, pulseColorEnd)),
                    CircleShape
                )
        )
    }
}
