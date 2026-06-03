package com.lingualive.feature.voice

import android.Manifest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingualive.core.model.Language
import com.lingualive.core.ui.animation.AnimationSpecs
import com.lingualive.core.ui.components.WaveAnimation
import com.lingualive.core.ui.theme.AccentError
import com.lingualive.core.ui.theme.TextPrimary
import com.lingualive.core.ui.theme.TextSecondary
import com.lingualive.core.ui.theme.TextTertiary
import com.lingualive.core.ui.util.rememberPermissionState
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val PanelSurface = Color(0xFFF7F8FC)
private val PanelMuted = Color(0xFFE6E9EF)
private val PanelDivider = Color(0xFFE0E4EC)
private val PanelText = Color(0xFF111827)
private val PanelSecondary = Color(0xFF647083)
private val PanelPlaceholder = Color(0xFF9AA4B2)
private val TranslateBlue = Color(0xFF2563EB)
private val StopRed = Color(0xFFE5484D)
private val QuietSurface = Color(0x1AFFFFFF)

@Composable
fun VoiceScreen(
    sourceLanguage: Language,
    targetLanguage: Language,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VoiceViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val micScale = remember { Animatable(1f) }

    LaunchedEffect(sourceLanguage, targetLanguage) {
        viewModel.setLanguages(sourceLanguage, targetLanguage)
    }

    val audioRecordManager = remember {
        AudioRecordManager { samples -> viewModel.onAudioData(samples) }
    }

    DisposableEffect(Unit) {
        onDispose { audioRecordManager.stop() }
    }

    val micPermission = rememberPermissionState(
        permission = Manifest.permission.RECORD_AUDIO,
        onDenied = { viewModel.cancelRecording("Microphone permission denied") }
    )

    fun toggleRecording() {
        if (state.isRecording) {
            audioRecordManager.stop()
            viewModel.stopRecording()
            scope.launch {
                micScale.animateTo(1.05f, AnimationSpecs.SwapBounce)
                micScale.animateTo(1f, AnimationSpecs.SwapBounce)
            }
            return
        }

        scope.launch {
            micScale.animateTo(AnimationSpecs.MicPressTarget, AnimationSpecs.MicPress)
        }

        if (micPermission.isGranted) {
            val started = viewModel.startRecording()
            if (started && !audioRecordManager.start(scope)) {
                viewModel.cancelRecording("Microphone is not available")
            }
        } else {
            micPermission.requestPermission()
        }

        scope.launch {
            micScale.animateTo(1f, AnimationSpecs.SwapBounce)
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LanguagePairBar(
            sourceLanguage = state.sourceLanguage.nativeName,
            targetLanguage = state.targetLanguage.nativeName,
            onSwap = onSwap,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        TranslationPanel(
            state = state,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )

        VoiceControls(
            state = state,
            micScale = micScale.value,
            onToggleRecording = ::toggleRecording,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LanguagePairBar(
    sourceLanguage: String,
    targetLanguage: String,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(QuietSurface, RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(24.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LanguageName(
            text = sourceLanguage,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(TranslateBlue, CircleShape)
                .pointerInput(Unit) { detectTapGestures(onTap = { onSwap() }) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = "Swap languages",
                tint = TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
        LanguageName(
            text = targetLanguage,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LanguageName(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = TextPrimary,
        fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        letterSpacing = 0.sp,
        modifier = modifier
    )
}

@Composable
private fun TranslationPanel(
    state: VoiceTranslationState,
    modifier: Modifier = Modifier
) {
    val sourceScroll = rememberScrollState()
    val targetScroll = rememberScrollState()
    val translationText = state.translationDisplayText()

    LaunchedEffect(state.recognizedText) {
        sourceScroll.animateScrollTo(sourceScroll.maxValue)
    }

    LaunchedEffect(translationText) {
        targetScroll.animateScrollTo(targetScroll.maxValue)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(PanelSurface, RoundedCornerShape(28.dp))
    ) {
        TranslationSection(
            label = "Original",
            language = state.sourceLanguage.nativeName,
            text = state.recognizedText,
            placeholder = if (state.isRecording) "Listening..." else "Tap the mic and speak",
            active = state.isRecording,
            primary = false,
            scrollState = sourceScroll,
            modifier = Modifier
                .weight(0.92f)
                .fillMaxWidth()
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(PanelDivider)
        )

        TranslationSection(
            label = "Translation",
            language = state.targetLanguage.nativeName,
            text = translationText,
            placeholder = when {
                state.isLiveTranslating || state.isProcessing -> "Translating..."
                state.isRecording -> "Translation appears here"
                else -> "Translation"
            },
            active = state.isLiveTranslating || state.isProcessing,
            primary = true,
            scrollState = targetScroll,
            modifier = Modifier
                .weight(1.08f)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun TranslationSection(
    label: String,
    language: String,
    text: String,
    placeholder: String,
    active: Boolean,
    primary: Boolean,
    scrollState: androidx.compose.foundation.ScrollState,
    modifier: Modifier = Modifier
) {
    val markerAlpha by animateFloatAsState(
        targetValue = if (active) 1f else 0.4f,
        animationSpec = tween(220),
        label = "marker_alpha"
    )
    val content = text.ifBlank { placeholder }
    val isPlaceholder = text.isBlank()

    Column(
        modifier = modifier.padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) TranslateBlue.copy(alpha = markerAlpha)
                            else PanelPlaceholder.copy(alpha = markerAlpha),
                            CircleShape
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    color = PanelSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp
                )
            }

            Text(
                text = language,
                color = if (primary) TranslateBlue else PanelSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp
            )
        }

        Spacer(modifier = Modifier.height(if (primary) 16.dp else 12.dp))

        Text(
            text = content,
            color = if (isPlaceholder) PanelPlaceholder else PanelText,
            fontSize = if (primary) 27.sp else 19.sp,
            lineHeight = if (primary) 36.sp else 27.sp,
            fontWeight = if (primary && !isPlaceholder) FontWeight.SemiBold else FontWeight.Normal,
            letterSpacing = 0.sp,
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(scrollState)
        )
    }
}

@Composable
private fun VoiceControls(
    state: VoiceTranslationState,
    micScale: Float,
    onToggleRecording: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(top = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = state.isRecording,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120))
        ) {
            WaveAnimation(
                isActive = true,
                barCount = 32,
                activeColor = TranslateBlue,
                activeColorEnd = Color(0xFF38BDF8),
                inactiveColor = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .height(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        RecordButton(
            recording = state.isRecording,
            scale = micScale,
            onClick = onToggleRecording
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = state.controlLabel(),
            color = if (state.error == null) TextSecondary else AccentError,
            fontSize = 14.sp,
            fontWeight = if (state.isRecording || state.isLiveTranslating) FontWeight.Medium else FontWeight.Normal,
            textAlign = TextAlign.Center,
            letterSpacing = 0.sp,
            modifier = Modifier.heightIn(min = 20.dp)
        )
    }
}

@Composable
private fun RecordButton(
    recording: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(84.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (recording) StopRed else TranslateBlue, CircleShape)
            .border(5.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .pointerInput(recording) {
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (recording) Icons.Default.Stop else Icons.Default.Mic,
            contentDescription = if (recording) "Stop recording" else "Start recording",
            tint = TextPrimary,
            modifier = Modifier.size(36.dp)
        )
    }
}

private fun VoiceTranslationState.translationDisplayText(): String {
    return when {
        translatedText.isNotBlank() && partialTranslation.isNotBlank() ->
            "$translatedText\n$partialTranslation"
        translatedText.isNotBlank() -> translatedText
        else -> partialTranslation
    }
}

private fun VoiceTranslationState.controlLabel(): String {
    error?.let { return it }
    return when {
        isRecording && isLiveTranslating -> "Listening and translating"
        isRecording -> "Listening"
        isLiveTranslating || isProcessing -> "Translating"
        translatedText.isNotBlank() || partialTranslation.isNotBlank() -> "Tap to translate again"
        else -> "Tap the mic to speak"
    }
}
