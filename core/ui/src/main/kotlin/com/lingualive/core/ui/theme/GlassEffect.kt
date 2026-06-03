package com.lingualive.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassEffect {
    val DefaultBlur = 20.dp
    val DefaultCornerRadius = 24.dp
    val DefaultBorderWidth = 1.dp
}

fun Modifier.glassBackground(
    cornerRadius: Dp = GlassEffect.DefaultCornerRadius,
    blurRadius: Dp = GlassEffect.DefaultBlur,
    surfaceColor: Color = GlassSurface,
    borderColor: Color = GlassBorder
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .blur(blurRadius)
    .background(surfaceColor, RoundedCornerShape(cornerRadius))
    .border(GlassEffect.DefaultBorderWidth, borderColor, RoundedCornerShape(cornerRadius))

fun Modifier.glassSurface(
    cornerRadius: Dp = GlassEffect.DefaultCornerRadius,
    surfaceColor: Color = GlassSurface,
    borderColor: Color = GlassBorder
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(surfaceColor, RoundedCornerShape(cornerRadius))
    .border(GlassEffect.DefaultBorderWidth, borderColor, RoundedCornerShape(cornerRadius))

@Composable
fun appGradientBackground(): Brush = Brush.verticalGradient(
    colors = listOf(BackgroundDark1, BackgroundDark2, BackgroundDark3)
)

@Composable
fun primaryGradient(): Brush = Brush.linearGradient(
    colors = listOf(GradientStart, GradientEnd),
    start = Offset(0f, 0f),
    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

@Composable
fun primaryHorizontalGradient(): Brush = Brush.horizontalGradient(
    colors = listOf(GradientStart, GradientEnd)
)
