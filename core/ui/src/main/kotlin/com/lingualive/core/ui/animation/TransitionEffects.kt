package com.lingualive.core.ui.animation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

object TransitionEffects {

    fun fadeTransition(): ContentTransform =
        fadeIn(tween(AnimationSpecs.CrossfadeDuration)) togetherWith
            fadeOut(tween(AnimationSpecs.CrossfadeDuration))

    fun slideLeftTransition(): ContentTransform =
        (slideInHorizontally(tween(AnimationSpecs.SlideEnterDuration, easing = AnimationSpecs.SlideEnterEasing)) { it } + fadeIn(tween(250)))
            .togetherWith(slideOutHorizontally(tween(AnimationSpecs.SlideExitDuration, easing = AnimationSpecs.SlideExitEasing)) { -it / 3 } + fadeOut(tween(200)))

    fun slideRightTransition(): ContentTransform =
        (slideInHorizontally(tween(AnimationSpecs.SlideEnterDuration, easing = AnimationSpecs.SlideEnterEasing)) { -it } + fadeIn(tween(250)))
            .togetherWith(slideOutHorizontally(tween(AnimationSpecs.SlideExitDuration, easing = AnimationSpecs.SlideExitEasing)) { it / 3 } + fadeOut(tween(200)))

    fun slideUpTransition(): ContentTransform =
        (slideInVertically(tween(AnimationSpecs.SlideEnterDuration, easing = AnimationSpecs.SlideEnterEasing)) { it / 2 } + fadeIn(tween(250)))
            .togetherWith(slideOutVertically(tween(AnimationSpecs.SlideExitDuration)) { -it / 4 } + fadeOut(tween(200)))

    fun slideDownTransition(): ContentTransform =
        (slideInVertically(tween(AnimationSpecs.SlideEnterDuration, easing = AnimationSpecs.SlideEnterEasing)) { -it / 2 } + fadeIn(tween(250)))
            .togetherWith(slideOutVertically(tween(AnimationSpecs.SlideExitDuration)) { it / 4 } + fadeOut(tween(200)))
}
