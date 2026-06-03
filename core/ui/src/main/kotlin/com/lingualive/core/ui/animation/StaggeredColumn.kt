package com.lingualive.core.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay

@Composable
fun StaggeredColumn(
    itemCount: Int,
    modifier: Modifier = Modifier,
    staggerDelay: Long = AnimationSpecs.StaggerDelayMs,
    content: @Composable ColumnScope.(itemAlphaProvider: (Int) -> Float, itemOffsetProvider: (Int) -> Float) -> Unit
) {
    val alphas = remember(itemCount) {
        List(itemCount) { Animatable(0f) }
    }
    val offsets = remember(itemCount) {
        List(itemCount) { Animatable(20f) }
    }

    LaunchedEffect(itemCount) {
        alphas.forEachIndexed { index, anim ->
            delay(staggerDelay * index)
            anim.animateTo(1f, tween(300))
        }
    }
    LaunchedEffect(itemCount) {
        offsets.forEachIndexed { index, anim ->
            delay(staggerDelay * index)
            anim.animateTo(0f, tween(300))
        }
    }

    Column(modifier) {
        content(
            { index -> alphas.getOrNull(index)?.value ?: 1f },
            { index -> offsets.getOrNull(index)?.value ?: 0f }
        )
    }
}

fun Modifier.staggeredItem(alpha: Float, offsetY: Float): Modifier =
    this.graphicsLayer {
        this.alpha = alpha
        translationY = offsetY
    }
