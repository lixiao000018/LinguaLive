package com.lingualive.feature.camera

import android.Manifest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingualive.core.model.Language
import com.lingualive.core.ui.animation.AnimationSpecs
import com.lingualive.core.ui.theme.AccentError
import com.lingualive.core.ui.theme.BackgroundDark2
import com.lingualive.core.ui.theme.GlassBorder
import com.lingualive.core.ui.theme.GlassSurface
import com.lingualive.core.ui.theme.GradientEnd
import com.lingualive.core.ui.theme.GradientStart
import com.lingualive.core.ui.theme.TextPrimary
import com.lingualive.core.ui.theme.TextSecondary
import com.lingualive.core.ui.theme.TextTertiary
import com.lingualive.core.ui.util.rememberPermissionState
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun CameraScreen(
    sourceLanguage: Language,
    targetLanguage: Language,
    modifier: Modifier = Modifier,
    viewModel: CameraViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val captureScale = remember { Animatable(1f) }
    val captureRingAlpha = remember { Animatable(0f) }
    val captureRingScale = remember { Animatable(1f) }

    val cameraPermission = rememberPermissionState(
        permission = Manifest.permission.CAMERA
    )

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (cameraPermission.isGranted) {
                CameraPreview(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp)),
                    onFrame = { data, w, h, rotation ->
                        viewModel.processFrame(data, w, h, rotation)
                    }
                )

                ScanLineAnimation(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BackgroundDark2),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Tap to enable camera",
                            color = TextTertiary,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(GradientStart, RoundedCornerShape(12.dp))
                                .clickable { cameraPermission.requestPermission() }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text("Grant Permission", color = TextPrimary, fontSize = 14.sp)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassSurface, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${sourceLanguage.nativeName} → ${targetLanguage.nativeName}",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(GlassSurface, CircleShape)
                        .clickable { viewModel.toggleFlash() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                        contentDescription = "Flash",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (state.error != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AccentError.copy(alpha = 0.2f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(state.error!!, color = AccentError, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(GlassSurface, CircleShape)
                    .border(1.dp, GlassBorder, CircleShape)
                    .clickable { },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = "Gallery",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .graphicsLayer {
                            scaleX = captureRingScale.value
                            scaleY = captureRingScale.value
                            alpha = captureRingAlpha.value
                        }
                        .border(2.dp, GradientStart.copy(alpha = 0.6f), CircleShape)
                )

                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .graphicsLayer {
                            scaleX = captureScale.value
                            scaleY = captureScale.value
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(GradientStart, GradientEnd)),
                            CircleShape
                        )
                        .border(3.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    scope.launch {
                                        captureScale.animateTo(0.9f, AnimationSpecs.MicPress)
                                    }
                                    tryAwaitRelease()
                                    scope.launch {
                                        captureScale.animateTo(1.05f, AnimationSpecs.SwapBounce)
                                        captureScale.animateTo(1f, AnimationSpecs.SwapBounce)
                                    }
                                    scope.launch {
                                        captureRingAlpha.snapTo(0.5f)
                                        captureRingScale.snapTo(1f)
                                        captureRingAlpha.animateTo(0f, tween(300))
                                    }
                                    scope.launch {
                                        captureRingScale.animateTo(1.4f, tween(300))
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.width(48.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ScanLineAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scan")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(AnimationSpecs.ScanLineDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_progress"
    )

    Canvas(modifier = modifier) {
        val y = size.height * progress
        val lineWidth = size.width * 0.8f
        val startX = (size.width - lineWidth) / 2f

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    GradientStart.copy(alpha = 0.6f),
                    GradientEnd.copy(alpha = 0.6f),
                    Color.Transparent
                ),
                startX = startX,
                endX = startX + lineWidth
            ),
            start = Offset(startX, y),
            end = Offset(startX + lineWidth, y),
            strokeWidth = 2.dp.toPx()
        )
    }
}
