package com.lingualive.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingualive.core.ui.animation.AnimationSpecs
import com.lingualive.core.ui.theme.GlassBorder
import com.lingualive.core.ui.theme.GlassSurface
import com.lingualive.core.ui.theme.GradientEnd
import com.lingualive.core.ui.theme.GradientStart
import com.lingualive.core.ui.theme.TextPrimary
import kotlinx.coroutines.launch

@Composable
fun LanguageSelector(
    sourceLanguage: String,
    targetLanguage: String,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
    isSwapped: Boolean = false
) {
    val rotation by animateFloatAsState(
        targetValue = if (isSwapped) 180f else 0f,
        animationSpec = tween(300),
        label = "swap_rotation"
    )

    val buttonScale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(GlassSurface, RoundedCornerShape(20.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedContent(
            targetState = sourceLanguage,
            transitionSpec = {
                (slideInVertically { -it } + fadeIn(tween(200)))
                    .togetherWith(slideOutVertically { it } + fadeOut(tween(150)))
            },
            label = "source_lang"
        ) { lang ->
            Text(
                text = lang,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = buttonScale.value
                    scaleY = buttonScale.value
                }
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(listOf(GradientStart, GradientEnd)),
                    CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    scope.launch {
                        buttonScale.animateTo(0.85f, AnimationSpecs.SwapBounce)
                        buttonScale.animateTo(1.05f, AnimationSpecs.SwapBounce)
                        buttonScale.animateTo(1f, AnimationSpecs.SwapBounce)
                    }
                    onSwap()
                }
                .rotate(rotation),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = "Swap languages",
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedContent(
            targetState = targetLanguage,
            transitionSpec = {
                (slideInVertically { -it } + fadeIn(tween(200)))
                    .togetherWith(slideOutVertically { it } + fadeOut(tween(150)))
            },
            label = "target_lang"
        ) { lang ->
            Text(
                text = lang,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
