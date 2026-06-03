package com.lingualive.feature.text

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingualive.core.model.Language
import com.lingualive.core.ui.components.GlassCard
import com.lingualive.core.ui.components.TranslatingIndicator
import com.lingualive.core.ui.theme.AccentError
import com.lingualive.core.ui.theme.GlassBorder
import com.lingualive.core.ui.theme.GlassSurface
import com.lingualive.core.ui.theme.TextPrimary
import com.lingualive.core.ui.theme.TextSecondary
import com.lingualive.core.ui.theme.TextTertiary
import org.koin.androidx.compose.koinViewModel

@Composable
fun TextScreen(
    sourceLanguage: Language,
    targetLanguage: Language,
    modifier: Modifier = Modifier,
    viewModel: TextViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(sourceLanguage) { viewModel.setSourceLanguage(sourceLanguage) }
    LaunchedEffect(targetLanguage) { viewModel.setTargetLanguage(targetLanguage) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            cornerRadius = 28.dp,
            pressable = true
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.sourceLanguage.nativeName,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (state.inputText.isNotEmpty()) {
                        Text(
                            text = "Clear",
                            color = TextTertiary,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { viewModel.onClearInput() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                BasicTextField(
                    value = state.inputText,
                    onValueChange = { viewModel.onInputChanged(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 18.sp,
                        lineHeight = 26.sp
                    ),
                    cursorBrush = SolidColor(TextPrimary),
                    decorationBox = { innerTextField ->
                        Box {
                            if (state.inputText.isEmpty()) {
                                Text(
                                    text = "Enter text to translate...",
                                    color = TextTertiary,
                                    fontSize = 18.sp
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.characterCount}",
                        color = TextTertiary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .animateContentSize(),
            cornerRadius = 28.dp,
            surfaceColor = GlassSurface.copy(alpha = 0.12f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.targetLanguage.nativeName,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (state.isTranslating) {
                        TranslatingIndicator()
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedContent(
                    targetState = state.translatedText to state.isTranslating,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
                    label = "translation_result"
                ) { (translated, translating) ->
                    when {
                        translating && translated.isEmpty() -> Text(
                            text = "Translating...",
                            color = TextTertiary,
                            fontSize = 18.sp
                        )
                        translated.isNotEmpty() -> Text(
                            text = translated,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            lineHeight = 26.sp
                        )
                        else -> Text(
                            text = "Translation will appear here",
                            color = TextTertiary,
                            fontSize = 18.sp
                        )
                    }
                }

                if (state.error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.error!!,
                        color = AccentError,
                        fontSize = 12.sp
                    )
                }

                if (state.translatedText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    ActionRow()
                }
            }
        }
    }
}

@Composable
private fun ActionRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActionIcon(Icons.Default.VolumeUp, "Play") { }
        ActionIcon(Icons.Default.ContentCopy, "Copy") { }
        ActionIcon(Icons.Default.Share, "Share") { }
        ActionIcon(Icons.Default.Star, "Favorite") { }
    }
}

@Composable
private fun ActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(GlassSurface, CircleShape)
            .border(0.5.dp, GlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}
