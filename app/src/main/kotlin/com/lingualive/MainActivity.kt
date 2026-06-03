package com.lingualive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingualive.core.model.Language
import com.lingualive.core.model.TranslationMode
import com.lingualive.core.ui.animation.AnimationSpecs
import com.lingualive.core.ui.components.LanguageSelector
import com.lingualive.core.ui.theme.BackgroundDark1
import com.lingualive.core.ui.theme.BackgroundDark2
import com.lingualive.core.ui.theme.BackgroundDark3
import com.lingualive.core.ui.theme.GlassBorder
import com.lingualive.core.ui.theme.GlassSurface
import com.lingualive.core.ui.theme.GradientEnd
import com.lingualive.core.ui.theme.GradientStart
import com.lingualive.core.ui.theme.LinguaLiveTheme
import com.lingualive.core.ui.theme.TextPrimary
import com.lingualive.core.ui.theme.TextSecondary
import com.lingualive.feature.camera.CameraScreen
import com.lingualive.feature.history.HistoryScreen
import com.lingualive.feature.settings.SettingsScreen
import com.lingualive.feature.text.TextScreen
import com.lingualive.feature.voice.VoiceScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LinguaLiveTheme {
                MainScreen()
            }
        }
    }
}

sealed class AppScreen {
    data object Home : AppScreen()
    data object History : AppScreen()
    data object Settings : AppScreen()
}

@Composable
private fun MainScreen() {
    var currentMode by remember { mutableStateOf(TranslationMode.TEXT) }
    var sourceLanguage by remember { mutableStateOf(Language.Chinese) }
    var targetLanguage by remember { mutableStateOf(Language.English) }
    var isSwapped by remember { mutableStateOf(false) }
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(BackgroundDark1, BackgroundDark2, BackgroundDark3)
                )
            )
    ) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                when {
                    targetState is AppScreen.Home -> {
                        (slideInHorizontally(tween(AnimationSpecs.SlideEnterDuration)) { -it / 3 } + fadeIn(tween(250)))
                            .togetherWith(slideOutHorizontally(tween(AnimationSpecs.SlideExitDuration)) { it } + fadeOut(tween(200)))
                    }
                    else -> {
                        (slideInHorizontally(tween(AnimationSpecs.SlideEnterDuration)) { it } + fadeIn(tween(250)))
                            .togetherWith(slideOutHorizontally(tween(AnimationSpecs.SlideExitDuration)) { -it / 3 } + fadeOut(tween(200)))
                    }
                }
            },
            label = "screen_nav"
        ) { screen ->
            when (screen) {
                AppScreen.Home -> HomeContent(
                    currentMode = currentMode,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage,
                    isSwapped = isSwapped,
                    onModeSelected = { currentMode = it },
                    onSwap = {
                        val temp = sourceLanguage
                        sourceLanguage = targetLanguage
                        targetLanguage = temp
                        isSwapped = !isSwapped
                    },
                    onHistoryClick = { currentScreen = AppScreen.History },
                    onSettingsClick = { currentScreen = AppScreen.Settings }
                )
                AppScreen.History -> HistoryScreen(
                    onBack = { currentScreen = AppScreen.Home }
                )
                AppScreen.Settings -> SettingsScreen(
                    onBack = { currentScreen = AppScreen.Home }
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    currentMode: TranslationMode,
    sourceLanguage: Language,
    targetLanguage: Language,
    isSwapped: Boolean,
    onModeSelected: (TranslationMode) -> Unit,
    onSwap: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        TopBar(
            onHistoryClick = onHistoryClick,
            onSettingsClick = onSettingsClick
        )

        if (currentMode == TranslationMode.VOICE) {
            Spacer(modifier = Modifier.height(10.dp))
        } else {
            Spacer(modifier = Modifier.height(16.dp))

            LanguageSelector(
                sourceLanguage = sourceLanguage.nativeName,
                targetLanguage = targetLanguage.nativeName,
                onSwap = onSwap,
                isSwapped = isSwapped,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        val previousMode = remember { mutableIntStateOf(currentMode.ordinal) }
        val goingForward = currentMode.ordinal >= previousMode.intValue

        AnimatedContent(
            targetState = currentMode,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            transitionSpec = {
                if (goingForward) {
                    (slideInHorizontally(tween(AnimationSpecs.SlideEnterDuration, easing = AnimationSpecs.SlideEnterEasing)) { it / 2 } + fadeIn(tween(250)))
                        .togetherWith(slideOutHorizontally(tween(AnimationSpecs.SlideExitDuration, easing = AnimationSpecs.SlideExitEasing)) { -it / 2 } + fadeOut(tween(200)))
                } else {
                    (slideInHorizontally(tween(AnimationSpecs.SlideEnterDuration, easing = AnimationSpecs.SlideEnterEasing)) { -it / 2 } + fadeIn(tween(250)))
                        .togetherWith(slideOutHorizontally(tween(AnimationSpecs.SlideExitDuration, easing = AnimationSpecs.SlideExitEasing)) { it / 2 } + fadeOut(tween(200)))
                }
            },
            label = "mode_content"
        ) { mode ->
            previousMode.intValue = mode.ordinal
            when (mode) {
                TranslationMode.VOICE -> VoiceScreen(
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage,
                    onSwap = onSwap
                )
                TranslationMode.TEXT -> TextScreen(
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage
                )
                TranslationMode.CAMERA -> CameraScreen(
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage
                )
            }
        }

        BottomTabBar(
            currentMode = currentMode,
            onModeSelected = onModeSelected
        )
    }
}

@Composable
private fun TopBar(
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "LinguaLive",
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onHistoryClick) {
                Icon(
                    Icons.Default.History,
                    contentDescription = "History",
                    tint = TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(onClick = onSettingsClick) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomTabBar(
    currentMode: TranslationMode,
    onModeSelected: (TranslationMode) -> Unit
) {
    val tabs = listOf(
        Triple(Icons.Default.Translate, "Text", TranslationMode.TEXT),
        Triple(Icons.Default.Mic, "Voice", TranslationMode.VOICE),
        Triple(Icons.Default.CameraAlt, "Camera", TranslationMode.CAMERA)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 34.dp, vertical = 14.dp)
            .height(74.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(Color(0xD91B2130), RoundedCornerShape(36.dp))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(36.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (icon, label, mode) ->
                TabItem(
                    icon = icon,
                    label = label,
                    mode = mode,
                    isSelected = currentMode == mode,
                    onClick = { onModeSelected(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    icon: ImageVector,
    label: String,
    mode: TranslationMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.96f,
        animationSpec = AnimationSpecs.PressScale,
        label = "tab_scale"
    )
    val isVoice = mode == TranslationMode.VOICE

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (isVoice) 42.dp else 36.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSelected && isVoice -> Color(0xFF2563EB)
                            isSelected -> Color.White.copy(alpha = 0.14f)
                            else -> Color.Transparent
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = when {
                        isSelected -> TextPrimary
                        else -> TextSecondary
                    },
                    modifier = Modifier.size(if (isVoice) 23.dp else 21.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = label,
                color = if (isSelected) TextPrimary else TextSecondary,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                letterSpacing = 0.sp
            )
        }
    }
}
