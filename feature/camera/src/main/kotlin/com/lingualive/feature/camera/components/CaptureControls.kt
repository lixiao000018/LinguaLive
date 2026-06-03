package com.lingualive.feature.camera.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lingualive.core.ui.theme.GlassBorder
import com.lingualive.core.ui.theme.GlassSurface
import com.lingualive.core.ui.theme.GradientEnd
import com.lingualive.core.ui.theme.GradientStart
import com.lingualive.core.ui.theme.TextPrimary
import com.lingualive.core.ui.theme.TextSecondary

@Composable
fun CaptureControls(
    isFlashOn: Boolean,
    onCapture: () -> Unit,
    onGallery: () -> Unit,
    onFlashToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Gallery button
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(GlassSurface, CircleShape)
                .border(1.dp, GlassBorder, CircleShape)
                .clickable(onClick = onGallery),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Image,
                contentDescription = "Gallery",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        // Capture button
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(GradientStart, GradientEnd)),
                    CircleShape
                )
                .border(3.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                .clickable(onClick = onCapture),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color.White, CircleShape)
            )
        }

        // Flash button
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(GlassSurface, CircleShape)
                .border(1.dp, GlassBorder, CircleShape)
                .clickable(onClick = onFlashToggle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                contentDescription = "Flash",
                tint = if (isFlashOn) TextPrimary else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
