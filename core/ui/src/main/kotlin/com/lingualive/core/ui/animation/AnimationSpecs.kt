package com.lingualive.core.ui.animation

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp

object AnimationSpecs {
    val PressScale = spring<Float>(dampingRatio = 0.6f, stiffness = 400f)
    val PressScaleTarget = 0.97f

    val TabIndicator = spring<Dp>(dampingRatio = 0.75f, stiffness = 350f)

    val SwapBounce = spring<Float>(dampingRatio = 0.4f, stiffness = 300f)

    val MicPress = spring<Float>(dampingRatio = 0.5f, stiffness = 600f)
    val MicPressTarget = 0.85f

    val SectionExpand = spring<Float>(dampingRatio = 0.8f, stiffness = 300f)

    const val CrossfadeDuration = 250
    const val SlideEnterDuration = 350
    const val SlideExitDuration = 300
    const val ShimmerDuration = 1200
    const val ScanLineDuration = 2000
    const val StaggerDelayMs = 50L

    val SlideEnterEasing = FastOutSlowInEasing
    val SlideExitEasing = FastOutLinearInEasing

    fun <T> listItemPlacement() = spring<T>(
        dampingRatio = 0.8f,
        stiffness = Spring.StiffnessMediumLow
    )
}
