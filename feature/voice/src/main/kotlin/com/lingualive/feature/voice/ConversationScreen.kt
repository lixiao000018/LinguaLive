package com.lingualive.feature.voice

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingualive.core.model.Language
import com.lingualive.core.ui.components.GlassCard
import com.lingualive.core.ui.components.PulseIndicator
import com.lingualive.core.ui.components.WaveAnimation
import com.lingualive.core.ui.theme.GlassBorder
import com.lingualive.core.ui.theme.GlassSurface
import com.lingualive.core.ui.theme.GradientEnd
import com.lingualive.core.ui.theme.GradientStart
import com.lingualive.core.ui.theme.TextPrimary
import com.lingualive.core.ui.theme.TextSecondary
import com.lingualive.core.ui.theme.TextTertiary

@Composable
fun ConversationScreen(
    viewModel: VoiceViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(state.conversationHistory.size) {
        if (state.conversationHistory.isNotEmpty()) {
            listState.animateScrollToItem(state.conversationHistory.size - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LanguageLabel(state.sourceLanguage, isSource = true)
            IconButton(onClick = { viewModel.swapLanguagesForConversation() }) {
                Icon(
                    Icons.Default.SwapVert,
                    contentDescription = "Swap",
                    tint = TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            LanguageLabel(state.targetLanguage, isSource = false)
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.conversationHistory) { entry ->
                ConversationBubble(entry = entry)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        WaveAnimation(
            isActive = state.isRecording,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            PulseIndicator(isActive = state.isRecording, size = 64.dp)
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(GradientStart, GradientEnd)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = { viewModel.toggleRecording() }) {
                    Icon(
                        Icons.Default.Mic,
                        contentDescription = "Record",
                        tint = TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageLabel(language: Language, isSource: Boolean) {
    Column(horizontalAlignment = if (isSource) Alignment.Start else Alignment.End) {
        Text(
            text = language.nativeName,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = if (isSource) "Speaker A" else "Speaker B",
            color = TextTertiary,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ConversationBubble(entry: ConversationEntry) {
    val alignment = if (entry.isSource) Alignment.Start else Alignment.End
    val bubbleColor = if (entry.isSource) GlassSurface else GradientStart.copy(alpha = 0.15f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(bubbleColor, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Column {
                Text(
                    text = entry.originalText,
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.translatedText,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
